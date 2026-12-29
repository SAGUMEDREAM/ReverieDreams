package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.audio.DuelAudio;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SoundManager.class)
public abstract class DuelSoundManagerMixin {
    @Shadow @Final private Map<Identifier, WeighedSoundEvents> registry;

    @Inject(method = "apply(Lnet/minecraft/client/sounds/SoundManager$Preparations;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    private void reverieDreams$localDuelSounds(CallbackInfo ci) {
        DuelAudio.reload(registry);
    }
}
