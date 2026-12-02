package cc.thonly.reverie_dreams.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class HerbalMedicineEffect extends MobEffect {
    private final boolean recovery;
    public HerbalMedicineEffect(int color, boolean recovery) {
        super(MobEffectCategory.BENEFICIAL, color);
        this.recovery = recovery;
    }
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return recovery && duration % 40 == 0;
    }
    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.heal(1.0F);
        return true;
    }
}
