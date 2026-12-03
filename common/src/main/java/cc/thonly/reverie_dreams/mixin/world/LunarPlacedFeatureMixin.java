package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarOrePlacement;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlacedFeature.class)
abstract class LunarPlacedFeatureMixin {
    @WrapMethod(method = "placeWithBiomeCheck")
    private boolean reverie$placeLunarVein(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
                                            BlockPos origin, Operation<Boolean> original) {
        if (generator instanceof MoonChunkGenerator moon)
            return LunarOrePlacement.place((PlacedFeature)(Object)this, level, moon, origin,
                    () -> original.call(level, generator, random, origin));
        return original.call(level, generator, random, origin);
    }
}
