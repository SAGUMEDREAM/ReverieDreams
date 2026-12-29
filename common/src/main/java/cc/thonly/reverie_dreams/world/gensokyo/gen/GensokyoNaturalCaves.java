package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.gen.HumanVillagePools;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Buried, dry caves belonging to the fixed map; never vanilla surface canyons. */
final class GensokyoNaturalCaves {
    static final int SURFACE_COVER = 48;
    static final int SIDE_COVER = 32;
    static final int STRUCTURE_BUFFER = 16;
    static final int BOTTOM_COVER = 32;
    // Fixed-map queries (including LOD) have no world seed; all use this same immutable field.
    private static final ImprovedNoise TUNNEL_A = new ImprovedNoise(RandomSource.create(0x47454e534f4b594fL));
    private static final ImprovedNoise TUNNEL_B = new ImprovedNoise(RandomSource.create(0x434156455f425f31L));
    private static final ImprovedNoise ROOMS = new ImprovedNoise(RandomSource.create(0x434156455f435f32L));
    private final GensokyoMapData map;
    private final Set<Long> protectedChunks = new HashSet<>();
    private final ConcurrentHashMap<Long, Integer> solidTops = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Integer> ceilings = new ConcurrentHashMap<>();

    GensokyoNaturalCaves(GensokyoMapData map) {
        this.map = map;
        for (var anchor : map.anchors()) {
            if ("template".equalsIgnoreCase(anchor.type()) && anchor.template() != null) {
                var size = BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(anchor.template())
                        .orElseThrow(() -> new IllegalStateException("Missing cave protection dimensions: " + anchor.template())).value().size();
                reserve(templateBounds(anchor, size));
            } else if ("jigsaw".equalsIgnoreCase(anchor.type()) && anchor.structure() != null) {
                reserve(GensokyoVillageJigsaw.envelope(anchor,
                        HumanVillagePools.lot(ResourceKey.create(Registries.TEMPLATE_POOL, anchor.structure()))));
            }
        }
        // Sparse overrides can describe walls/floors around authored air: protect their whole columns.
        for (long packed : map.underground().keySet()) {
            var chunk = ChunkPos.unpack(packed);
            reserve(new BoundingBox(chunk.getMinBlockX(), map.minY(), chunk.getMinBlockZ(),
                    chunk.getMaxBlockX(), map.minY(), chunk.getMaxBlockZ()));
        }
        if (GensokyoOldHellTerrain.enabled(map))
            reserve(new BoundingBox(3280 - 16, map.minY(), 7570 - 16, 4260 + 16, map.minY(), 8720 + 16));
    }

    static BoundingBox templateBounds(GensokyoMapData.Anchor anchor, BlockPos size) {
        double scale = Math.clamp(anchor.scale(), .25, 4);
        int width = Math.max(1, (int) Math.ceil(size.getX() * scale));
        int depth = Math.max(1, (int) Math.ceil(size.getZ() * scale));
        var mirror = Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
        var rotation = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int x : new int[]{0, width - 1}) for (int z : new int[]{0, depth - 1}) {
            var p = StructureTemplate.transform(new BlockPos(x, 0, z), mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
        }
        return new BoundingBox(minX, anchor.pos().getY(), minZ, maxX, anchor.pos().getY(), maxZ);
    }

    private void reserve(BoundingBox box) {
        for (int cx = (box.minX() - STRUCTURE_BUFFER) >> 4; cx <= (box.maxX() + STRUCTURE_BUFFER) >> 4; cx++)
            for (int cz = (box.minZ() - STRUCTURE_BUFFER) >> 4; cz <= (box.maxZ() + STRUCTURE_BUFFER) >> 4; cz++)
                protectedChunks.add(ChunkPos.pack(cx, cz));
    }

