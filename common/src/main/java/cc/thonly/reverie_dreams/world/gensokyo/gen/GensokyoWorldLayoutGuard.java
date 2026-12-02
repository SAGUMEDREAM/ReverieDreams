package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensions;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Runs before any ServerLevel or regeneration job can open/move the old dimension. */
public final class GensokyoWorldLayoutGuard {
    private GensokyoWorldLayoutGuard() {}

    public static void beforeLevels(MinecraftServer server) {
        if(!GensokyoFeature.isEnabled())return;
        var stem=server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM).getValue(RDBuiltInDimensions.GENSOKYO);
        if(stem==null||!(stem.generator() instanceof GensokyoChunkGenerator current)
                ||!current.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP))return;
        var map=current.mapData();
        requireDimensionBounds(map,stem.type().value().minY(),stem.type().value().height());
        var saved=server.getWorldGenSettings().dimensions().dimensions().get(RDBuiltInDimensions.GENSOKYO);
        var savedLayout=saved!=null&&saved.generator() instanceof GensokyoChunkGenerator generator
                &&generator.mapId().equals(current.mapId())?generator.savedLayout():null;
        validate(server.getDataStorage(),server.getWorldPath(LevelResource.ROOT),map,savedLayout);
    }

    static void requireDimensionBounds(GensokyoMapData map,int minY,int height) {
        if(minY!=map.minY()||height!=map.worldHeight())throw new IllegalStateException("Gensokyo dimension bounds disagree with map resources: dimension="
                +minY+"/"+height+", map="+map.minY()+"/"+map.worldHeight()+". Refusing truncated-height generation.");
    }

    static Path stateFile(Path world) {
        return GensokyoWorldLayoutState.TYPE.id().withSuffix(".dat").resolveAgainst(world.resolve("data"));
    }

    static void validate(SavedDataStorage storage,Path world,GensokyoMapData current,GensokyoVerticalLayout savedLayout) {
        var state=storage.get(GensokyoWorldLayoutState.TYPE);
        Path file=stateFile(world);
        if(state==null&&Files.exists(file))throw new IllegalStateException("Unreadable Gensokyo vertical layout record: "+file);
        if(state!=null)state.layout.requireCompatible(current);
        if(savedLayout!=null)savedLayout.requireCompatible(current);
        if(state==null&&savedLayout==null&&hasDimensionFiles(world))GensokyoVerticalLayout.LEGACY.requireCompatible(current);
        if(state!=null)return;
        storage.set(GensokyoWorldLayoutState.TYPE,new GensokyoWorldLayoutState(GensokyoVerticalLayout.of(current)));
        storage.saveAndJoin();
        // Vanilla only logs failed writes. Read back before allowing the first chunk to be created.
        try {
            var disk=GensokyoVerticalLayout.CODEC.parse(NbtOps.INSTANCE,
                    NbtIo.readCompressed(file,NbtAccounter.unlimitedHeap()).get("data")).getOrThrow();
            disk.requireCompatible(current);
        }catch(IOException|RuntimeException failure) {
            throw new IllegalStateException("Gensokyo layout was not safely persisted; refusing dimension creation: "+file,failure);
        }
    }

    private static boolean hasDimensionFiles(Path world) {
        Path directory=DimensionType.getStorageFolder(RDBuiltinLevels.GENSOKYO,world);
        if(!Files.exists(directory))return false;
        try(var entries=Files.find(directory,3,(path,attributes)->attributes.isRegularFile())) {
            return entries.findAny().isPresent();
        }catch(IOException failure) {
            throw new IllegalStateException("Cannot inspect existing Gensokyo dimension: "+directory,failure);
        }
    }
}
