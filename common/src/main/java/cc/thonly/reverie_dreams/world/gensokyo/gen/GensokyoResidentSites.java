package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.Optional;

/** Semantic origins for existing procedural scenery, without creating or changing blocks. */
public final class GensokyoResidentSites {
    public static final Identifier WIND_CAVE = Identifier.parse("reverie_dreams:old_hell/wind_cave");
    public static final Identifier DEEP_ROAD_BRIDGE = Identifier.parse("reverie_dreams:old_hell/deep_road_bridge");
    public static final Identifier BLOOD_POND_PIER = Identifier.parse("reverie_dreams:old_hell/blood_pond_pier");
    public static final Identifier MISTY_LAKE_BAY = Identifier.parse("reverie_dreams:resident_sites/wakasagihime");

    public record SurfaceSite(int x, int z, int radius) {
        public SurfaceSite {
            if (radius < 0 || radius > 12) throw new IllegalArgumentException("Invalid surface search radius");
        }
    }

    public static Identifier surfaceAnchor(String role) {
        return Identifier.fromNamespaceAndPath("reverie_dreams", "resident_sites/" + role);
    }

    private static final Map<Identifier, SurfaceSite> SURFACES = Map.ofEntries(
            Map.entry(surfaceAnchor("huziwara_no_mokou"), new SurfaceSite(9040, 8320, 12)),
            Map.entry(surfaceAnchor("imaizumi_kagerou"), new SurfaceSite(9328, 8432, 12)),
            Map.entry(surfaceAnchor("kagiyama_hina"), new SurfaceSite(5370, 5136, 12)),
            Map.entry(surfaceAnchor("yamashiro_takane"), new SurfaceSite(4288, 6480, 12)),
            Map.entry(surfaceAnchor("medicine_melancholy"), new SurfaceSite(6272, 9416, 12)),
            Map.entry(surfaceAnchor("sakata_nemuno"), new SurfaceSite(4384, 6672, 12)),
            Map.entry(surfaceAnchor("yatadera_narumi"), new SurfaceSite(12432, 3292, 12)),
            Map.entry(surfaceAnchor("shikieiki_yamaxanadu"), new SurfaceSite(448, 2176, 12)),
            Map.entry(surfaceAnchor("onozuka_komachi"), new SurfaceSite(1088, 2224, 12)),
            Map.entry(surfaceAnchor("ebisu_eika"), new SurfaceSite(2496, 2736, 12)),
            Map.entry(surfaceAnchor("ushizaki_urumi"), new SurfaceSite(2136, 2336, 12)),
            Map.entry(surfaceAnchor("goutokuzi_mike"), new SurfaceSite(4480, 6672, 12)),
            Map.entry(surfaceAnchor("himemushi_momoyo"), new SurfaceSite(4390, 6070, 12)),
            Map.entry(surfaceAnchor("son_biten"), new SurfaceSite(7296, 1830, 12)),
            Map.entry(surfaceAnchor("mitsugashira_enoko"), new SurfaceSite(12320, 3376, 12)),
            Map.entry(surfaceAnchor("chirizuka_ubame"), new SurfaceSite(7632, 1780, 12)),
            Map.entry(surfaceAnchor("houju_chimi"), new SurfaceSite(7664, 1536, 12)),
            Map.entry(surfaceAnchor("niwatari_kutaka"), new SurfaceSite(512, 2176, 12)),
            Map.entry(surfaceAnchor("yomotsu_hisami"), new SurfaceSite(576, 2176, 12)),
            Map.entry(surfaceAnchor("tamatsukuri_misumaru"), new SurfaceSite(4430, 6070, 12)),
            Map.entry(surfaceAnchor("letty_whiterock"), new SurfaceSite(5869, 6887, 12)),
            Map.entry(surfaceAnchor("lily_white"), new SurfaceSite(4432, 6608, 12)));

    public static Map<Identifier, SurfaceSite> surfaceSites() { return SURFACES; }
    public static Optional<SurfaceSite> surface(Identifier anchor) { return Optional.ofNullable(SURFACES.get(anchor)); }

    private static final Map<Identifier, SurfaceSite> WATERLINES = Map.of(MISTY_LAKE_BAY, new SurfaceSite(5869, 6904, 12));
    public static Optional<SurfaceSite> waterline(Identifier anchor) { return Optional.ofNullable(WATERLINES.get(anchor)); }

    private GensokyoResidentSites() {}

    /** Y follows the same sea-relative geometry as generation. This lookup never loads chunks. */
    public static Optional<BlockPos> origin(GensokyoMapData map, Identifier anchor) {
        var water = WATERLINES.get(anchor);
        if (water != null) {
            if (!map.contains(water.x(), water.z())) return Optional.empty();
            return Optional.of(new BlockPos(water.x(), Math.max(map.seaLevel(), map.heightAt(water.x(), water.z())), water.z()));
        }
        var surface = SURFACES.get(anchor);
        if (surface != null) {
            if (!map.contains(surface.x(), surface.z())) return Optional.empty();
            return Optional.of(new BlockPos(surface.x(), map.heightAt(surface.x(), surface.z()) + 1, surface.z()));
        }
        if (WIND_CAVE.equals(anchor)) {
            int floor = GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.MAIN, 3424, 8568).floor();
            return Optional.of(new BlockPos(3424, map.seaLevel() + floor + 1, 8568));
        }
        if (DEEP_ROAD_BRIDGE.equals(anchor)) return Optional.of(new BlockPos(3376, map.seaLevel() - 127, 8320));
        if (BLOOD_POND_PIER.equals(anchor)) return Optional.of(new BlockPos(4146, map.seaLevel() + FormerHellGrounds.BLOOD + 2, 7784));
        return Optional.empty();
    }
}
