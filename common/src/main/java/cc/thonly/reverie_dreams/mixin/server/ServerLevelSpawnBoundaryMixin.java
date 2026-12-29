package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundary;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Natural spawning, spawners and spawn eggs all end up here.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSpawnBoundaryMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$refuseMobOutsideMap(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (GensokyoBoundary.refuseMobSpawn(level, entity)
                || cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection.isField(level)
                && (entity instanceof net.minecraft.world.Container || entity instanceof net.minecraft.world.entity.Mob)) {
            cir.setReturnValue(false);
        }
    }
}
