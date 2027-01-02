package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.SolasCloudHeight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor", remap = false)
public abstract class IrisCloudHeightMixin {
    @ModifyVariable(method = "glslPreprocessSource(Ljava/lang/String;Ljava/lang/Iterable;)Ljava/lang/String;",
            at = @At("HEAD"), argsOnly = true, index = 0, require = 0)
    private static String reverie$adaptCloudHeight(String source) {
        return SolasCloudHeight.adapt(source);
    }
}
