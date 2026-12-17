package cc.thonly.reverie_dreams.mixin.client;

import com.mojang.blaze3d.opengl.GlBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GlBuffer.class)
public interface DanmakuGlBufferAccessor {
    @Accessor("handle") int reverie$handle();
}
