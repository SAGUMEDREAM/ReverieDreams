package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.advancement.JourneyTravel;
import cc.thonly.reverie_dreams.networking.ServerNetworkingHandlers;
import cc.thonly.reverie_dreams.networking.payload.ScreenshotMapPacket;
import cc.thonly.reverie_dreams.networking.payload.StartScreenshotPacket;
import cc.thonly.reverie_dreams.proxy.ByModsPlatformProxy;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.util.PlatformContext;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

public class TenguCameraItem extends Item {
    public static final int MIN_FOV = 30;
    public static final int MAX_FOV = 110;
    private static final int SHUTTER_TICKS = 20;
    private static final int TIMEOUT_TICKS = 120;

    // Only the server thread accesses these. A skin selection or reporter request cannot authorize a print.
    private static final Map<ServerPlayer, Exposure> PENDING = new WeakHashMap<>();
    private record Exposure(UUID token, ResourceKey<Level> dimension, InteractionHand hand, ItemStack camera, long expires) {}

    public TenguCameraItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (PlatformContext.hasPolymer()) {
            return this.useByPolymer(level, player, hand);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            adjustFov(serverPlayer, player.getItemInHand(hand), 1);
            return InteractionResult.SUCCESS_SERVER;
        }
        UUID token = beginExposure(serverPlayer, hand);
        if (token == null) return InteractionResult.FAIL;
        NetworkManager.sendToPlayer(serverPlayer, new StartScreenshotPacket(token));
        level.playSound(null, player.blockPosition(), RDSoundEvents.PHOTO.value(), SoundSource.PLAYERS);
        return InteractionResult.SUCCESS_SERVER;
    }

    public static void adjustFov(ServerPlayer player, ItemStack camera, int step) {
        var fov = RDDataComponentTypes.FOV.value();
        int angle = Math.clamp((long) camera.getOrDefault(fov, 75) + step, MIN_FOV, MAX_FOV);
        camera.set(fov, angle);
        player.sendOverlayMessage(Component.literal("FOV: " + angle).withStyle(ChatFormatting.GREEN));
    }

    private static ItemStack paper(ServerPlayer player) {
        for (ItemStack stack : player.getInventory()) {
            if (!stack.isEmpty() && stack.is(RDItemTags.REPLACEABLE_BLANK_PHOTOS)) return stack;
        }
        return ItemStack.EMPTY;
    }

    static @Nullable UUID beginExposure(ServerPlayer player, InteractionHand hand) {
        var camera = player.getItemInHand(hand);
        if (!player.isAlive() || player.isSpectator() || !(camera.getItem() instanceof TenguCameraItem)
                || camera.isBroken() || player.getCooldowns().isOnCooldown(camera)
                || !player.hasInfiniteMaterials() && paper(player).isEmpty()) return null;
        UUID token = UUID.randomUUID();
        player.getCooldowns().addCooldown(camera, SHUTTER_TICKS);
        PENDING.put(player, new Exposure(token, player.level().dimension(), hand, camera,
                player.level().getGameTime() + TIMEOUT_TICKS));
        return token;
    }

    public static void develop(ServerPlayer player, ScreenshotMapPacket packet) {
        Exposure shot = PENDING.get(player);
        if (shot == null || !shot.token.equals(packet.sessionId())) return;
        PENDING.remove(player);
        if (packet.pixels().length != 128 * 128 || !player.isAlive() || player.hasDisconnected() || player.isSpectator()
                || player.level().dimension() != shot.dimension || player.level().getGameTime() >= shot.expires
                || player.getItemInHand(shot.hand) != shot.camera || shot.camera.isEmpty() || shot.camera.isBroken()) return;
        ItemStack paper = paper(player);
        if (!player.hasInfiniteMaterials() && paper.isEmpty()) return;

        var photo = ServerNetworkingHandlers.photoMap(player.level(), packet.pixels());
        if (!player.hasInfiniteMaterials()) {
            paper.shrink(1);
            shot.camera.hurtAndBreak(1, player, shot.hand);
        }
        player.getInventory().placeItemBackInInventory(photo);
        JourneyTravel.photo(player, packet.selfie());
    }

    public InteractionResult useByPolymer(Level level, Player player, InteractionHand hand) {
        Optional<InteractionResult> interactionResult = ByModsPlatformProxy.TENGU_CAMERA_ITEM_USE.map(method -> method.handle(level, player, hand));
        return interactionResult.orElse(InteractionResult.PASS);
    }

}
