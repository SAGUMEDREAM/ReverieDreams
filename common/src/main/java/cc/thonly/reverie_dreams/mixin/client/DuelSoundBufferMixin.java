package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.audio.DuelAudio;
import com.mojang.blaze3d.audio.SoundBuffer;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Mixin(SoundBufferLibrary.class)
public abstract class DuelSoundBufferMixin {
    @Shadow @Final private Map<Identifier, CompletableFuture<SoundBuffer>> cache;

    @Inject(method = "getCompleteBuffer", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$duelBuffer(Identifier path, CallbackInfoReturnable<CompletableFuture<SoundBuffer>> ci) {
        var clip = DuelAudio.clip(path);
        if (clip != null) {
            // The vanilla cache owns the OpenAL buffer, including cleanup on sound engine reload.
            ci.setReturnValue(cache.computeIfAbsent(path, ignored -> CompletableFuture.completedFuture(clip.buffer())));
        }
    }
}
