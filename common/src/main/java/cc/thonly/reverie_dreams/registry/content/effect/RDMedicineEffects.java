package cc.thonly.reverie_dreams.registry.content.effect;

import cc.thonly.reverie_dreams.effect.HerbalMedicineEffect;
import cc.thonly.reverie_dreams.registry.delegate.MobEffectDelegate;
import java.util.List;

public final class RDMedicineEffects {
    public static final MobEffectDelegate HERBAL_RECOVERY = RDStatusEffects.register("herbal_recovery", () -> new HerbalMedicineEffect(0x86A54B, true));
    public static final MobEffectDelegate POISON_GUARD = RDStatusEffects.register("poison_guard", () -> new HerbalMedicineEffect(0xB6A65B, false));
    public static final MobEffectDelegate WARMTH = RDStatusEffects.register("warmth", () -> new HerbalMedicineEffect(0xD18748, false));
    public static final MobEffectDelegate COOLING = RDStatusEffects.register("cooling", () -> new HerbalMedicineEffect(0x77B5A9, false));
    public static final MobEffectDelegate BREATH_RESERVE = RDStatusEffects.register("breath_reserve", () -> new HerbalMedicineEffect(0x6A9FBE, false));
    public static final List<MobEffectDelegate> ALL = List.of(HERBAL_RECOVERY, POISON_GUARD, WARMTH, COOLING, BREATH_RESERVE);
    public static void initialize() {
        RDStatusEffects.EFFECTS.addAll(ALL);
    }
    private RDMedicineEffects() {}
}
