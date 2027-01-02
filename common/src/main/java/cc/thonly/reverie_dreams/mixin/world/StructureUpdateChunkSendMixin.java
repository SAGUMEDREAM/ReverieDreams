package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateGate;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class StructureUpdateChunkSendMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "getChunkToSend", at = @At("HEAD"), cancellable = true)
    private void reverie$holdUncommittedStructure(long chunk, CallbackInfoReturnable<LevelChunk> ci) {
        if (StructureUpdateGate.blocks(level, chunk))
            ci.setReturnValue(null);
    }
}
