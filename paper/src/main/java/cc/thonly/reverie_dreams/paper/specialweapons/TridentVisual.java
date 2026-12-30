package cc.thonly.reverie_dreams.paper.specialweapons;

import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/** Keep the real trident for collision, pickup and loyalty. Only its drawing is replaced. */
final class TridentVisual {
    private static final Particle.DustOptions CORE = new Particle.DustOptions(Color.fromRGB(0xFF4A4A), .75f);
    private static final Particle.DustOptions HAZE = new Particle.DustOptions(Color.fromRGB(0x6E0A16), 1.9f);
    private final Trident trident;
    private final boolean gungnir;
    private final ItemStack model;
    private ItemDisplay blade;
    private ItemDisplay cross;
    private boolean inFlight;
    private float yaw;
    private float pitch;

    TridentVisual(Trident trident, boolean gungnir) {
        this.trident = trident;
        this.gungnir = gungnir;
        model = Objects.requireNonNull(CraftEngineItems.byId(gungnir ? ThrownWeapons.THROWING : ThrownWeapons.NUE))
                .buildBukkitItem();
        trident.setVisibleByDefault(false);
    }

    boolean tick() {
        if (!trident.isValid()) {
            remove();
            return false;
        }
        var point = trident.getLocation();
        var motion = trident.getVelocity();
        boolean flying = !trident.isInBlock();
        if (flying && motion.lengthSquared() > 1.e-8) {
            // Arrow rotations use atan2(vx,vz) and positive-up pitch.
            yaw = (float) Math.atan2(motion.getX(), motion.getZ());
            pitch = (float) Math.atan2(motion.getY(), Math.hypot(motion.getX(), motion.getZ()));
        }
        if (blade == null && !flying) {
            yaw = (float) Math.toRadians(point.getYaw());
            pitch = (float) Math.toRadians(point.getPitch());
        }
        point.setYaw(0);
        point.setPitch(0);
        if (blade == null || !blade.isValid() || inFlight != flying || flying)
            blade = update(blade, point, flying, false);
        if (gungnir && flying) {
            cross = update(cross, point, true, true);
            trail(point, motion);
        } else if (cross != null) {
            cross.remove();
            cross = null;
        }
        inFlight = flying;
        return true;
    }

    private ItemDisplay update(ItemDisplay display, Location point, boolean flying, boolean second) {
        if (display == null || !display.isValid()) {
            display = point.getWorld().spawn(point, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setGravity(false);
                d.setInvulnerable(true);
                d.setItemStack(model);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setTeleportDuration(1);
                d.setInterpolationDuration(1);
            });
        } else display.teleport(point);
        if (gungnir && flying) {
            if (display.getBrightness() == null) display.setBrightness(new Display.Brightness(15, 15));
        } else if (display.getBrightness() != null) display.setBrightness(null);
        var axis = new Quaternionf().rotateY(yaw - (float) (Math.PI / 2)).rotateZ(pitch);
        var offset = axis.transform(new Vector3f(gungnir ? -.85f : -.5f, 0, 0));
        if (gungnir) {
            if (flying) axis.rotateX((float) Math.toRadians((trident.getTicksLived() % 16) * 22.5 + (second ? 90 : 0)));
            axis.rotateZ((float) Math.toRadians(-135));
        } else {
            axis.rotateZ((float) Math.toRadians(270));
            offset.add(axis.transform(new Vector3f(0, -.4f * 1.25f, 0)));
        }
        display.setTransformation(new Transformation(offset, axis, new Vector3f(1.25f), new Quaternionf()));
        display.setInterpolationDelay(0);
        return display;
    }

    private void trail(Location origin, Vector motion) {
        if (motion.lengthSquared() < .0025) return;
        var random = ThreadLocalRandom.current();
        var direction = motion.normalize();
        var axis = Math.abs(direction.getY()) > .9 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        var side = direction.getCrossProduct(axis).normalize();
        var up = side.getCrossProduct(direction).normalize();
        for (int i = 0; i < 4; i++) {
            double along = .7 + random.nextDouble() * 2.1;
            double radius = Math.sqrt(random.nextDouble()) * (.05 + along * .12);
            double angle = random.nextDouble() * Math.TAU;
            var point = origin.clone().subtract(direction.clone().multiply(along))
                    .add(side.clone().multiply(Math.cos(angle) * radius))
                    .add(up.clone().multiply(Math.sin(angle) * radius));
            origin.getWorld().spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, CORE);
        }
        if (trident.getTicksLived() % 2 == 0) {
            var point = origin.clone().subtract(direction.multiply(1 + random.nextDouble() * 1.8));
            origin.getWorld().spawnParticle(Particle.DUST, point, 1, .12, .12, .12, 0, HAZE);
        }
    }

    void remove() {
        if (blade != null) blade.remove();
        if (cross != null) cross.remove();
        if (trident.isValid()) trident.setVisibleByDefault(true);
    }
}
