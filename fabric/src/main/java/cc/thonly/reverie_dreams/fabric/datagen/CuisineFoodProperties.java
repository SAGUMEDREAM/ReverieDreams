package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.FoodProperty;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractFoodIngredientProvider.Factory;
import java.util.function.Function;

final class CuisineFoodProperties {
    private CuisineFoodProperties() {}

    static void register(Function<FoodProperty, Factory> factory) {
        CuisineIngredientProperties.aquaticProducts(factory);
        CuisineFantasyProperties.bizarre(factory);
        CuisineStyleProperties.chineseStyle(factory);
        CuisineFlavorProperties.cool(factory);
        CuisineFantasyProperties.curse(factory);
        CuisineStyleProperties.culturalDepth(factory);
        CuisineFantasyProperties.darkCuisine(factory);
        CuisineFantasyProperties.dreamlike(factory);
        CuisineServingProperties.economical(factory);
        CuisineServingProperties.expensive(factory);
        CuisineFlavorProperties.fiery(factory);
        CuisineServingProperties.filling(factory);
        CuisineFantasyProperties.flaming(factory);
        CuisineFlavorProperties.fruity(factory);
        CuisineStyleProperties.gourmet(factory);
        CuisineFlavorProperties.greasy(factory);
        CuisineServingProperties.grilled(factory);
        CuisineServingProperties.goodWithAlcohol(factory);
        CuisineStyleProperties.homestyle(factory);
        CuisineStyleProperties.japaneseStyle(factory);
        CuisineServingProperties.largePartition(factory);
        CuisineFantasyProperties.legendary(factory);
        CuisineFlavorProperties.light(factory);
        CuisineStyleProperties.localSpecialty(factory);
        CuisineIngredientProperties.meat(factory);
        CuisineIngredientProperties.mushrooms(factory);
        CuisineServingProperties.mountainDelicacy(factory);
        CuisineServingProperties.oceanFlavor(factory);
        CuisineServingProperties.petite(factory);
        CuisineServingProperties.photogenic(factory);
        CuisineFantasyProperties.popularNegative(factory);
        CuisineFantasyProperties.popularPositive(factory);
        CuisineFantasyProperties.powerSurge(factory);
        CuisineFlavorProperties.raw(factory);
        CuisineFlavorProperties.salty(factory);
        CuisineStyleProperties.signature(factory);
        CuisineFlavorProperties.sour(factory);
        CuisineFlavorProperties.spicy(factory);
        CuisineFlavorProperties.sweet(factory);
        CuisineServingProperties.soupAndStew(factory);
        CuisineFantasyProperties.toxic(factory);
        CuisineFlavorProperties.umami(factory);
        CuisineFantasyProperties.unbelievable(factory);
        CuisineIngredientProperties.vegetarian(factory);
        CuisineStyleProperties.westernStyle(factory);
    }
}