    int ceiling(int x, int z) {
        return ceilings.computeIfAbsent(ChunkPos.pack(x >> 4, z >> 4), packed -> {
            if (protectedChunks.contains(packed)) return map.minY();
            int cx = x >> 4, cz = z >> 4, lowest = Integer.MAX_VALUE;
            int radius = (SIDE_COVER + 15) / 16;
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++)
                lowest = Math.min(lowest, solidTops.computeIfAbsent(ChunkPos.pack(cx + dx, cz + dz), this::solidTop));
            return lowest - SURFACE_COVER;
        });
    }

    private int solidTop(long packed) {
        var cp = ChunkPos.unpack(packed); int lowest = Integer.MAX_VALUE;
        var columns = map.columns();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                var cell = columns.at(x, z);
                int top = cell.height();
                if (top == GensokyoMapData.NO_SURFACE) return map.minY();
                var state = map.surfaceState(cell.surface());
                if (state.isAir()) return map.minY();
                if (state.is(Blocks.WATER)) top -= GensokyoChunkGenerator.waterDepthAt(map, x, z) + 1;
                else if (state.is(Blocks.LAVA)) top -= GensokyoChunkGenerator.LAVA_DEPTH;
                lowest = Math.min(lowest, top);
            }
        return lowest;
    }

    boolean cave(int x, int y, int z, int ceiling) {
        int bottom = map.minY() + BOTTOM_COVER;
        if (y <= bottom || y >= ceiling) return false;
        double fade = Math.min(1, Math.min(y - bottom, ceiling - y) / 16.0);
        double nx = x / 48.0, ny = (y - map.minY()) / 32.0, nz = z / 48.0;
        double distance = Math.abs(TUNNEL_A.noise(nx, ny, nz));
        // The second tunnel field can only affect cells inside the narrower band.
        if (distance < .075 * fade && Math.abs(TUNNEL_B.noise(nx, ny, nz)) < .075 * fade) return true;
        return distance < .24 * fade
                && ROOMS.noise(x / 80.0, (y - map.minY()) / 48.0, z / 80.0) > .58 + (1 - fade) * .3;
    }

    void apply(ChunkAccess chunk) {
        var cp = chunk.getPos(); int roof = ceiling(cp.getMinBlockX(), cp.getMinBlockZ());
        int bottom = Math.max(chunk.getMinY() + 1, map.minY() + BOTTOM_COVER + 1);
        int end = Math.min(roof, chunk.getMaxY() + 1);
        if (bottom >= end) return;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int worldX = cp.getMinBlockX() + x, worldZ = cp.getMinBlockZ() + z;
            for (int y = bottom; y < end; y++) {
                if (!cave(worldX, y, worldZ, roof)) continue;
                var section = chunk.getSection(chunk.getSectionIndex(y));
                if (section.getBlockState(x, y & 15, z).is(Blocks.STONE))
                    section.setBlockState(x, y & 15, z, Blocks.AIR.defaultBlockState());
            }
        }
        // Covered columns keep their highest opaque blocks, so both heightmaps remain unchanged.
    }

    GensokyoChunkGenerator.ColumnSpanSink overlay(int x, int z, GensokyoChunkGenerator.ColumnSpanSink sink) {
        int roof = ceiling(x, z);
        if (roof <= map.minY() + BOTTOM_COVER + 1) return sink;
        return (bottom, top, state) -> {
            if (bottom >= roof || top <= map.minY() + BOTTOM_COVER + 1 || !state.is(Blocks.STONE)) {
                sink.span(bottom, top, state);
                return;
            }
            int start = bottom; boolean prior = cave(x, bottom, z, roof);
            for (int y = bottom + 1; y < top; y++) {
                boolean next = cave(x, y, z, roof);
                if (next != prior) {
                    sink.span(start, y, prior ? Blocks.AIR.defaultBlockState() : state); start = y; prior = next;
                }
            }
            sink.span(start, top, prior ? Blocks.AIR.defaultBlockState() : state);
        };
    }
}
