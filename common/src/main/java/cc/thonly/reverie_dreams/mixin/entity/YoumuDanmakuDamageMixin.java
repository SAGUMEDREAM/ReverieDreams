package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.item.weapon.YoumuSwordCombat;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Supplies incoming velocity without changing shared danmaku damage/ownership semantics.
 */
@Mixin(BaseDanmakuEntity.class)
public abstract class YoumuDanmakuDamageMixin {
    @WrapMethod(method = "applyDamage")
    private float youmu$projectileDirection(Entity target, Entity owner, Operation<Float> original) {
        return YoumuSwordCombat.projectileDamage((BaseDanmakuEntity) (Object) this, () -> original.call(target, owner));
    }
}
