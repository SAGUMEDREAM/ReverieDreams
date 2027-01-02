package cc.thonly.reverie_dreams.paper.photography;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.MapColor.Brightness;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

final class TenguCamera {
    private static final NamespacedKey FOV = Ids.namespacedKey("fov");
    private static final NamespacedKey ADVANCEMENT = Ids.namespacedKey("taking_photo");
    private static final int BATCH = 64;
    private static final int PIXELS_PER_TICK = 4096;
    private static final long BUDGET_NANOS = 2_000_000L;
    private final ArrayDeque<Exposure> queue = new ArrayDeque<>();
    private final Set<UUID> pending = new HashSet<>();
    private final Logger logger;

    TenguCamera(Logger logger) { this.logger = logger; }

    boolean use(Player player, EquipmentSlot hand) {
        var stack = player.getInventory().getItem(hand);
        int fov = Math.clamp(stack.getPersistentDataContainer().getOrDefault(FOV, PersistentDataType.INTEGER, 75), 30, 110);
        if (player.isSneaking()) {
            int adjusted = Math.min(110, fov + 1);
            stack.editPersistentDataContainer(data -> data.set(FOV, PersistentDataType.INTEGER, adjusted));
            player.getInventory().setItem(hand, stack);
            player.sendActionBar(Component.text("Fov: " + adjusted, NamedTextColor.GREEN));
        } else {
            var user = ((CraftPlayer) player).getHandle();
            if (pending.contains(player.getUniqueId()) || user.getInventory().getFreeSlot() < 0
                    || !user.hasInfiniteMaterials() && !hasFilm(player)) return false;
            // The Mod checks the tag at shutter time. Its screenshot receiver never consumes a blank.
            var exposure = new Exposure(user, fov);
            queue.addLast(exposure);
            pending.add(player.getUniqueId());
            PhotographyModule.shutter(player);
        }
        player.getPersistentDataContainer().set(ADVANCEMENT, PersistentDataType.BYTE, (byte) 1);
        var advancement = Bukkit.getAdvancement(ADVANCEMENT);
        if (advancement != null && advancement.getCriteria().contains("take_photo"))
            player.getAdvancementProgress(advancement).awardCriteria("take_photo");
        return true;
    }

    private static boolean hasFilm(Player player) {
        for (var stack : player.getInventory()) {
            if (stack != null && !stack.isEmpty() && Ids.key("empty_photo").equals(CraftEngineItems.getCustomItemId(stack)))
                return true;
        }
        return false;
    }

    void tick() {
        if (queue.isEmpty()) return;
        long deadline = System.nanoTime() + BUDGET_NANOS;
        for (int processed = 0; processed < PIXELS_PER_TICK && !queue.isEmpty(); processed += BATCH) {
            var exposure = queue.removeFirst();
            boolean complete = true;
            try {
                if (exposure.valid()) {
                    if (exposure.advance()) exposure.print();
                    else complete = false;
                }
            } catch (RuntimeException exception) {
                logger.log(Level.WARNING, "Could not develop a photograph", exception);
            } finally {
                if (complete) pending.remove(exposure.user.getUUID());
                else queue.addLast(exposure);
            }
            if (System.nanoTime() >= deadline) break;
        }
    }

    void clear() {
        queue.clear();
        pending.clear();
    }

    private static final class Exposure implements Viewfinder.Scene {
        private final ServerPlayer user;
        private final ServerLevel level;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final byte[] pixels = new byte[Viewfinder.SIZE * Viewfinder.SIZE];
        private final Viewfinder lens;
        private int offset;

        Exposure(ServerPlayer user, int fov) {
            this.user = user;
            level = user.level();
            var viewer = user.getBukkitEntity();
            var eye = viewer.getEyeLocation();
            var subjects = new ArrayList<Viewfinder.Subject>();
            eye.getWorld().getNearbyLivingEntities(eye, Viewfinder.RANGE).stream()
                    .filter(body -> body != viewer && !body.isDead() && !body.isInvisible() && viewer.canSee(body)
                            && !(body instanceof Player player && player.getGameMode() == GameMode.SPECTATOR))
                    .sorted(Comparator.comparingDouble(body -> body.getLocation().distanceSquared(eye)))
                    .limit(32).forEach(body -> subject(eye, body, subjects));
            var sky = level.isDarkOutside() ? MapColor.COLOR_BLACK.getPackedId(Brightness.NORMAL)
                    : MapColor.COLOR_LIGHT_BLUE.getPackedId(Brightness.HIGH);
            lens = new Viewfinder(eye.getX(), eye.getY(), eye.getZ(), eye.getYaw(), eye.getPitch(), fov, subjects, sky);
        }

        private static void subject(Location eye, LivingEntity body, ArrayList<Viewfinder.Subject> parts) {
            var bounds = body.getBoundingBox().shift(-eye.getX(), -eye.getY(), -eye.getZ());
            boolean humanoid = body instanceof Player || body instanceof Mannequin || body instanceof ArmorStand;
            double top = bounds.getMaxY(), head = humanoid ? Math.min(bounds.getHeight() * .32, .5) : 0;
            parts.add(new Viewfinder.Subject(bounds.getMinX(), bounds.getMinY(), bounds.getMinZ(),
                    bounds.getMaxX(), top - head, bounds.getMaxZ(),
                    (humanoid ? MapColor.COLOR_BLUE : MapColor.COLOR_BROWN).getPackedId(Brightness.NORMAL)));
            if (humanoid) {
                double inset = Math.min(.07, bounds.getWidthX() / 4);
                parts.add(new Viewfinder.Subject(bounds.getMinX() + inset, top - head, bounds.getMinZ() + inset,
                        bounds.getMaxX() - inset, top, bounds.getMaxZ() - inset,
                        MapColor.TERRACOTTA_WHITE.getPackedId(Brightness.HIGH)));
            }
        }

        boolean valid() {
            return user.getBukkitEntity().isOnline() && user.isAlive() && !user.isSpectator() && user.level() == level;
        }

        boolean advance() {
            int stop = Math.min(offset + BATCH, pixels.length);
            while (offset < stop) {
                pixels[offset] = lens.pixel(this, offset);
                offset++;
            }
            return offset == pixels.length;
        }

        @Override public int sample(int x, int y, int z, int axis, int step) {
            if (level.isOutsideBuildHeight(y)) return -1;
            cursor.set(x, y, z);
            var state = level.getBlockStateIfLoaded(cursor);
            if (state == null) return -1;
            if (state.isAir()) return 0;
            var color = state.getMapColor(level, cursor);
            if (color == MapColor.NONE) {
                if (state.getFluidState().isEmpty()) return 0;
                color = MapColor.WATER;
            }
            var light = switch (axis) {
                case 0 -> Brightness.LOW;
                case 1 -> step < 0 ? Brightness.HIGH : Brightness.LOWEST;
                default -> Brightness.NORMAL;
            };
            return Byte.toUnsignedInt(color.getPackedId(light));
        }

        void print() {
            if (user.getInventory().getFreeSlot() < 0) return;
            var id = level.getFreeMapId();
            var data = MapItemSavedData.createFresh(0, 0, (byte) 0, false, false, level.dimension());
            System.arraycopy(pixels, 0, data.colors, 0, pixels.length);
            level.setMapData(id, data.locked());
            var photo = new ItemStack(Items.FILLED_MAP);
            photo.set(DataComponents.MAP_ID, id);
            user.getInventory().add(photo);
        }
    }
}
