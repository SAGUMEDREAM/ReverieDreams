package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.time.TimeFields;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.ArrayList;
import java.util.List;

@Mixin(Level.class)
public abstract class TimeFieldLevelMixin implements TimeFields.Access {
    @Unique private final List<TimeFields.Field> reverie_dreams$fields = new ArrayList<>();
    @Override public List<TimeFields.Field> reverie_dreams$timeFields() { return this.reverie_dreams$fields; }

    @Inject(method = "shouldTickBlocksAt(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$pauseBlockEntity(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!this.reverie_dreams$fields.isEmpty() && TimeFields.remaining((Level)(Object)this, pos) > 0) cir.setReturnValue(false);
    }
}
