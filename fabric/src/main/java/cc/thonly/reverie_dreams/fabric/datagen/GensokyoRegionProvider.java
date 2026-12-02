package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.world.region.NaturalSpawnRegions;
import com.google.gson.*;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.*;
import net.minecraft.nbt.*;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;

/** Default regions follow the authored village wall and fixed treehouse template. */
public final class GensokyoRegionProvider implements DataProvider {
    private final Path output;
    public GensokyoRegionProvider(FabricPackOutput output) {this.output=output.getOutputFolder();}
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        try {
            Path source=GensokyoStructureTemplateProvider.structureDirectory();
            var wall=NbtIo.readCompressed(source.resolve("human_village_wall.nbt"),NbtAccounter.unlimitedHeap());
            var points=wall.getListOrEmpty("reverie_village_boundary");
            if(points.size()<3)throw new IllegalStateException("Missing authored village boundary");
            var origin=wall.getIntArray("reverie_village_boundary_origin").orElseThrow();var vertices=new JsonArray();
            for(int i=0;i<points.size();i++) {int[] p=points.getIntArray(i).orElseThrow();var pair=new JsonArray();pair.add(origin[0]+p[0]);pair.add(origin[1]+p[1]);vertices.add(pair);}
            var region=new JsonObject();region.addProperty("id","human_village");region.addProperty("dimension","reverie_dreams:gensokyo");region.addProperty("buffer",NaturalSpawnRegions.VILLAGE_BUFFER);region.add("vertices",vertices);
            var regions=new JsonArray();regions.add(region);var root=new JsonObject();root.add("regions",regions);
            addTreehouse(source, regions);
            root.addProperty("default_revision", 1);
            root.addProperty("gensokyo_sea_level", cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader
                    .get(cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator.DEFAULT_MAP).seaLevel());
            NaturalSpawnRegions.parse(root);
            return DataProvider.saveStable(cache,root,output.resolve("data/reverie_dreams/regions.json"));
        }catch(java.io.IOException e){throw new IllegalStateException("Could not export village region",e);}
    }

    private static void addTreehouse(Path source, JsonArray regions) throws java.io.IOException {
        JsonObject map;
        try (var reader = Files.newBufferedReader(source.getParent().getParent().resolve("gensokyo/map.json"))) {
            map = JsonParser.parseReader(reader).getAsJsonObject();
        }
        for (var value : map.getAsJsonArray("anchors")) {
            var anchor = value.getAsJsonObject();
            if (!anchor.get("id").getAsString().equals("reverie_dreams:three_fairies_new_house")) continue;
            var template = NbtIo.readCompressed(source.resolve("three_fairies_new_house.nbt"), NbtAccounter.unlimitedHeap());
            var size = template.getListOrEmpty("size");
            int sx = size.getInt(0).orElseThrow(), sy = size.getInt(1).orElseThrow(), sz = size.getInt(2).orElseThrow();
            var origin = anchor.getAsJsonArray("pos");
            int x = origin.get(0).getAsInt(), y = origin.get(1).getAsInt(), z = origin.get(2).getAsInt();
            var rotation = net.minecraft.world.level.block.Rotation.valueOf(anchor.get("rotation").getAsString());
            var mirror = net.minecraft.world.level.block.Mirror.valueOf(anchor.get("mirror").getAsString());
            var vertices = new JsonArray();
            for (int[] corner : new int[][]{{0,0},{sx-1,0},{sx-1,sz-1},{0,sz-1}}) {
                int dx = mirror == net.minecraft.world.level.block.Mirror.FRONT_BACK ? -corner[0] : corner[0];
                int dz = mirror == net.minecraft.world.level.block.Mirror.LEFT_RIGHT ? -corner[1] : corner[1];
                var p = new net.minecraft.core.BlockPos(dx, 0, dz).rotate(rotation);
                var pair = new JsonArray();pair.add(x+p.getX());pair.add(z+p.getZ());vertices.add(pair);
            }
            var region = new JsonObject();
            region.addProperty("id", "three_fairies_new_house");
            region.addProperty("dimension", "reverie_dreams:gensokyo");
            region.addProperty("vanilla_monsters_only", true);
            region.addProperty("min_y", y-16);region.addProperty("max_y", y+sy-1+16);
            region.addProperty("buffer", 16);region.add("vertices", vertices);regions.add(region);
            return;
        }
        throw new IllegalStateException("Missing treehouse anchor for natural spawn region");
    }
    @Override public String getName(){return "Gensokyo polygon regions";}
}
