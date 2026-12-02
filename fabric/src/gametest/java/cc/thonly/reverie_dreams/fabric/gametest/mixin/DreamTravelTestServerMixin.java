package cc.thonly.reverie_dreams.fabric.gametest.mixin;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensions;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Optional;

/** Vanilla GameTest deliberately discards datapack dimensions; include only the real dream for these tests. */
@Mixin(GameTestServer.class)
public abstract class DreamTravelTestServerMixin {
    @ModifyArg(method = "lambda$create$1", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;"), index = 0)
    private static Registry<LevelStem> reverie_dreams$includeDream(Registry<LevelStem> ignored,
                                                                 @Local(argsOnly = true) WorldLoader.DataLoadContext context) {
        var dream = context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM)
                .getValueOrThrow(RDBuiltInDimensions.DREAM_WORLD);
        var dimensions = new MappedRegistry<LevelStem>(Registries.LEVEL_STEM, Lifecycle.stable());
        dimensions.register(RDBuiltInDimensions.DREAM_WORLD, dream, new RegistrationInfo(Optional.empty(), Lifecycle.stable()));
        return dimensions.freeze();
    }
}
