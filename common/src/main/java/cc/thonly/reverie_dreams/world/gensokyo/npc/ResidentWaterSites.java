package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoResidentSites;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Stationary waterline meetings, with a dry conversational approach. No block or chunk writes. */
final class ResidentWaterSites {
    private ResidentWaterSites() {}

    static boolean matches(Identifier anchor) { return GensokyoResidentSites.waterline(anchor).isPresent(); }
    static Vec3 position(BlockPos home) { return Vec3.atBottomCenterOf(home).add(0, .5, 0); }

    static Optional<BlockPos> resolve(ServerLevel level, GensokyoMapData map, ResidentCharacter character, Identifier id) {
        var declared = GensokyoResidentSites.waterline(character.anchor()).orElseThrow();
        long cx = (long) declared.x() + character.offset().getX(), cz = (long) declared.z() + character.offset().getZ();
        if (cx < map.originX() || cz < map.originZ() || cx >= (long) map.originX() + map.width()
                || cz >= (long) map.originZ() + map.depth()) return Optional.empty();
        var site = new GensokyoResidentSites.SurfaceSite((int) cx, (int) cz, declared.radius());
        var actor = level.getEntity(ResidentStation.instanceId(level, id));
        var previous = ResidentStation.site(level, id);
        if (previous != null && Math.abs((long) previous.getX() - site.x()) <= site.radius()
                && Math.abs((long) previous.getZ() - site.z()) <= site.radius()
                && ResidentCharacters.loaded(level, previous, 1) && map.contains(previous.getX(), previous.getZ())
                && map.surfaceStateAt(previous.getX(), previous.getZ()).is(Blocks.WATER)
                && Math.abs((long) previous.getY() - Math.max(map.seaLevel(), map.heightAt(previous.getX(), previous.getZ()))
                - character.offset().getY()) <= 2 && safe(level, previous, actor)) return Optional.of(previous);
        for (int radius = 0; radius <= site.radius(); radius++) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                int x = site.x() + dx, z = site.z() + dz;
                if (!map.contains(x, z) || !ResidentCharacters.loaded(level, new BlockPos(x, level.getMinY(), z), 1)) continue;
                if (!map.surfaceStateAt(x, z).is(Blocks.WATER)) continue;
                long top = (long) Math.max(map.seaLevel(), map.heightAt(x, z)) + character.offset().getY();
                for (int rise : new int[]{0, -1, 1, -2, 2}) {
                    long y = top + rise;
                    if (y < level.getMinY() || y > level.getMaxY() - 3L) continue;
                    var home = new BlockPos(x, (int) y, z);
                    if (safe(level, home, actor)) return Optional.of(home);
                }
            }
        }
        return Optional.empty();
    }

    static boolean safe(ServerLevel level, BlockPos home, Entity ignored) {
        if (level.isOutsideBuildHeight(home.below()) || level.isOutsideBuildHeight(home.above(2))
                || !level.getWorldBorder().isWithinBounds(home) || !ResidentCharacters.loaded(level, home, 1)) return false;
        for (var cell : new BlockPos[]{home, home.below()}) {
            var state = level.getBlockState(cell);
            if (!state.is(Blocks.WATER) || !state.getFluidState().isSource()) return false;
        }
        if (!ResidentCharacters.dryBody(level, home.above())
                || !level.noCollision(ignored, ResidentCharacters.bodyBounds(home, .5))) return false;
        // The bank checks blocks only: the visiting player must be allowed to stand there.
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (dx * dx + dz * dz > 9 || dx == 0 && dz == 0) continue;
            for (int rise : new int[]{1, 2}) {
                var bank = home.offset(dx, rise, dz);
                if (!level.getWorldBorder().isWithinBounds(bank) || !ResidentCharacters.loaded(level, bank, 1)
                        || level.isOutsideBuildHeight(bank.above(2))) continue;
                if (ResidentCharacters.supported(level, bank) && ResidentCharacters.dryBody(level, bank)
                        && !level.getBlockCollisions(null, ResidentCharacters.bodyBounds(bank, 0)).iterator().hasNext()) return true;
            }
        }
        return false;
    }
}
