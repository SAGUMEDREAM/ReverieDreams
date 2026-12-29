package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarOrePlacement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(OreFeature.class)
abstract class LunarOreFeatureMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/WorldGenLevel;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int reverie$veinHeight(WorldGenLevel level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        // During replay the origin may be in the adjacent chunk. The vanilla scan is
        // only an early-out for empty air; the actual ore still requires its host rock.
        return LunarOrePlacement.replaying() ? level.getMaxY() : original.call(level,type,x,z);
    }

    @WrapOperation(method = "doPlace", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/WorldGenLevel;ensureCanWrite(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean reverie$clipLunarVein(WorldGenLevel level, BlockPos position, Operation<Boolean> original) {
        return LunarOrePlacement.canWrite(level, position) && original.call(level, position);
    }
}
