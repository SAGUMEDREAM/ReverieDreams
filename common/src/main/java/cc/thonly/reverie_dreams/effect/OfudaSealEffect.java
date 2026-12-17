package cc.thonly.reverie_dreams.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class OfudaSealEffect extends MobEffect {
    public OfudaSealEffect(boolean sealed) {
        super(sealed ? MobEffectCategory.HARMFUL : MobEffectCategory.NEUTRAL, sealed ? 0x4668A4 : 0xA0B0C0);
    }
}
