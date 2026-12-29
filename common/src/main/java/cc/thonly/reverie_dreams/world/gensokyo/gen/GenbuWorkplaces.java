package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tree.GensokyoForestType;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** The dry spur between the two tributaries, upstream of Genbu Ravine. */
public final class GenbuWorkplaces {
    private static final int WEST = 10100, EAST = 10178, NORTH = 2190, SOUTH = 2228;
    private static final int SETBACK = 10;
    private static final int MARKET_Y = 693;
    public static final BlockPos CENTER = new BlockPos((WEST + EAST) / 2, 700, (NORTH + SOUTH) / 2);
    public static final GensokyoMapData.Anchor MILL = facility("waterworks", 10100, 690, 2190);
    public static final GensokyoMapData.Anchor OBSERVATORY = facility("observatory", 10135, 695, 2190);
    public static final List<GensokyoMapData.Anchor> PORT = List.of(
            MILL, OBSERVATORY,
            facility("crew_house", 10161, 690, 2191),
            facility("hothouse", 10161, 686, 2212),
            facility("quay", 10135, 689, 2215),
            facility("boardwalk", 10100, 686, 2201));

    private static GensokyoMapData.Anchor facility(String name, int x, int y, int z) {
        return new GensokyoMapData.Anchor(ReverieDreams.id("genbu_" + name), "template",
                ReverieDreams.id("gensokyo/genbu_" + name), null, new BlockPos(x, y, z), "NONE", "NONE", 1, 1);
    }

    private record Stall(String name, String template, int x, int z, int width, int depth, boolean flipZ) {
        GensokyoMapData.Anchor anchor() {
            // LEFT_RIGHT reflects Z about the template origin. Keep x,z at the northwest corner for grading.
            int originZ = flipZ ? z + depth - 1 : z;
            return new GensokyoMapData.Anchor(ReverieDreams.id("genbu_" + name), "template",
                    ReverieDreams.id("gensokyo/human_village_" + template), null,
                    new BlockPos(x, MARKET_Y, originZ), "NONE", flipZ ? "LEFT_RIGHT" : "NONE", 1, 1);
        }

        boolean covers(int u, int v) {
            return u >= x && u < x + width && v >= z && v < z + depth;
        }
    }

    private static final List<Stall> STALLS = List.of(
            new Stall("textiles", "market_mending", 10101, 2211, 5, 6, false),
            new Stall("kitchen", "market_supper", 10111, 2221, 5, 6, true),
            new Stall("workbench", "daily_repairs", 10105, 2222, 4, 3, false),
            new Stall("fishery", "daily_fishing", 10117, 2222, 4, 3, false));

    // Check the resolved bends and actual biome IDs, including the space beyond the eaves and the crane.
    static boolean fitsPort(GensokyoMapData map) {
        if (!map.contains(WEST - SETBACK, NORTH - SETBACK) || !map.contains(EAST + SETBACK, SOUTH + SETBACK)) return false;
        var magicForest = GensokyoForestType.MAGIC_FOREST.biomeId();
        for (int z = NORTH - SETBACK; z <= SOUTH + SETBACK; z++) {
            for (int x = WEST - SETBACK; x <= EAST + SETBACK; x++) {
                int height = map.heightAt(x, z);
                int biome = map.biomeIndexAt(x, z);
                if (biome >= map.biomePalette().size() || magicForest.equals(map.biomePalette().get(biome))) return false;
                if (height < 686 || height > 708 || !map.surfaceStateAt(x, z).getFluidState().isEmpty()) return false;
                if (z >= NORTH && z <= SOUTH && x >= WEST && x <= EAST && (height < 691 || height > 704)) return false;
            }
        }
        return map.anchors().stream().noneMatch(a -> a.pos().getX() >= WEST - 16 && a.pos().getX() <= EAST + 16
                && a.pos().getZ() >= NORTH - 16 && a.pos().getZ() <= SOUTH + 16 && a.pos().getY() >= 670 && a.pos().getY() <= 740);
    }

    static GensokyoMapData resolve(GensokyoMapData map) {
        if (!fitsPort(map)) return map;
        var anchors = new ArrayList<>(map.anchors());
        STALLS.forEach(stall -> anchors.add(stall.anchor()));
        anchors.addAll(PORT);
        var heights = map.heightLayer().overlaid((u, v, original) -> {
            int x = u + map.originX(), z = v + map.originZ();
            if (x >= WEST && x <= EAST && z >= NORTH && z <= SOUTH) {
                for (var stall : STALLS) if (stall.covers(x, z)) return MARKET_Y;
            }
            return original;
        });
        return new GensokyoMapData(map.formatVersion(), map.mapVersion(), map.id(), map.width(), map.depth(),
                map.originX(), map.originZ(), map.minY(), map.worldHeight(), map.seaLevel(), map.dirtDepth(),
                map.biomeTransition(), map.spawn(), map.biomePalette(), map.surfacePalette(), heights, map.biomeLayer(),
                map.surfaceLayer(), List.copyOf(anchors), map.underground(), map.roads());
    }

    private GenbuWorkplaces() {}
}
