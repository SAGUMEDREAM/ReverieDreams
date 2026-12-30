package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.altar.AltarController;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.joml.Matrix4f;

import java.util.List;

/** The altar has already committed. Eight ingredient images and a blank become the assembled wings. */
final class WingRitual implements AutoCloseable {
    private static final int GATHER = 20, REVEAL = 44, DURATION = 80;
    private static final float HEIGHT = 2.35f;
    private final JavaPlugin plugin;
    private final Piece piece;
    private final Location origin;
    private final ItemStack[] stacks = new ItemStack[9];
    private final ItemDisplay[] items = new ItemDisplay[9];
    private final WearablePose preview;
    private WearableDisplays wings;
    private int time;

    WingRitual(JavaPlugin plugin, Location center, Piece piece, List<ItemStack> ingredients) {
        this.plugin = plugin;
        this.origin = center.clone().subtract(0, .5, 0);
        this.piece = piece;
        this.preview = new WearablePose(piece);
        for (int i = 0; i < stacks.length; i++) {
            var stack = ingredients.get(i);
            if (!WardrobeInventory.empty(stack)) stacks[i] = stack.asOne();
        }
    }

    private static float ease(float amount) {
        float t = Math.clamp(amount, 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    boolean tick() {
        if (time >= DURATION || !origin.isChunkLoaded()) return false;
        for (int i = 0; i < items.length; i++) {
            if (time >= (i == 8 ? REVEAL : GATHER)) {
                if (items[i] != null) { items[i].remove(); items[i] = null; }
            } else if (stacks[i] != null) ingredient(i);
        }
        if (time >= GATHER) reveal();
        time += 2;
        return true;
    }

    private void ingredient(int index) {
        boolean core = index == 8;
        float t = ease((float) time / GATHER);
        float scale = core ? (1 + t * .8f) * (1 - ease((time - REVEAL + 5) / 5f)) : 1 - t * t;
        var pose = new Matrix4f();
        if (core) pose.translate(0, WearablePose.lerp(t, 1, HEIGHT), 0);
        else {
            int[] offset = AltarController.OFFSETS[index];
            float angle = t * 1.35f;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            pose.translate((offset[0] * cos + offset[1] * sin) * (1 - t),
                    WearablePose.lerp(t, 3.2f, HEIGHT) + .55f * (float) Math.sin(t * Math.PI),
                    (offset[1] * cos - offset[0] * sin) * (1 - t));
        }
        float degrees = (origin.getWorld().getGameTime() * (core ? 2L : 4L) + index * 20L) % 360;
        pose.rotateY(degrees * WearablePose.DEG + WearablePose.PI).scale(Math.max(.01f, scale));
        if (items[index] == null) {
            items[index] = origin.getWorld().spawn(origin, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setInvulnerable(true);
                display.setItemStack(stacks[index]);
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GROUND);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTransformationMatrix(pose);
            });
        } else {
            items[index].setInterpolationDuration(2);
            items[index].setInterpolationDelay(0);
            items[index].setTransformationMatrix(pose);
        }
    }

    private void reveal() {
        float open = ease((time - REVEAL) / 10f);
        float shrink = ease((DURATION - time) / 9f);
        float reveal = ease((time - REVEAL) / 5f);
        float scale = (time < REVEAL ? .55f + .7f * ease((time - GATHER) / (float) (REVEAL - GATHER))
                : 1.25f + .5f * open) * shrink;
        var frame = WearablePose.Frame.ritual(time, time < REVEAL ? .75f : 2 * open - 1);
        float height = 1 + (HEIGHT - 1) * shrink + .42f * open * shrink;
        var transform = new Matrix4f().translate(0, height, 0)
                .rotateY(16 * (float) Math.sin(time * .13f) * WearablePose.DEG)
                .rotateZ(WearablePose.PI).scale(scale).translate(0, -3f / 16, -2f / 16);
        if (time >= REVEAL && time < REVEAL + 16) burst(height, (time - REVEAL) / 16f);
        preview.sample(transform, frame);
        WingEffects.emit(piece, frame, preview, origin, null);
        if (reveal > 0) {
            boolean create = wings == null;
            if (create) wings = new WearableDisplays(plugin, piece, origin, true);
            wings.update(origin, transform.scale(reveal), frame, create ? 0 : 2);
        }
    }

    private void burst(float height, float age) {
        double radius = .25 + 2.8 * (1 - (1 - age) * (1 - age));
        var dust = new Particle.DustOptions(Color.fromRGB(0xffebae), 1.3f - age);
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * i / 16 + age * .4;
            origin.getWorld().spawnParticle(Particle.DUST, origin.getX() + radius * Math.cos(angle),
                    origin.getY() + height + .28 * Math.sin(angle * 4) * age,
                    origin.getZ() + radius * Math.sin(angle), 1, 0, 0, 0, 0, dust);
        }
    }

    @Override public void close() {
        for (var item : items) if (item != null) item.remove();
        if (wings != null) wings.close();
    }
}
