package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.SpawnRuleFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
    @Inject(method = "mobsAt", at = @At("RETURN"), cancellable = true)
    private static void reverieDreams$filter(ServerLevel level, StructureManager structures, ChunkGenerator generator,
            MobCategory category, BlockPos pos, Holder<Biome> biome, CallbackInfoReturnable<WeightedList<SpawnerData>> cir) {
        if (category == MobCategory.MONSTER || category == MobCategory.WATER_AMBIENT)
            cir.setReturnValue(SpawnRuleFilter.filter(cir.getReturnValue(), level.getGameRules(), category));
    }
}
