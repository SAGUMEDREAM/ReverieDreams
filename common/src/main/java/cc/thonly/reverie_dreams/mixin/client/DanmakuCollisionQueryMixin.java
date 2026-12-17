package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuCollisionCandidates;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.function.Predicate;

@Mixin(ProjectileUtil.class)
public abstract class DanmakuCollisionQueryMixin {
    @WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> reverieDreams$collisionCandidates(Level level, Entity source, AABB box,
                                                                 Predicate<? super Entity> matching, Operation<List<Entity>> original) {
        if (matching instanceof DanmakuCollisionCandidates.NativePredicate && source != null
                && level.isClientSide() && source.getClass() == DanmakuEntity.class && DanmakuRenderOptions.batchOrbs()) {
            var candidates = DanmakuCollisionCandidates.query(level, source, box, matching);
            if (candidates != null) {
                return candidates;
            }
        }
        return original.call(level, source, box, matching);
    }
}
