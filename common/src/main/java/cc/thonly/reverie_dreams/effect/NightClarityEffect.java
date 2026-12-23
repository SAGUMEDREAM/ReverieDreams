package cc.thonly.reverie_dreams.effect;

import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class NightClarityEffect extends MobEffect {
    public NightClarityEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFC64A);
    }

    public static void onEat(LivingEntity user, ItemStack stack) {
        int seconds;
        if (stack.is(RDIngredientItems.HAGFISH.asItem())) {
            seconds = 30;
        } else if (stack.is(RDCuisineItems.GRILLED_HAGFISH.asItem())
                || stack.is(RDCuisineItems.FRIED_HAGFISH.asItem())
                || stack.is(RDCuisineItems.BRAISED_EEL.asItem())
                || stack.is(RDCuisineItems.EEL_EGG_DONBURI.asItem())
                || stack.is(RDCuisineItems.ASSORTED_TEMPURA.asItem())
                || stack.is(RDCuisineItems.SNOW_WHITE.asItem())
                || stack.is(RDCuisineItems.THE_BEAUTY_OF_HAN_PALACE.asItem())
                || stack.is(RDCuisineItems.POISONOUS_GARDEN.asItem())) {
            seconds = 120;
        } else {
            return;
        }
        user.addEffect(new MobEffectInstance(RDStatusEffects.NIGHT_CLARITY.builtInHolder(), seconds * 20));
    }
}
