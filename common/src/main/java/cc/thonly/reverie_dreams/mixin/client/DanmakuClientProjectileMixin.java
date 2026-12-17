package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuCollisionCandidates;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

@Mixin(ThrowableProjectile.class)
public abstract class DanmakuClientProjectileMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getHitResultOnMoveVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult reverieDreams$nativeCollisionPredicate(Entity source, Predicate<Entity> matching, Operation<HitResult> original) {
        if (source.level().isClientSide() && source.getClass() == DanmakuEntity.class && DanmakuRenderOptions.batchOrbs()) {
            matching = new DanmakuCollisionCandidates.NativePredicate(matching);
        }
        return original.call(source, matching);
    }
}
