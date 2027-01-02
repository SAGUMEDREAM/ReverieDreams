package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldChunkGenerator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;
import java.util.Optional;

/** Anchor offsets are template-local. Landmark offsets and viewing directions use the map axes. */
record BossSite(String role, String title, String location, boolean anchored, BlockPos offset,
                Direction facing, int time, boolean rain, Terrain terrain, int radius) {
    enum Terrain { GENSOKYO, NETHERWORLD }

    BossSite(String role, String title, String location, boolean anchored, BlockPos offset,
             Direction facing, int time, boolean rain) {
        this(role, title, location, anchored, offset, facing, time, rain, Terrain.GENSOKYO, HALF);
    }

    static BossSite netherworld(String role, String title, String garden, BlockPos feet, Direction facing,
                                int time, int radius) {
        if (radius < 10 || radius > 24) throw new IllegalArgumentException("Invalid garden radius " + radius);
        return new BossSite(role, title, garden, false, feet, facing, time, false, Terrain.NETHERWORLD, radius);
    }

    int width() { return radius * 2; }

    BlockPos resolve(ServerLevel level) {
        var generator = level.getChunkSource().getGenerator();
        if (terrain == Terrain.NETHERWORLD && generator instanceof NetherworldChunkGenerator) return offset;
        if (terrain == Terrain.GENSOKYO && generator instanceof GensokyoChunkGenerator gen) return resolve(gen.mapData());
        throw new IllegalStateException("Wrong terrain for " + role + " in " + level.dimension());
    }

    static final int WIDTH = 128;
    static final int HALF = WIDTH / 2;
    static final int CHUNK_RADIUS = 2; // Preload only the landing area, normal view distance loads the rest.

    boolean water() {
        return switch (location) {
            case "sanzu_river", "lake_suwako", "willow_canal", "giant_toad_pond", "nine_heaven_waterfall",
                    "genbu_ravine", "cirno_house" -> true;
            default -> false;
        };
    }

    ChallengeArenaMap map() {
        return new ChallengeArenaMap(ReverieDreams.id("boss_stage/" + role), new BlockPos(radius, 1, radius),
                BlockPos.ZERO.relative(facing.getOpposite(), 6), BlockPos.ZERO.relative(facing, 6),
                radius, 32, ChallengeArenaMap.Access.PREVIEW, List.of(), Optional.of(time), Optional.of(rain));
    }

    // Some settlements are fitted to a seed after the base map loads. Use the actual lot
    // when present, falling back to its geographic landmark on maps without that settlement.
    private record Lot(String id, BlockPos local) {}

    private static BlockPos at(GensokyoMapData.Anchor anchor, BlockPos local) {
        return StructureTemplate.transform(local, Mirror.valueOf(anchor.mirror()),
                Rotation.valueOf(anchor.rotation()), BlockPos.ZERO).offset(anchor.pos());
    }

    BlockPos resolve(GensokyoMapData data) {
        if (terrain != Terrain.GENSOKYO) throw new IllegalArgumentException("Not a Gensokyo site: " + role);
        Lot lot = switch (role) {
            case "kawasiro_nitori" -> new Lot("genbu_boardwalk", new BlockPos(36, 8, 15));
            case "aya" -> new Lot("tengu_press_1", new BlockPos(17, 8, 1));
            case "komakusa_sannyo" -> new Lot("tengu_tavern_1", new BlockPos(15, 8, 4));
            case "kudamaki_tsukasa" -> new Lot("tengu_hall", new BlockPos(12, 19, 20));
            case "iizunamaru_megumu" -> new Lot("tengu_hall", new BlockPos(24, 20, 39));
            default -> null;
        };
        var id = ReverieDreams.id(location);
        BlockPos pos;
        if (anchored) {
            var anchor = data.anchors().stream().filter(a -> a.id().equals(id) && a.scale() == 1)
                    .findFirst().orElseThrow(() -> new IllegalStateException("Missing arena anchor " + id));
            pos = at(anchor, offset);
        } else {
            var landmark = BuiltInRegistryProviders.GENSOKYO_LANDMARK.findValue(id)
                    .orElseThrow(() -> new IllegalStateException("Missing arena landmark " + id));
            int x = data.originX() + landmark.x() + offset.getX();
            int z = data.originZ() + landmark.z() + offset.getZ();
            int y = landmark.seaLevelOffset().map(d -> data.seaLevel() + d)
                    .orElseGet(() -> Math.max(data.seaLevel(), data.heightAt(x, z) + 1));
            pos = new BlockPos(x, y + offset.getY(), z);
            if (lot != null) {
                var preferred = ReverieDreams.id(lot.id());
                for (var a : data.anchors()) {
                    if (a.id().equals(preferred) && a.scale() == 1) {
                        pos = at(a, lot.local());
                        break;
                    }
                }
            }
        }
        int margin = HALF;
        if (!data.contains(pos.getX() - margin, pos.getZ() - margin)
                || !data.contains(pos.getX() + margin, pos.getZ() + margin))
            throw new IllegalStateException("Stage outside Gensokyo: " + role);
        return pos;
    }

    static BossSite of(String id) {
        return BossRoster.require(id).site();
    }
}
