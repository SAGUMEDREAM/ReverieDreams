package cc.thonly.reverie_dreams.paper.ofuda;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

final class Landing {
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};

    static boolean wet(Block block) {
        return block.isLiquid() || block.getBlockData() instanceof Waterlogged wet && wet.isWaterlogged();
    }

    static boolean floor(Block block) {
        return !wet(block) && block.getBlockData().isFaceSturdy(BlockFace.UP, BlockSupport.FULL);
    }

    private static boolean danger(Material material) {
        return switch (material) {
            case CAMPFIRE, SOUL_CAMPFIRE, MAGMA_BLOCK, POWDER_SNOW, CACTUS, SWEET_BERRY_BUSH,
                    FIRE, SOUL_FIRE, LAVA, NETHER_PORTAL, END_PORTAL, END_GATEWAY -> true;
            default -> false;
        };
    }

    static BoundingBox box(LivingEntity entity, Location at) {
        double width = entity.getWidth() / 2;
        return new BoundingBox(at.getX() - width, at.getY(), at.getZ() - width,
                at.getX() + width, at.getY() + entity.getHeight(), at.getZ() + width);
    }

    private static boolean clear(World world, BoundingBox box, boolean floor) {
        if (box.getMinY() < world.getMinHeight() + 1 || box.getMaxY() >= world.getMaxHeight()) return false;
        var border = world.getWorldBorder();
        if (!border.isInside(new Location(world, box.getMinX(), box.getMinY(), box.getMinZ()))
                || !border.isInside(new Location(world, box.getMaxX(), box.getMaxY(), box.getMaxZ()))) return false;
        for (int x = (int) Math.floor(box.getMinX()); x < box.getMaxX(); x++) {
            for (int z = (int) Math.floor(box.getMinZ()); z < box.getMaxZ(); z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) return false;
                for (int y = (int) Math.floor(box.getMinY()); y < box.getMaxY(); y++) {
                    var block = world.getBlockAt(x, y, z);
                    if (wet(block) || danger(block.getType())) return false;
                    if (!block.isPassable() && block.getCollisionShape().overlaps(box.clone().shift(-x, -y, -z))) return false;
                }
            }
        }
        if (!floor) return true;
        var below = world.getBlockAt((int) Math.floor(box.getCenterX()), (int) box.getMinY() - 1, (int) Math.floor(box.getCenterZ()));
        return floor(below) && !danger(below.getType());
    }

    static Location gate(LivingEntity player, Block base, int radius) {
        var world = base.getWorld();
        if (!world.getWorldBorder().isInside(base.getLocation())) return null;
        for (int ring = 0; ring <= radius; ring++) {
            for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                for (int dy : HEIGHTS) {
                    var point = base.getLocation().add(x + .5, dy, z + .5);
                    if (!point.isChunkLoaded()) point.getChunk();
                    if (clear(world, box(player, point), true)) return point;
                }
            }
        }
        return null;
    }

    static Location rift(LivingEntity entity, Block base, boolean needsFloor, Predicate<BoundingBox> overlapsRift) {
        var world = base.getWorld();
        for (int ring = 1; ring <= 3; ring++) {
            var options = new ArrayList<Location>();
            for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                for (int dy = 0; dy <= 2; dy++) {
                    var point = base.getLocation().add(x + .5, dy, z + .5);
                    var box = box(entity, point);
                    if (clear(world, box, needsFloor) && !overlapsRift.test(box)) {
                        options.add(point);
                        break;
                    }
                }
            }
            if (!options.isEmpty()) return options.get(ThreadLocalRandom.current().nextInt(options.size()));
        }
        if (!needsFloor) {
            for (int dy = 0; dy <= 2; dy++) {
                var point = base.getLocation().add(.5, dy, .5);
                if (clear(world, box(entity, point), false)) return point;
            }
        }
        return null;
    }

    private Landing() {}
}
