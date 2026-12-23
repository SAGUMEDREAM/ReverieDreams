package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoStructureChunkState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(LevelChunk.class)
public abstract class GensokyoStructureLevelChunkMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void reverie$livestockDoor(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
        if(!state.is(Blocks.SPRUCE_DOOR)||!state.getValue(DoorBlock.OPEN))return;
        var old=cir.getReturnValue();
        if(old==null||old.is(Blocks.SPRUCE_DOOR)&&old.getValue(DoorBlock.OPEN))return;
        var chunk=(LevelChunk)(Object)this;
        if(chunk.getLevel() instanceof ServerLevel level&&level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator){
            var ready=generator.prepareAuthoredStructures(level);
            if(ready.isDone()&&!ready.isCompletedExceptionally())ready.join().livestockDoorOpened(pos);
        }
    }
    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V", at = @At("RETURN"))
    private void reverie$promote(ServerLevel level, ProtoChunk proto, LevelChunk.PostLoadProcessor postLoad, CallbackInfo ci) {
        GensokyoStructureChunkState.copy(proto, (LevelChunk) (Object) this);
    }
}
