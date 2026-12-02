package cc.thonly.reverie_dreams.fabric.datagen;

import com.google.gson.JsonParser;
import com.google.common.hash.Hashing;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoFarmlandTerrain;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.*;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Compiles the surveyed polygon plan; the compressed JSON is an authoring source only. */
public final class GensokyoFarmlandProvider implements DataProvider {
    private final Path output;
    public GensokyoFarmlandProvider(FabricPackOutput output) { this.output=output.getOutputFolder(); }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(()->{
            try (var resource=GensokyoFarmlandProvider.class.getResourceAsStream("/datagen/human-farmland-plan.json.gz")) {
                if(resource==null)throw new IOException("Missing farmland authoring source");
                var root=JsonParser.parseReader(new InputStreamReader(new GZIPInputStream(resource),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                if(root.get("version").getAsInt()!=2)throw new IOException("Unsupported farmland source");
                int width=root.getAsJsonArray("size").get(0).getAsInt(),depth=root.getAsJsonArray("size").get(1).getAsInt();
                if(width<=0||depth<=0||(long)width*depth>16_000_000)throw new IOException("Invalid farmland extent");
                var map=GensokyoMapLoader.get(GensokyoChunkGenerator.DEFAULT_MAP);
                int x0=root.getAsJsonArray("origin").get(0).getAsInt(),z0=root.getAsJsonArray("origin").get(1).getAsInt();
                String survey=root.get("terrain_sha256").getAsString();
                String actualSurvey=GensokyoFarmlandTerrain.fingerprint(map,x0,z0,width,depth);
                if(!survey.equals(actualSurvey))
                    throw new IOException("Farmland terrain/roads changed; review the authoring survey: expected "+survey+", actual "+actualSurvey);
                int sourceSea=root.get("sea_level").getAsInt();
                var bytes=new ByteArrayOutputStream();
                try(var out=new DataOutputStream(new GZIPOutputStream(bytes))) {
                    out.writeInt(0x52444632);out.writeInt(map.mapVersion());out.writeInt(sourceSea);out.writeUTF(survey);
                    for(var value:root.getAsJsonArray("origin"))out.writeInt(value.getAsInt());
                    out.writeInt(width);out.writeInt(depth);
                    var runs=root.getAsJsonArray("runs");out.writeInt(runs.size());int previousEnd=0;
                    for(var element:runs) {
                        var row=element.getAsJsonArray();int start=row.get(0).getAsInt(),length=row.get(1).getAsInt();
                        int kind=row.get(2).getAsInt(),parcel=row.get(3).getAsInt(),y=row.get(4).getAsInt();
                        int targetY=y+map.seaLevel()-sourceSea;
                        if(start<previousEnd||length<=0||(long)start+length>(long)width*depth||kind<1||kind>7||parcel<0||parcel>4095||y<4||y>32767||targetY<map.minY()+4||targetY>=map.minY()+map.worldHeight()-40||(kind==1&&parcel==0))
                            throw new IOException("Invalid farmland run at "+start);
                        out.writeInt(start);out.writeInt(length);out.writeByte(kind);out.writeShort(parcel);out.writeShort(y);previousEnd=start+length;
                    }
                    var buildings=root.getAsJsonArray("buildings");out.writeInt(buildings.size());
                    for(var element:buildings) {
                        var b=element.getAsJsonObject();out.writeUTF(b.get("id").getAsString());out.writeUTF(b.get("variant").getAsString());
                        for(String key:new String[]{"x","y","z","rotation","width","depth"})out.writeInt(b.get(key).getAsInt());
                    }
                }
                byte[] content=bytes.toByteArray();cache.writeIfNeeded(output.resolve("data/reverie_dreams/gensokyo/human_farmland.bin.gz"),content,Hashing.sha1().hashBytes(content));
            } catch(IOException e) {throw new IllegalStateException("Cannot compile human farmland",e);}
        });
    }
    @Override public String getName(){return "Human plain farmland layout";}
}
