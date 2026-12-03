package cc.thonly.reverie_dreams.mixin.entity;

import org.spongepowered.asm.mixin.Unique;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import cc.thonly.reverie_dreams.api.registry.tag.ConventionalEntityTypeTags;
import cc.thonly.reverie_dreams.item.armor.CrownOfTheUnderworldItem;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Mob.class})
public class MobMixin implements CrownOfTheUnderworldItem.Retaliation {
    @Unique
    private Map<UUID, Long> reverie_dreams$retaliation;

    @Override
    public void reverie_dreams$allowRetaliation(LivingEntity attacker) {
        long now = attacker.level().getGameTime();
        if (this.reverie_dreams$retaliation == null) this.reverie_dreams$retaliation = new HashMap<>();
        this.reverie_dreams$retaliation.values().removeIf(expiry -> expiry <= now);
        this.reverie_dreams$retaliation.put(attacker.getUUID(), now + 160);
    }

    @Unique
    private boolean reverie_dreams$protectedByCrown(Mob mob, LivingEntity target) {
        return target != null && mob.is(EntityTypeTags.UNDEAD) && CrownOfTheUnderworldItem.hasEquipment(target)
                && mob.getType() != EntityType.WITHER
                && !mob.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES)
                && (this.reverie_dreams$retaliation == null ||
                    this.reverie_dreams$retaliation.getOrDefault(target.getUUID(), 0L) <= mob.level().getGameTime());
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"))
    private void reverie_dreams$endRetaliation(CallbackInfo ci) {
        Mob mob = (Mob)(Object)this;
        if (reverie_dreams$protectedByCrown(mob, mob.getTarget())) mob.setTarget(null);
    }

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    public void reverie_dreams$ignoreAttack(LivingEntity target, CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (reverie_dreams$protectedByCrown(mob, target)) {
            ci.cancel();
        }
    }
}
