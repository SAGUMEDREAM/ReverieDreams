package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.SolasWaterfall;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor", remap = false)
public abstract class IrisWaterfallMixin {
    // Run after the cloud adaptation, which can already supply the cloudHeight uniform.
    @ModifyVariable(method = "glslPreprocessSource(Ljava/lang/String;Ljava/lang/Iterable;)Ljava/lang/String;",
            at = @At("HEAD"), argsOnly = true, index = 0, order = 1100, require = 0)
    private static String reverie$adaptWaterfall(String source) {
        return SolasWaterfall.adapt(source);
    }
}
