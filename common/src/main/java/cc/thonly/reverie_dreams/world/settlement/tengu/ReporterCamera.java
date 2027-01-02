package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.entity.CrowTengu;
import cc.thonly.reverie_dreams.networking.ServerNetworkingHandlers;
import cc.thonly.reverie_dreams.networking.payload.ReporterPhotoPacket;
import cc.thonly.reverie_dreams.networking.payload.ScreenshotMapPacket;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** One unclaimed print in the reporter's saved offhand. A commissioned portrait goes straight to its sitter. */
public final class ReporterCamera {
    private static final int TIMEOUT = 120;
    private static final Map<ServerPlayer, Exposure> PENDING = new WeakHashMap<>();
    private record Exposure(UUID token, UUID reporter, UUID subject, boolean portrait, long expires) {}
    private long nextShot;
    private long lastEdition = Long.MIN_VALUE;
    private MapId print;
    // The negative references the same locked map. Claiming a street print does not cancel filing it.
    private MapId negative;
    private Component caption;
    private BlockPos scene;

    public void load(ValueInput in) {
        lastEdition = in.getLongOr("ReporterDay", Long.MIN_VALUE);
        print = in.read("ReporterPrint", MapId.CODEC).orElse(null);
        caption = in.read("NewsCaption", ComponentSerialization.CODEC).orElse(null);
        scene = in.read("NewsScene", BlockPos.CODEC).orElse(null);
        negative = caption != null && scene != null ? in.read("Negative", MapId.CODEC).orElse(null) : null;
    }

    public void save(ValueOutput out) {
        if (lastEdition != Long.MIN_VALUE) out.putLong("ReporterDay", lastEdition);
        if (print != null) out.store("ReporterPrint", MapId.CODEC, print);
        if (negative != null) {
            out.store("Negative", MapId.CODEC, negative);
            out.store("NewsCaption", ComponentSerialization.CODEC, caption);
            out.store("NewsScene", BlockPos.CODEC, scene);
        }
    }

    boolean carryingNews(long today) { return negative != null && lastEdition == today; }

    boolean fileAt(ServerLevel level, TenguStationEntity desk) {
        long today = Newsroom.day(level);
        if (!carryingNews(today) || desk.news == null || desk.owner() != null
                || !desk.news.file(today, negative, caption, scene)) return false;
        negative = null;
        desk.setChanged();
        return true;
    }

    private static boolean ready(CrowTengu crow) {
        var resident = TenguResidents.resident(crow);
        return resident != null && resident.slot().role() == TenguResidentData.Role.REPORTER
                && !crow.isTame() && crow.isAlive() && crow.getTarget() == null && !crow.isSleeping()
                && crow.getMainHandItem().is(RDItems.TENGU_CAMERA.asItem());
    }

    private static boolean visible(CrowTengu crow, LivingEntity subject) {
        return subject != crow && subject.isAlive() && !subject.isSpectator() && !subject.isInvisible()
                && crow.distanceToSqr(subject) <= 16 * 16 && crow.distanceToSqr(subject) >= 1
                && crow.hasLineOfSight(subject);
    }

