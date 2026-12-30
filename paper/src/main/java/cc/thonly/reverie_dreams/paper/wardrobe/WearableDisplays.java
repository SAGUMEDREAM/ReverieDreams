package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.util.Ids;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** One transient ItemDisplay per articulated part, shared between all entitled viewers. */
final class WearableDisplays implements AutoCloseable {
    final Piece piece;
    final WearableMotion motion = new WearableMotion();
    private final JavaPlugin plugin;
    private final WearablePose pose;
    private final ItemDisplay[] displays;
    private final Set<UUID> viewers = new HashSet<>();
    private Location last;

    WearableDisplays(JavaPlugin plugin, Piece piece, Location at, boolean ritual) {
        this.plugin = plugin;
        this.piece = piece;
        this.pose = new WearablePose(piece);
        this.displays = new ItemDisplay[piece.bones().size()];
        this.last = position(at);
        try {
            for (int i = 0; i < displays.length; i++) {
                var bone = piece.bones().get(i);
                var model = new ItemStack(Material.PAPER);
                model.editMeta(meta -> meta.setItemModel(Ids.namespacedKey(bone.model())));
                displays[i] = last.getWorld().spawn(last, ItemDisplay.class, display -> {
                    display.setPersistent(false);
                    display.setInvulnerable(true);
                    display.setGravity(false);
                    display.setVisibleByDefault(ritual);
                    display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    display.setItemStack(model);
                    display.setDisplayWidth(6);
                    display.setDisplayHeight(5);
                    display.setViewRange(1);
                    if (ritual) display.setBrightness(new Display.Brightness(15, 15));
                    display.setTeleportDuration(ritual ? 0 : 2);
                });
                if (!displays[i].isValid()) throw new IllegalStateException("Wearable display spawn cancelled");
            }
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    private static Location position(Location at) {
        return new Location(at.getWorld(), at.getX(), at.getY(), at.getZ());
    }

    boolean valid(Location at) {
        if (last.getWorld() != at.getWorld()) return false;
        for (var part : displays) if (part == null || !part.isValid()) return false;
        return true;
    }

    void viewers(Set<Player> allowed) {
        viewers.removeIf(id -> {
            Player viewer = Bukkit.getPlayer(id);
            if (viewer == null) return true;
            if (allowed.contains(viewer)) return false;
            for (var display : displays) viewer.hideEntity(plugin, display);
            return true;
        });
        for (var player : allowed) {
            if (!viewers.add(player.getUniqueId())) continue;
            for (var display : displays) player.showEntity(plugin, display);
        }
    }

    void effects(Location at, WearablePose.Frame frame, Set<Player> allowed) {
        WingEffects.emit(piece, frame, pose, at, allowed);
    }

    void update(Location at, Matrix4fc body, WearablePose.Frame frame, int steps) {
        pose.sample(body, frame);
        boolean moved = last.distanceSquared(at) > 1.0e-8;
        if (moved) last = position(at);
        for (int i = 0; i < displays.length; i++) {
            var display = displays[i];
            if (moved && !display.teleport(last)) throw new IllegalStateException("Wearable relocation cancelled");
            // Vanilla's ItemDisplayRenderer appends a half turn around Y after the display transform.
            var transform = new Matrix4f(pose.bone(i)).rotateY(WearablePose.PI);
            display.setInterpolationDuration(steps);
            display.setInterpolationDelay(0);
            display.setTransformationMatrix(transform);
        }
    }

    @Override public void close() {
        for (var display : displays) if (display != null) display.remove();
        viewers.clear();
    }
}
