package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.BoundingBox;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Transient boundary pairs and single-destination gap balls. A chunk retains one ticket until its last opening closes. */
final class GapRifts implements AutoCloseable {
    private static final int BOUNDARY_TICKS = 3600;
    private static final int BALL_TICKS = 600;
    private final JavaPlugin plugin;
    private final Map<Chunk, Integer> tickets = new HashMap<>();
    private final List<Opening> openings = new ArrayList<>();

    GapRifts(JavaPlugin plugin) { this.plugin = plugin; }

    boolean single(Block from, Block to, String name) {
        try {
            openings.add(new Opening(from, to, Component.text(name)));
            return true;
        } catch (RuntimeException failed) {
            plugin.getLogger().warning("Unable to open gap ball rift (" + failed.getClass().getSimpleName() + ")");
            return false;
        }
    }

    boolean pair(Block from, Block to) {
        Opening first = null;
        try {
            first = new Opening(from, to, null);
            var second = new Opening(to, from, null);
            openings.add(first);
            openings.add(second);
            return true;
        } catch (RuntimeException failed) {
            if (first != null) first.close();
            plugin.getLogger().warning("Unable to open boundary rift (" + failed.getClass().getSimpleName() + ")");
            return false;
        }
    }

    private void acquire(Chunk chunk) {
        var count = tickets.get(chunk);
        if (count == null && !chunk.addPluginChunkTicket(plugin))
            throw new IllegalStateException("Could not acquire a dedicated portal chunk ticket");
        tickets.put(chunk, count == null ? 1 : count + 1);
    }

    private void release(Chunk chunk) {
        int count = tickets.get(chunk);
        if (count == 1) {
            tickets.remove(chunk);
            chunk.removePluginChunkTicket(plugin);
        } else tickets.put(chunk, count - 1);
    }

    void tick() {
        if (openings.isEmpty()) return;
        for (var opening : List.copyOf(openings)) {
            if (opening.closed) continue;
            try { if (opening.tick()) continue; }
            catch (RuntimeException error) {
                plugin.getLogger().warning("Closing failed boundary rift (" + error.getClass().getSimpleName() + ")");
            }
            opening.close();
            openings.remove(opening);
        }
    }

    void unload(World world) {
        openings.removeIf(opening -> {
            if (opening.at.getWorld() != world && opening.target.getWorld() != world) return false;
            opening.close();
            return true;
        });
    }

    @Override public void close() {
        openings.forEach(Opening::close);
        openings.clear();
    }

    private boolean occupied(World world, BoundingBox candidate) {
        for (var opening : openings)
            if (!opening.closed && opening.at.getWorld() == world && opening.bounds.overlaps(candidate)) return true;
        return false;
    }

    private final class Opening implements AutoCloseable {
        final Location at;
        final Block target;
        final BoundingBox bounds;
        final Chunk chunk;
        final Component ballTarget;
        final int lifetime;
        Chunk arrival;
        final ItemDisplay[] faces = new ItemDisplay[2];
        int age;
        boolean closed;

        Opening(Block source, Block target, Component ballTarget) {
            this.ballTarget = ballTarget;
            this.lifetime = ballTarget == null ? BOUNDARY_TICKS : BALL_TICKS;
            this.at = source.getLocation().add(.5, 0, .5);
            this.target = target;
            this.bounds = new BoundingBox(at.getX() - .75, at.getY() - .2, at.getZ() - .75,
                    at.getX() + .75, at.getY() + 2.4, at.getZ() + .75);
            this.chunk = source.getChunk();
            acquire(chunk);
            try {
                for (int i = 0; i < faces.length; i++) {
                    var item = new ItemStack(Material.PAPER);
                    item.editMeta(meta -> meta.setItemModel(Ids.namespacedKey("gap_portal")));
                    item.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(Color.fromRGB(i == 0 ? 0xffffff : 0xffb2ea)));
                    faces[i] = at.getWorld().spawn(at.clone().add(0, 1.05, 0), ItemDisplay.class, display -> {
                        display.setPersistent(false);
                        display.setInvulnerable(true);
                        display.setBillboard(Display.Billboard.CENTER);
                        display.setBrightness(new Display.Brightness(15, 15));
                        display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                        display.setItemStack(item);
                        display.setDisplayWidth(3);
                        display.setDisplayHeight(4);
                        display.setTransformationMatrix(new Matrix4f().scale(.001f));
                    });
                    if (!faces[i].isValid()) throw new IllegalStateException("Rift display spawn cancelled");
                }
            } catch (RuntimeException failed) {
                close();
                throw failed;
            }
        }