    public void assignment(ServerLevel level, CrowTengu crow) {
        if (level.getGameTime() < nextShot || !canPhotograph(crow)
                || Math.floorDiv(level.getOverworldClockTime(), 24000L) <= lastEdition || !ready(crow)) return;
        var viewer = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                && p.distanceToSqr(crow) <= 24 * 24 && p.hasLineOfSight(crow)
                && NetworkManager.canPlayerReceive(p, ReporterPhotoPacket.TYPE))
                .min(Comparator.comparingDouble(crow::distanceToSqr)).orElse(null);
        if (viewer == null) return;
        var subjects = level.getEntitiesOfClass(LivingEntity.class, crow.getBoundingBox().inflate(16),
                e -> visible(crow, e) && e.distanceToSqr(crow) >= 4);
        if (!subjects.isEmpty()) expose(crow, subjects.get(crow.getRandom().nextInt(subjects.size())), viewer, false);
    }

    private boolean canPhotograph(CrowTengu crow) {
        var held = crow.getInventory().getOffHand();
        return held.isEmpty() || print != null && print.equals(held.get(DataComponents.MAP_ID));
    }

    public boolean interact(CrowTengu crow, ServerPlayer player) {
        if (!ready(crow) || player.isSpectator() || TenguSecurity.refuses(crow, player)) return false;
        var hand = player.getMainHandItem();
        if (hand.isEmpty() && player.isShiftKeyDown()) {
            var held = crow.getInventory().getOffHand();
            if (print == null || !print.equals(held.get(DataComponents.MAP_ID))) return false;
            crow.getInventory().setOffHand(ItemStack.EMPTY);
            print = null;
            player.getInventory().placeItemBackInInventory(held);
            return true;
        }
        if (!hand.is(RDItemTags.REPLACEABLE_BLANK_PHOTOS)) return false;
        if (visible(crow, player) && NetworkManager.canPlayerReceive(player, ReporterPhotoPacket.TYPE))
            expose(crow, player, player, true);
        return true;
    }

    private void expose(CrowTengu crow, LivingEntity subject, ServerPlayer viewer, boolean portrait) {
        long now = viewer.level().getGameTime();
        var pending = PENDING.get(viewer);
        if (now < nextShot || pending != null && now < pending.expires) return;
        var request = new Exposure(UUID.randomUUID(), crow.getUUID(), subject.getUUID(), portrait, now + TIMEOUT);
        PENDING.put(viewer, request);
        nextShot = request.expires;
        crow.getLookControl().setLookAt(subject, 90, 60);
        crow.beginAction(4);
        NetworkManager.sendToPlayer(viewer, new ReporterPhotoPacket(request.token, crow.getId(), subject.getId()));
    }

    /** Server thread only. Revalidate the assignment before allocating a permanent map ID. */
    public static boolean receive(ServerPlayer viewer, ScreenshotMapPacket reply) {
        var request = PENDING.get(viewer);
        if (request == null || !request.token.equals(reply.sessionId())) return false;
        PENDING.remove(viewer);
        var level = viewer.level();
        if (level.getGameTime() >= request.expires || !viewer.isAlive() || viewer.isSpectator()
                || !(level.getEntity(request.reporter) instanceof CrowTengu crow) || !ready(crow)
                || !(level.getEntity(request.subject) instanceof LivingEntity subject) || !visible(crow, subject)
                || viewer.distanceToSqr(crow) > (request.portrait ? 36 : 24 * 24)
                || !validImage(reply.pixels())) return true;
        var camera = crow.reporterCamera();
        if (request.portrait) {
            if (viewer != subject || !viewer.getMainHandItem().is(RDItemTags.REPLACEABLE_BLANK_PHOTOS)
                    || TenguSecurity.refuses(crow, viewer)) return true;
        } else if (!camera.canPhotograph(crow) || camera.lastEdition >= Newsroom.day(level)) return true;
        var photo = createPrint(level, reply.pixels(), subject.getName());
        if (request.portrait) {
            viewer.getMainHandItem().consume(1, viewer);
            viewer.getInventory().placeItemBackInInventory(photo);
        } else {
            camera.negative = photo.get(DataComponents.MAP_ID);
            camera.caption = subject.getName().copy();
            camera.scene = subject.blockPosition().immutable();
            if (crow.getInventory().getOffHand().isEmpty()) {
                crow.getInventory().setOffHand(photo);
                camera.print = camera.negative;
            }
            camera.lastEdition = Newsroom.day(level);
        }
        camera.nextShot = level.getGameTime() + 40;
        level.playSound(null, crow.blockPosition(), RDSoundEvents.PHOTO.value(), SoundSource.NEUTRAL, .55f, 1);
        var lens = crow.getEyePosition().add(subject.getEyePosition().subtract(crow.getEyePosition()).normalize().scale(.6));
        level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xfffff2cc),
                lens.x, lens.y, lens.z, 1, 0, 0, 0, 0);
        return true;
    }

    static boolean validImage(byte[] pixels) {
        if (pixels.length != 128 * 128) return false;
        for (var color : pixels) if (color != pixels[0]) return true;
        return false;
    }

    static ItemStack createPrint(ServerLevel level, byte[] pixels, Component subject) {
        var photo = ServerNetworkingHandlers.photoMap(level, pixels);
        photo.set(DataComponents.CUSTOM_NAME, RDItems.TENGU_CAMERA.createStack().getHoverName().copy().append(" · ").append(subject));
        return photo;
    }
}
