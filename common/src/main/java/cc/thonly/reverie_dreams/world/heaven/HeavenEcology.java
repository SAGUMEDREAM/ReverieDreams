package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Population is local to players, including over void columns where a surface spawner cannot work. */
final class HeavenEcology {
    private static final int LOCAL_LIMIT = 22;
    private static final int ENEMY_LIMIT = 4;

    private HeavenEcology() {}

    static boolean danger(ServerLevel level, BlockPos pos) {
        if (level.dimension() != RDBuiltinLevels.HEAVEN || !level.hasChunkAt(pos)) return false;
        int x = pos.getX(), z = pos.getZ();
        if (Math.abs(x) <= 158 && z >= -60 && z <= 296) return false;
        return switch (HeavenTerrain.sample(level.getSeed(), x, z).region()) {
            case THUNDERHEAD, PEAKS, FLOATING_ROCKS, CLOUD_SEA -> true;
            default -> false;
        };
    }

    static void populate(ServerLevel level, ServerPlayer player) {
        if (!level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        var nearby = level.getEntitiesOfClass(HeavenFauna.class, player.getBoundingBox().inflate(72, 48, 72));
        int spaces = LOCAL_LIMIT - nearby.size();
        if (spaces <= 0) return;
        boolean enemies = level.getDifficulty() != Difficulty.PEACEFUL
                && level.getGameRules().get(GameRules.SPAWN_MONSTERS)
                && nearby.stream().filter(m -> m.species.hostile()).count() < ENEMY_LIMIT;
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 6; attempt++) {
            double yaw = random.nextDouble() * Math.PI * 2;
            int radius = 26 + random.nextInt(24);
            int x = player.getBlockX() + (int) (Math.cos(yaw) * radius);
            int z = player.getBlockZ() + (int) (Math.sin(yaw) * radius);
            if (!level.hasChunkAt(new BlockPos(x, player.getBlockY(), z))) continue;
            var column = HeavenTerrain.sample(level.getSeed(), x, z);
            var kind = pick(column, random);
            if (kind.hostile() && !enemies) continue;
            long existing = nearby.stream().filter(m -> m.species == kind).count();
            int cap = switch (kind) {
                case RAIJU, ENVOY -> 1;
                case STAG, BOULDER, THUNDER, SPIRIT, FAIRY -> 2;
                default -> 5;
            };
            if (existing >= cap) continue;
            int count = switch (kind) {
                case KOI, SPARROW, CRANE, BUTTERFLY, HARE -> 2 + random.nextInt(2);
                default -> 1;
            };
            boolean spawned = false;
            for (int i = 0; i < Math.min(spaces, Math.min(count, cap - existing)); i++) {
                int px = x + i * 2;
                if (!level.hasChunkAt(new BlockPos(px, 0, z))) continue;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, z);
                int y = switch (kind) {
                    case KOI -> top - 1;
                    case SKYFISH -> HeavenTerrain.SEA - 4;
                    case CRANE, SPARROW, BUTTERFLY -> top + 2;
                    case HARE, STAG, BOULDER, RAIJU -> top;
                    default -> Math.max(top, HeavenTerrain.SEA) + 3;
                };
                if (y < 80 || Math.abs(y - player.getY()) > 45) continue;
                var pos = new BlockPos(px, y, z);
                if (!level.getWorldBorder().isWithinBounds(pos) || kind.hostile() && !danger(level, pos)) continue;
                if (kind == HeavenSpecies.KOI) {
                    if (!level.getFluidState(pos).is(FluidTags.WATER)) continue;
                } else if (!level.isEmptyBlock(pos)) continue;
                if (y == top && !level.getBlockState(pos.below()).isSolid()) continue;
                Vec3 at = Vec3.atBottomCenterOf(pos);
                if (level.getNearestPlayer(at.x, at.y, at.z, kind.hostile() ? 24 : 14, false) != null) continue;
                var mob = RDEntityTypes.HEAVEN_FAUNA.get(kind).value().create(level, EntitySpawnReason.NATURAL);
                if (mob == null) continue;
                mob.snapTo(at, random.nextFloat() * 360, 0);
                if (level.noCollision(mob) && level.isUnobstructed(mob) && level.addFreshEntity(mob)) spawned = true;
            }
            if (spawned) return;
        }
    }

    static HeavenSpecies pick(HeavenTerrain.Column column, RandomSource random) {
        int roll = random.nextInt(100);
        return switch (column.region()) {
            case FLOWER_MEADOW -> roll < 40 ? HeavenSpecies.BUTTERFLY
                    : roll < 68 ? HeavenSpecies.CRANE : roll < 85 ? HeavenSpecies.SPARROW : HeavenSpecies.HARE;
            case PEACH_GROVE -> roll < 42 ? HeavenSpecies.HARE
                    : roll < 65 ? HeavenSpecies.STAG : roll < 90 ? HeavenSpecies.SPARROW : HeavenSpecies.BUTTERFLY;
            case MIRROR_LAKE -> roll < 68 ? HeavenSpecies.KOI : HeavenSpecies.CRANE;
            case CLOUD_SEA -> roll < 53 ? HeavenSpecies.SKYFISH : roll < 70 ? HeavenSpecies.ENVOY : HeavenSpecies.FAIRY;
            case PEAKS, FLOATING_ROCKS -> roll < 35 ? HeavenSpecies.BOULDER
                    : roll < 60 ? HeavenSpecies.SPIRIT : roll < 82 ? HeavenSpecies.FAIRY : HeavenSpecies.ENVOY;
            case THUNDERHEAD -> roll < 4 && column.solid() ? HeavenSpecies.RAIJU
                    : roll < 55 ? HeavenSpecies.THUNDER : roll < 82 ? HeavenSpecies.SPIRIT : HeavenSpecies.ENVOY;
        };
    }
}
