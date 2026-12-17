package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.world.region.NaturalSpawnRegions;
import cc.thonly.reverie_dreams.world.region.SpawnRegionConfig;
import cc.thonly.reverie_dreams.world.region.SpawnRegionConfig.Definition;
import cc.thonly.reverie_dreams.world.region.SpawnRegionConfig.Vertex;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Default regions follow the authored village wall and fixed treehouse template.
 */
public final class GensokyoRegionProvider extends AbstractCodecProvider<SpawnRegionConfig> {
    private static final Identifier GENSOKYO = ReverieDreams.id("gensokyo");
    private static final String TREEHOUSE = "three_fairies_new_house";
    private static final int TREEHOUSE_BUFFER = 16;

    public GensokyoRegionProvider(FabricPackOutput output) {
        super(output, PackOutput.Target.DATA_PACK, "", ReverieDreams.id("regions"), SpawnRegionConfig.CODEC);
    }

    @Override
    protected SpawnRegionConfig createData() throws IOException {
        Path structures = GensokyoTemplateSources.directory();
        Path mapFile = structures.resolve("../../gensokyo/map.json").normalize();
        MapInput map;
        try (var reader = Files.newBufferedReader(mapFile)) {
            map = MapInput.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .mapError(error -> "Invalid Gensokyo map at " + mapFile + ": " + error)
                    .getOrThrow();
        }

        var config = new SpawnRegionConfig(List.of(village(structures), treehouse(structures, map)),
                SpawnRegionConfig.CURRENT_REVISION, map.seaLevel());
        config.compile();
        return config;
    }

    private static Definition village(Path structures) throws IOException {
        Path wallFile = structures.resolve("human_village_wall.nbt");
        var wall = GensokyoTemplateSources.read(wallFile);
        var points = wall.getListOrEmpty("reverie_village_boundary");
        if (points.size() < 3) {
            throw new IOException("Missing authored village boundary in " + wallFile);
        }
        int[] origin = wall.getIntArray("reverie_village_boundary_origin")
                .orElseThrow(() -> new IOException("Missing village boundary origin in " + wallFile));
        if (origin.length != 2) {
            throw new IOException("Village boundary origin must contain X and Z in " + wallFile);
        }
        var vertices = new ArrayList<Vertex>(points.size());
        for (int i = 0; i < points.size(); i++) {
            int[] point = points.getIntArray(i).orElse(new int[0]);
            if (point.length != 2) {
                throw new IOException("Village boundary point " + i + " must contain X and Z in " + wallFile);
            }
            vertices.add(new Vertex(Math.addExact(origin[0], point[0]), Math.addExact(origin[1], point[1])));
        }
        return new Definition("human_village", GENSOKYO, vertices, NaturalSpawnRegions.VILLAGE_BUFFER,
                false, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    private static Definition treehouse(Path structures, MapInput map) throws IOException {
        Identifier id = ReverieDreams.id(TREEHOUSE);
        var matching = map.anchors().stream().filter(anchor -> anchor.id().equals(id)).toList();
        if (matching.size() != 1) {
            throw new IOException("Expected one " + id + " anchor, found " + matching.size());
        }
        var anchor = matching.getFirst();
        Path file = structures.resolve(TREEHOUSE + ".nbt");
        var template = GensokyoTemplateSources.read(file);
        var size = template.read("size", BlockPos.CODEC)
                .orElseThrow(() -> new IOException("Missing or invalid size in " + file));
        if (size.getX() <= 0 || size.getY() <= 0 || size.getZ() <= 0) {
            throw new IOException("Non-positive template dimension in " + file);
        }

        var rotation = "180".equals(anchor.rotation()) ? Rotation.CLOCKWISE_180
                : Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
        var mirror = Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
        int maxX = size.getX() - 1, maxZ = size.getZ() - 1;
        var corners = List.of(BlockPos.ZERO, new BlockPos(maxX, 0, 0),
                new BlockPos(maxX, 0, maxZ), new BlockPos(0, 0, maxZ));
        var vertices = new ArrayList<Vertex>(corners.size());
        for (BlockPos corner : corners) {
            var pos = StructureTemplate.transform(corner, mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
            vertices.add(new Vertex(pos.getX(), pos.getZ()));
        }
        int y = anchor.pos().getY();
        return new Definition(TREEHOUSE, GENSOKYO, vertices, TREEHOUSE_BUFFER,
                true, y - TREEHOUSE_BUFFER, y + size.getY() - 1 + TREEHOUSE_BUFFER);
    }

    @Override
    public String getName() {
        return "Gensokyo polygon regions";
    }

    private record MapInput(int seaLevel, List<Anchor> anchors) {
        private static final Codec<MapInput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("sea_level").forGetter(MapInput::seaLevel),
                Anchor.CODEC.listOf().fieldOf("anchors").forGetter(MapInput::anchors)
        ).apply(instance, MapInput::new));
    }

    private record Anchor(Identifier id, BlockPos pos, String rotation, String mirror) {
        private static final Codec<Anchor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("id").forGetter(Anchor::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Anchor::pos),
                Codec.STRING.optionalFieldOf("rotation", "NONE").forGetter(Anchor::rotation),
                Codec.STRING.optionalFieldOf("mirror", "NONE").forGetter(Anchor::mirror)
        ).apply(instance, Anchor::new));
    }
}
