package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuGlow;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import dev.architectury.platform.Platform;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.SequencedMap;

@Mixin(RenderBuffers.class)
public abstract class DanmakuRenderBuffersMixin {
    // BufferSource flushes dynamic geometry before the fixed translucent item sheet.
    // Let the main world buffer own this layer and flush it after both item sheets.
    @ModifyArg(method = "<init>", index = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/renderer/MultiBufferSource;immediateWithBuffers(Ljava/util/SequencedMap;Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;)Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"))
    private SequencedMap<RenderType, ByteBufferBuilder> reverie$danmakuGlow(
            SequencedMap<RenderType, ByteBufferBuilder> buffers) {
        if (Platform.isModLoaded("iris")) {
            buffers.computeIfAbsent(DanmakuGlow.layer(), type -> new ByteBufferBuilder(type.bufferSize()));
        }
        return buffers;
    }
}
