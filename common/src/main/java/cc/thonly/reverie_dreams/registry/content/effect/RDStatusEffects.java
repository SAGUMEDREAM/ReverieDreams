package cc.thonly.reverie_dreams.registry.content.effect;

import cc.thonly.reverie_dreams.effect.AntiAlcohol;
import cc.thonly.reverie_dreams.effect.BackOfLifeEffect;
import cc.thonly.reverie_dreams.effect.ElixirOfLifeEffect;
import cc.thonly.reverie_dreams.effect.EmptyEffect;
import cc.thonly.reverie_dreams.effect.KanjuKusuriEffect;
import cc.thonly.reverie_dreams.effect.MentalDisorder;
import cc.thonly.reverie_dreams.effect.NightClarityEffect;
import cc.thonly.reverie_dreams.effect.OfudaSealEffect;
import cc.thonly.reverie_dreams.effect.TipsyEffect;
import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import cc.thonly.reverie_dreams.registry.delegate.MobEffectDelegate;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class RDStatusEffects {
    public static final List<Holder<MobEffect>> EFFECTS = new ArrayList<>();
    public static final MobEffectDelegate EMPTY = register("empty_effect", EmptyEffect::new);
    public static final MobEffectDelegate ELIXIR_OF_LIFE = register("elixir_of_life", ElixirOfLifeEffect::new);
    public static final MobEffectDelegate MENTAL_DISORDER = register("mental_disorder", MentalDisorder::new);
    public static final MobEffectDelegate BACK_OF_LIFE = register("back_of_life", BackOfLifeEffect::new);
    public static final MobEffectDelegate KANJU_KUSURI = register("kanju_kansuri", KanjuKusuriEffect::new);
    public static final MobEffectDelegate ANTI_ALCOHOL = register("anti_alcohol", AntiAlcohol::new);
    public static final MobEffectDelegate TIPSY = register("tipsy", TipsyEffect::new);
    public static final MobEffectDelegate SEALED = register("sealed", () -> new OfudaSealEffect(true));
    public static final MobEffectDelegate SEAL_RESISTANCE = register("seal_resistance", () -> new OfudaSealEffect(false));

    public static final MobEffectDelegate NIGHT_CLARITY = register("night_clarity", NightClarityEffect::new);

    public static void initialize() {
        RDMedicineEffects.initialize();
        EFFECTS.addAll(List.of(EMPTY, ELIXIR_OF_LIFE, MENTAL_DISORDER, BACK_OF_LIFE, KANJU_KUSURI, ANTI_ALCOHOL, TIPSY, SEALED, SEAL_RESISTANCE, NIGHT_CLARITY));
    }

    public static MobEffectDelegate register(String name, Supplier<MobEffect> supplier) {
        RegistrySupplier<MobEffect> registrySupplier = MCBuiltInRegistries.MOB_EFFECT.register(name, supplier);
        return MobEffectDelegate.of(registrySupplier);
    }

}
