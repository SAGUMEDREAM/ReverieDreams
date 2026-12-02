package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.world.region.NaturalSpawnRegions;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsRegionMixin {
    @Inject(method="checkSpawnRules", at=@At("HEAD"), cancellable=true)
    private static void reverie_dreams$naturalRegion(EntityType<?> type, ServerLevelAccessor level,
            EntitySpawnReason reason, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (NaturalSpawnRegions.denies(type,level,reason,pos)) cir.setReturnValue(false);
    }

    @Inject(method="checkSpawnRules", at=@At("RETURN"), cancellable=true)
    private static void reverie_dreams$undergroundDensity(EntityType<?> type, ServerLevelAccessor level,
            EntitySpawnReason reason, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && NaturalSpawnRegions.thinsUnderground(type,level,reason,pos,random))
            cir.setReturnValue(false);
    }
}
