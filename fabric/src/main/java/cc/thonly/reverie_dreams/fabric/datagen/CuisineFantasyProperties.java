package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.FoodProperty;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractFoodIngredientProvider.Factory;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import java.util.function.Function;

final class CuisineFantasyProperties {
    private CuisineFantasyProperties() {}

    static void bizarre(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.BIZARRE)
                .add(RDCuisineItems.STINKY_TOFU)
                .add(RDCuisineItems.SCARLET_DEVILS_CAKE)
                .add(RDCuisineItems.PSEUDO_JIRITAMA)
                .add(RDCuisineItems.CRISP_CYCLONE)
                .add(RDCuisineItems.LOOKING_UP_AT_THE_CEILING_FRUIT_PIE)
                .add(RDCuisineItems.BEETLE_STEAMED_CAKE)
                .add(RDCuisineItems.HELL_THRILL_WARNING)
                .add(RDCuisineItems.SKINNY_HORSE_DUMPLING)
                .add(RDCuisineItems.FRIED_TOMATO_STRIPS)
                .add(RDCuisineItems.REVERSING_THE_WORLD)
                .add(RDCuisineItems.THE_BEAUTY_OF_HAN_PALACE)
                .add(RDCuisineItems.POISONOUS_GARDEN)
                .add(RDCuisineItems.BAMBOO_TUBE_ROASTED_DRUNKEN_SHRIMP)
                .build();
    }

    static void curse(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.CURSE)
                .add(RDCuisineItems.POISONOUS_GARDEN)
                .build();
    }

    static void darkCuisine(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.DARK_CUISINE)
                .add(RDCuisineItems.DARK_CUISINE)
                .build();
    }

    static void dreamlike(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.DREAMLIKE)
                .add(RDCuisineItems.UDUMBARA_CAKE)
                .add(RDCuisineItems.COLORFUL_JADE_FRIED_BUNS)
                .add(RDCuisineItems.MAOYU_TRICOLOR_ICE_CREAM)
                .add(RDCuisineItems.SCARLET_DEVILS_CAKE)
                .add(RDCuisineItems.UNCONSCIOUS_MONSTER_MOUSSE)
                .add(RDCuisineItems.PSEUDO_JIRITAMA)
                .add(RDCuisineItems.SEVEN_COLORED_YOKAN)
                .add(RDCuisineItems.BURNT_PUDDING)
                .add(RDCuisineItems.FISH_LEAPS_OVER_DRAGON_GATE)
                .add(RDCuisineItems.FRIGHT_ADVENTURE)
                .add(RDCuisineItems.LUOHAN_VEGETARIAN)
                .add(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP)
                .add(RDCuisineItems.LOTUS_FISH_RICE_BOWL)
                .add(RDCuisineItems.REVERSING_THE_WORLD)
                .add(RDCuisineItems.FLOWERS_BIRDS_WIND_AND_MOON)
                .add(RDCuisineItems.THE_DREAM)
                .add(RDCuisineItems.A_LITTLE_SWEET_POISON)
                .add(RDCuisineItems.CATS_PLAYING_IN_WATER)
                .add(RDCuisineItems.SEA_URCHIN_SHINGEN_PANCAKE)
                .add(RDCuisineItems.MAD_HATTER_TEA_PARTY)
                .add(RDCuisineItems.PEACH_BLOSSOM_GLAZE_ROLL)
                .build();
    }

    static void flaming(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.FLAMING)
                .add(RDCuisineItems.PHOENIX)
                .add(RDCuisineItems.BOILED_FISH)
                .add(RDCuisineItems.REVERSING_THE_WORLD)
                .add(RDCuisineItems.TWO_HEAVENS_ONE_STYLE)
                .add(RDCuisineItems.HULA_SOUP)
                .build();
    }

    static void legendary(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.LEGENDARY)
                .add(RDCuisineItems.UDUMBARA_CAKE)
                .add(RDCuisineItems.BEEF_WELLINGTON)
                .add(RDCuisineItems.TAKETORIHIME)
                .add(RDCuisineItems.PHOENIX)
                .add(RDCuisineItems.HORAI_DAMA_NO_EDA)
                .add(RDCuisineItems.COLORFUL_JADE_FRIED_BUNS)
                .add(RDCuisineItems.PSEUDO_JIRITAMA)
                .add(RDCuisineItems.GENSOKYO_BUDDHA_JUMPS_OVER_THE_WALL)
                .add(RDCuisineItems.OEDO_BOAT_FESTIVAL)
                .add(RDCuisineItems.PIRATE_BACON)
                .add(RDCuisineItems.LOTUS_FISH_RICE_BOWL)
                .add(RDCuisineItems.THE_BEAUTY_OF_HAN_PALACE)
                .add(RDCuisineItems.LONGYIN_PEACH)
                .add(RDCuisineItems.THE_SOURCE_OF_LIFE)
                .add(RDCuisineItems.THE_MARS)
                .build();
    }

    static void popularNegative(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.POPULAR_NEGATIVE)
                .build();
    }

    static void popularPositive(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.POPULAR_POSITIVE)
                .build();
    }

    static void powerSurge(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.POWER_SURGE)
                .add(RDCuisineItems.STRENGTH_SOUP)
                .add(RDCuisineItems.MAGMA)
                .add(RDCuisineItems.GOLDEN_CRISPY_FISH_CAKE)
                .add(RDCuisineItems.GENSOKYO_BUDDHA_JUMPS_OVER_THE_WALL)
                .add(RDCuisineItems.SCREAMING_ODEN)
                .add(RDCuisineItems.BEETLE_STEAMED_CAKE)
                .add(RDCuisineItems.GIANT_TAMAGOYAKI)
                .add(RDCuisineItems.REFRESHING_PUDDING)
                .add(RDCuisineItems.BURNT_PUDDING)
                .add(RDCuisineItems.HELL_THRILL_WARNING)
                .add(RDCuisineItems.FRIGHT_ADVENTURE)
                .add(RDCuisineItems.PIRATE_BACON)
                .add(RDCuisineItems.ASSORTED_TEMPURA)
                .add(RDCuisineItems.FANTASY_IS_ALL_THE_RAGE)
                .add(RDCuisineItems.BEEF_HOT_POT)
                .build();
    }

    static void toxic(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.TOXIC)
                .build();
    }

    static void unbelievable(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.UNBELIEVABLE)
                .add(RDCuisineItems.UDUMBARA_CAKE)
                .add(RDCuisineItems.BEAR_PAW)
                .add(RDCuisineItems.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD)
                .add(RDCuisineItems.HONEY_BBQ_PORK)
                .add(RDCuisineItems.FLOWING_WATER_NOODLES)
                .add(RDCuisineItems.MOON_CAKE)
                .add(RDCuisineItems.MAOYU_LAVA_TOFU)
                .add(RDCuisineItems.SEA_URCHIN_SHINGEN_PANCAKE)
                .add(RDCuisineItems.SEVEN_COLORED_YOKAN)
                .add(RDCuisineItems.FRIGHT_ADVENTURE)
                .add(RDCuisineItems.YUNSHAN_COTTON_CANDY)
                .add(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP)
                .add(RDCuisineItems.LOTUS_FISH_RICE_BOWL)
                .add(RDCuisineItems.FRIED_TOMATO_STRIPS)
                .add(RDCuisineItems.BRAISED_PORK_WITH_PEACH)
                .add(RDCuisineItems.REVERSING_THE_WORLD)
                .add(RDCuisineItems.FLOWERS_BIRDS_WIND_AND_MOON)
                .add(RDCuisineItems.CATS_PLAYING_IN_WATER)
                .add(RDCuisineItems.MAD_HATTER_TEA_PARTY)
                .add(RDCuisineItems.LONGYIN_PEACH)
                .add(RDCuisineItems.MOLECULAR_EGG)
                .add(RDCuisineItems.THE_SOURCE_OF_LIFE)
                .add(RDCuisineItems.THE_MARS)
                .build();
    }
}