        boolean tick() {
            var world = at.getWorld();
            age++;
            if (age >= lifetime) {
                world.spawnParticle(Particle.PORTAL, at.clone().add(0, 1, 0), 24, .6, .9, .6, .06);
                world.playSound(at, Sound.BLOCK_PORTAL_TRAVEL, SoundCategory.BLOCKS, .25f, 1.35f);
                return false;
            }
            if (!faces[0].isValid() || !faces[1].isValid()) return false;
            if (age == 1) {
                world.spawnParticle(Particle.REVERSE_PORTAL, at.clone().add(0, 1, 0), 24, .6, .9, .6, .05);
                world.spawnParticle(Particle.END_ROD, at.clone().add(0, 1.2, 0), 10, .4, .9, .4, .02);
                world.playSound(at, Sound.BLOCK_PORTAL_TRIGGER, SoundCategory.BLOCKS, .25f, .65f);
            }
            if (age % 2 == 0) render(world);
            if (age % 60 == 0) world.playSound(at, Sound.BLOCK_PORTAL_AMBIENT, SoundCategory.BLOCKS, .28f,
                    .75f + ThreadLocalRandom.current().nextFloat() * .1f);
            if (age < 10) return true;
            for (var entity : world.getNearbyEntities(bounds)) {
                if (!(entity instanceof LivingEntity living) || entity.isDead() || entity.isInsideVehicle()
                        || entity.getPortalCooldown() > 0) continue;
                cross(living);
            }
            return true;
        }

        private void render(World world) {
            float open = Math.min(1, Math.min(age / 10f, (lifetime - age) / 20f));
            float scale = (float) (open * (1 + Math.sin(age * .25) * .06));
            var pose = new Matrix4f().rotateZ((float) Math.toRadians(age * 1.7)).scale(1.55f * scale, 2.35f * scale, 1);
            for (int i = 0; i < faces.length; i++) {
                if (i == 1) pose.translate(0, 0, .002f).rotateZ((float) Math.toRadians(-age * 2.3)).scale(.72f, .86f, 1);
                faces[i].setInterpolationDuration(2);
                faces[i].setInterpolationDelay(0);
                faces[i].setTransformationMatrix(pose);
            }
            for (int i = 0; i < 3; i++) {
                double a = age * .18 + i * Math.PI * 2 / 3;
                world.spawnParticle(i == 1 ? Particle.REVERSE_PORTAL : Particle.PORTAL,
                        at.getX() + Math.cos(a) * .55, at.getY() + 1 + Math.sin(a * 1.7) * .8,
                        at.getZ() + Math.sin(a) * .55, 1, 0, 0, 0, .01);
            }
            if (age % 10 == 0) world.spawnParticle(Particle.END_ROD, at.clone().add(0, 1.2, 0), 1, .45, .8, .45, .01);
        }

        private void cross(LivingEntity entity) {
            var world = target.getWorld();
            boolean shrine = world == BoundaryTravel.land();
            if (entity instanceof Player player && world != player.getWorld()) {
                boolean permitted = ballTarget == null ? !shrine || BoundaryTravel.crossed(player)
                        : BoundaryTravel.visited(player, world);
                if (!permitted) {
                    if (age % 20 == 0) player.sendActionBar(ballTarget == null
                            ? Component.translatable("gate.reverie_dreams.cross_first") : GapDialog.message("visit_first"));
                    return;
                }
            }
            if (ballTarget != null && arrival == null) {
                var chunk = target.getChunk();
                acquire(chunk);
                arrival = chunk;
            }
            var pos = Landing.rift(entity, target, ballTarget == null, box -> occupied(world, box));
            if (pos == null) return;
            pos.setYaw(entity.getYaw());
            pos.setPitch(entity.getPitch());
            if (!entity.teleport(pos)) return;
            entity.setPortalCooldown(100);
            at.getWorld().spawnParticle(Particle.PORTAL, at.clone().add(0, 1, 0), 30, .55, .9, .55, .08);
            world.spawnParticle(Particle.REVERSE_PORTAL, pos.clone().add(0, 1, 0), 30, .55, .9, .55, .08);
            world.playSound(pos, Sound.BLOCK_PORTAL_TRAVEL, SoundCategory.PLAYERS, .3f, .8f);
            at.getWorld().playSound(at, Sound.BLOCK_PORTAL_TRAVEL, SoundCategory.PLAYERS, .255f, 1.2f);
            if (entity instanceof Player player) {
                var suffix = shrine ? "gensokyo" : world.getKey().equals(NamespacedKey.minecraft("overworld")) ? "overworld" : "other";
                player.sendMessage(GapDialog.message("arrived", ballTarget != null ? ballTarget :
                        Component.translatable("item.reverie_dreams.boundary_ofuda.world_" + suffix)));
            }
        }

        @Override public void close() {
            if (closed) return;
            closed = true;
            for (var display : faces) if (display != null) display.remove();
            if (arrival != null) release(arrival);
            release(chunk);
        }
    }
}
