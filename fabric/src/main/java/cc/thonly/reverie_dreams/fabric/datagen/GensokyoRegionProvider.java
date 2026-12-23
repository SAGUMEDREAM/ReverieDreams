package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.world.region.NaturalSpawnRegions;
import cc.thonly.reverie_dreams.world.region.SpawnRegionConfig;
import cc.thonly.reverie_dreams.world.region.SpawnRegionConfig.Definition;
import cc.thonly.reverie_dreams.world.region.SpawnRegionConfig.Vertex;
import cc.thonly.reverie_dreams.world.region.SpawnVolume;
import com.google.gson.JsonParser;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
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
 * Protection follows the village boundary and the placed building templates.
 */
public final class GensokyoRegionProvider extends AbstractCodecProvider<SpawnRegionConfig> {
    private static final Identifier GENSOKYO = ReverieDreams.id("gensokyo");
    private static final String TREEHOUSE = "three_fairies_new_house";
    private static final int TREEHOUSE_BUFFER = 16;

    private static final Set<String> HOMES = Set.of("aki_sisters_residence", "kirisame_residence",
            "margatroid_residence", "cirno_house", "kourindou", "mystia_treehouse", "eternity_larva_cave");
    private static final Set<String> PUBLIC = Set.of("hakurei_shrine", "moriya_shrine", "moriya_cable_station",
            "house_of_eternity", "myouren_temple", "shinreibyou");
    private static final Set<String> ADVENTURE = Set.of("chireiden", "shining_needle_castle",
            "dream_palace_mausoleum", "nuclear_fusion_furnace", "sacred_asanagi_mountain");
    private final CompletableFuture<HolderLookup.Provider> registries;

    public GensokyoRegionProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, PackOutput.Target.DATA_PACK, "", ReverieDreams.id("regions"), SpawnRegionConfig.CODEC);
        this.registries = registries;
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

        var regions = new ArrayList<Definition>();
        regions.add(village(structures));
        regions.add(treehouse(structures, map));
        var capital = OldCapitalTemplates.create(registries.join());
        for (var anchor : map.anchors()) {
            if (anchor.template().isEmpty()) continue;
            var key = anchor.template().get();
            if (!key.getNamespace().equals(GENSOKYO.getNamespace()) || !key.getPath().startsWith("gensokyo/")) continue;
            String name = key.getPath().substring("gensokyo/".length());
            if (!HOMES.contains(name) && !PUBLIC.contains(name) && !ADVENTURE.contains(name)
                    && !capital.containsKey(name)) continue;
            if (anchor.scale() != 1) throw new IOException("Unsupported protected template scale: " + key);
            var template = switch (name) {
                case "chireiden" -> OldHellStructureTemplates.chireiden();
                case "nuclear_fusion_furnace" -> OldHellStructureTemplates.furnace();
                default -> capital.containsKey(name) ? capital.get(name)
                        : GensokyoTemplateSources.read(structures.resolve(name + ".nbt"));
            };
            building(anchor, name, template).ifPresent(regions::add);
        }
        var config = new SpawnRegionConfig(regions, SpawnRegionConfig.CURRENT_REVISION, map.seaLevel());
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
        return bounds(anchor, template, TREEHOUSE_BUFFER, true);
    }

    private static Optional<Definition> building(Anchor anchor, String name, CompoundTag template) throws IOException {
        var region = bounds(anchor, template, 0, false);
        if (HOMES.contains(name)) return Optional.of(region);
        var corners = region.vertices();
        int x = (int) Math.min(corners.getFirst().x(), corners.get(2).x());
        int z = (int) Math.min(corners.getFirst().z(), corners.get(2).z());
        int width = 1 + (int) Math.abs(corners.getFirst().x() - corners.get(2).x());
        int depth = 1 + (int) Math.abs(corners.getFirst().z() - corners.get(2).z());
        var volume = new BuildingInteriors(width, region.maxY() - region.minY() + 1, depth);
        var palette = template.getListOrEmpty("palette");
        boolean[] structural = new boolean[palette.size()];
        for (int i = 0; i < structural.length; i++)
            structural[i] = BuildingInteriors.structural(palette.getCompoundOrEmpty(i));
        var rotation = anchor.turn();
        var mirror = anchor.reflection();
        for (var raw : template.getListOrEmpty("blocks")) {
            var block = (CompoundTag) raw;
            if (!structural[block.getIntOr("state", -1)]) continue;
            var pos = block.getListOrEmpty("pos");
            var local = new BlockPos(pos.getIntOr(0, -1), pos.getIntOr(1, -1), pos.getIntOr(2, -1));
            var world = StructureTemplate.transform(local, mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
            volume.occupy(world.getX() - x, local.getY(), world.getZ() - z);
        }
        boolean adventure = ADVENTURE.contains(name);
        var mask = adventure ? volume.sealedPockets() : volume.roofed();
        if (mask.isEmpty()) {
            if (adventure) return Optional.empty();
            throw new IOException("No covered interior in " + anchor.id());
        }
        return Optional.of(new Definition(region.id(), GENSOKYO, corners, 0, false, region.minY(), region.maxY(),
                Optional.of(new SpawnVolume(x, z, width, depth, mask))));
    }

    private static Definition bounds(Anchor anchor, CompoundTag template, int buffer, boolean vanillaOnly) throws IOException {
        var size = template.read("size", BlockPos.CODEC)
                .orElseThrow(() -> new IOException("Missing or invalid size in " + anchor.id()));
        if (size.getX() <= 0 || size.getY() <= 0 || size.getZ() <= 0) {
            throw new IOException("Non-positive template dimension in " + anchor.id());
        }

        var rotation = anchor.turn();
        var mirror = anchor.reflection();
        int maxX = size.getX() - 1, maxZ = size.getZ() - 1;
        var corners = List.of(BlockPos.ZERO, new BlockPos(maxX, 0, 0),
                new BlockPos(maxX, 0, maxZ), new BlockPos(0, 0, maxZ));
        var vertices = new ArrayList<Vertex>(corners.size());
        for (BlockPos corner : corners) {
            var pos = StructureTemplate.transform(corner, mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
            vertices.add(new Vertex(pos.getX(), pos.getZ()));
        }
        int y = anchor.pos().getY();
        return new Definition(anchor.id().getPath(), GENSOKYO, vertices, buffer,
                vanillaOnly, y - buffer, y + size.getY() - 1 + buffer);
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

    private record Anchor(Identifier id, BlockPos pos, String rotation, String mirror,
                          Optional<Identifier> template, double scale) {
        Rotation turn() {
            return "180".equals(rotation) ? Rotation.CLOCKWISE_180 : Rotation.valueOf(rotation.toUpperCase(Locale.ROOT));
        }

        Mirror reflection() {
            return Mirror.valueOf(mirror.toUpperCase(Locale.ROOT));
        }

        private static final Codec<Anchor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("id").forGetter(Anchor::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Anchor::pos),
                Codec.STRING.optionalFieldOf("rotation", "NONE").forGetter(Anchor::rotation),
                Codec.STRING.optionalFieldOf("mirror", "NONE").forGetter(Anchor::mirror),
                Identifier.CODEC.optionalFieldOf("template").forGetter(Anchor::template),
                Codec.DOUBLE.optionalFieldOf("scale", 1.0).forGetter(Anchor::scale)
        ).apply(instance, Anchor::new));
    }
}
