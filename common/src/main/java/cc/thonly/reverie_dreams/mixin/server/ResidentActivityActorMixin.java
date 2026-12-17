package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A delayed chunk save must not resurrect a finished activity actor. */
@Mixin(Mob.class)
abstract class ResidentActivityActorMixin {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$removeOrphanActor(CallbackInfo callback) {
        var actor = (Mob) (Object) this;
        if (actor.level() instanceof ServerLevel level && actor.entityTags().contains("resident_activity_actor")
                && !ResidentPrototype.ownsActivityActor(level.getServer(), actor.getUUID())) {
            actor.discard(); callback.cancel();
        }
    }
}
