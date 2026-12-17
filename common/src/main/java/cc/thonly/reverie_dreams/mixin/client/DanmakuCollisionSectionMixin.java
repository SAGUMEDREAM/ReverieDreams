package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuCollisionCandidates;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import net.minecraft.util.ClassInstanceMultiMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mixin(EntitySection.class)
public abstract class DanmakuCollisionSectionMixin<T extends EntityAccess> implements DanmakuCollisionCandidates.Section {
    @Shadow @Final private ClassInstanceMultiMap<T> storage;
    @Unique private List<T> reverieDreams$collisionCandidates;

    @Override
    public void reverieDreams$visitCollisionCandidates(AABB box, Consumer<Entity> output) {
        if (this.reverieDreams$collisionCandidates == null) {
            this.reverieDreams$collisionCandidates = new ArrayList<>();
            for (T entity : this.storage) {
                // This exact class always returns false from canBeHitByProjectile().
                // Keep subclasses: addons may give them different collision behavior.
                if (entity.getClass() != DanmakuEntity.class) {
                    this.reverieDreams$collisionCandidates.add(entity);
                }
            }
        }
        for (T entity : this.reverieDreams$collisionCandidates) {
            if (entity.getBoundingBox().intersects(box)) {
                output.accept((Entity) entity);
            }
        }
    }

    @Inject(method = "add", at = @At("RETURN"))
    private void reverieDreams$addCandidate(T entity, CallbackInfo ci) {
        if (this.reverieDreams$collisionCandidates != null && entity.getClass() != DanmakuEntity.class) {
            this.reverieDreams$collisionCandidates.add(entity);
        }
    }

    @Inject(method = "remove", at = @At("RETURN"))
    private void reverieDreams$removeCandidate(T entity, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && this.reverieDreams$collisionCandidates != null) {
            this.reverieDreams$collisionCandidates.remove(entity);
        }
    }
}
