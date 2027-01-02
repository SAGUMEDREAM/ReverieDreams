package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.function.DoubleSupplier;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.IrisExclusiveUniforms$WorldInfoUniforms", remap = false)
public abstract class IrisWorldInfoUniformsMixin {
    // Iris 1.11.4 captures a null level when it builds the pipeline at the title screen.
    // Its cloudHeight supplier then returns 192 even after entering a high world.
    @ModifyArg(method = "addWorldInfoUniforms", index = 2, require = 0,
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=cloudHeight"),
                    to = @At(value = "CONSTANT", args = "stringValue=heightLimit")),
            at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/gl/uniform/UniformHolder;uniform1f("
                    + "Lnet/irisshaders/iris/gl/uniform/UniformUpdateFrequency;Ljava/lang/String;"
                    + "Ljava/util/function/DoubleSupplier;)Lnet/irisshaders/iris/gl/uniform/UniformHolder;"))
    private static DoubleSupplier reverie$liveCloudHeight(DoubleSupplier original) {
        return () -> {
            var client = Minecraft.getInstance();
            if (client.level == null || !GensokyoWorlds.isGensokyo(client.level)) {
                return original.getAsDouble();
            }
            var camera = client.gameRenderer.getMainCamera();
            return camera.attributeProbe().getValue(EnvironmentAttributes.CLOUD_HEIGHT,
                    client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        };
    }
}
