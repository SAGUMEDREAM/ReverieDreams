package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.FoodProperty;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractFoodIngredientProvider.Factory;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import java.util.function.Function;

final class CuisineFlavorProperties {
    private CuisineFlavorProperties() {}

    static void cool(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.COOL)
                .add(RDCuisineItems.VEGETABLE_SPECIAL)
                .add(RDCuisineItems.COLD_DISH_CARVING)
                .add(RDCuisineItems.PEACH_BLOSSOM_SOUP)
                .add(RDCuisineItems.FLOWING_WATER_NOODLES)
                .add(RDCuisineItems.MAOYU_TRICOLOR_ICE_CREAM)
                .add(RDCuisineItems.SAKURA_PUDDING)
                .add(RDCuisineItems.REFRESHING_PUDDING)
                .add(RDCuisineItems.BURNT_PUDDING)
                .add(RDCuisineItems.LUOHAN_VEGETARIAN)
                .add(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP)
                .add(RDCuisineItems.TAICHI_BAGUA_FISH_MAW)
                .add(RDCuisineItems.REVERSING_THE_WORLD)
                .add(RDCuisineItems.THE_DREAM)
                .add(RDCuisineItems.CATS_PLAYING_IN_WATER)
                .add(RDCuisineItems.SEA_URCHIN_SHINGEN_PANCAKE)
                .add(RDCuisineItems.MOONLIGHT_OVER_LOTUS_POND)
                .add(RDCuisineItems.LONGYIN_PEACH)
                .build();
    }

    static void greasy(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.GREASY)
                .add(RDCuisineItems.FRIED_PORK_SHREDS)
                .add(RDCuisineItems.BRAISED_EEL)
                .add(RDCuisineItems.POTATO_CROQUETTES)
                .add(RDCuisineItems.GAME_SOUP)
                .add(RDCuisineItems.FRIED_HAGFISH)
                .add(RDCuisineItems.BISCAY_BISCUITS)
                .add(RDCuisineItems.FRIED_TOFU)
                .add(RDCuisineItems.FRIED_PORK_CUTLET)
                .add(RDCuisineItems.BUTTER_STEAK)
                .add(RDCuisineItems.HONEY_BBQ_PORK)
                .add(RDCuisineItems.FRIED_SHRIMP_TEMPURA)
                .add(RDCuisineItems.GOLDEN_CRISPY_FISH_CAKE)
                .add(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW)
                .add(RDCuisineItems.SALMON_TEMPURA)
                .add(RDCuisineItems.CHEESE_EGG)
                .add(RDCuisineItems.ONE_HIT_KILL)
                .add(RDCuisineItems.HELL_THRILL_WARNING)
                .add(RDCuisineItems.PAN_FRIED_MUSHROOM_MEAT_ROLL)
                .add(RDCuisineItems.ASSORTED_TEMPURA)
                .add(RDCuisineItems.FANTASY_IS_ALL_THE_RAGE)
                .build();
    }

    static void light(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.LIGHT)
                .add(RDCuisineItems.TOFU_MISO)
                .add(RDCuisineItems.COLD_TOFU)
                .add(RDCuisineItems.TOFU_POT)
                .add(RDCuisineItems.DEW_BOILED_EGGS)
                .add(RDCuisineItems.COLD_DISH_CARVING)
                .add(RDCuisineItems.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD)
                .add(RDCuisineItems.REAL_SEAFOOD_MISO_SOUP)
                .add(RDCuisineItems.COOKING_TOFU)
                .add(RDCuisineItems.MOON_LOVERS)
                .add(RDCuisineItems.BAMBOO_STEAMED_EGG)
                .add(RDCuisineItems.NIGIRI_SUSHI)
                .add(RDCuisineItems.PUMPKIN_SHRIMP_CAKE)
                .add(RDCuisineItems.LUOHAN_VEGETARIAN)
                .add(RDCuisineItems.HOLY_WHITE_LOTUS_SEED_CAKE)
                .add(RDCuisineItems.PINE_NUT_CAKE)
                .add(RDCuisineItems.TAICHI_BAGUA_FISH_MAW)
                .add(RDCuisineItems.CANDIED_CHESTNUTS)
                .add(RDCuisineItems.LOTUS_FISH_RICE_BOWL)
                .add(RDCuisineItems.GREEN_FAIRY_MUSHROOM)
                .add(RDCuisineItems.THE_DREAM)
                .add(RDCuisineItems.LONGYIN_PEACH)
                .add(RDCuisineItems.MOLECULAR_EGG)
                .add(RDCuisineItems.THE_SOURCE_OF_LIFE)
                .add(RDCuisineItems.HEART_PORRIDGE_GRUEL)
                .build();
    }

    static void raw(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.RAW)
                .add(RDCuisineItems.FAILING_SAKURA_SNOW)
                .add(RDCuisineItems.VEGETABLE_SPECIAL)
                .add(RDCuisineItems.SASHIMI_PLATTER)
                .add(RDCuisineItems.DEW_BOILED_EGGS)
                .add(RDCuisineItems.EGGS_BENEDICT)
                .add(RDCuisineItems.NIGIRI_SUSHI)
                .add(RDCuisineItems.CRISP_CYCLONE)
                .add(RDCuisineItems.BEETLE_STEAMED_CAKE)
                .add(RDCuisineItems.CHEESE_EGG)
                .add(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP)
                .add(RDCuisineItems.FANTASY_IS_ALL_THE_RAGE)
                .add(RDCuisineItems.EEL_EGG_DONBURI)
                .add(RDCuisineItems.BAMBOO_TUBE_ROASTED_DRUNKEN_SHRIMP)
                .add(RDCuisineItems.THE_SOURCE_OF_LIFE)
                .build();
    }

    static void salty(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.SALTY)
                .add(RDCuisineItems.TONKOTSU_RAMEN)
                .add(RDCuisineItems.SECRET_DRIED_FISH)
                .add(RDCuisineItems.ROASTED_MUSHROOMS)
                .add(RDCuisineItems.ALL_MEAT_FEAST)
                .add(RDCuisineItems.PICKLED_CUCUMBERS)
                .add(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW)
                .add(RDCuisineItems.DEPRESSED_CHEESE_STICKS)
                .add(RDCuisineItems.GLOOMY_FRUIT_PIE)
                .add(RDCuisineItems.CHEESE_EGG)
                .add(RDCuisineItems.HELL_THRILL_WARNING)
                .add(RDCuisineItems.BISCAY_BISCUITS)
                .build();
    }

    static void sour(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.SOUR)
                .add(RDCuisineItems.GLOOMY_FRUIT_PIE)
                .add(RDCuisineItems.REFRESHING_PUDDING)
                .add(RDCuisineItems.BURNT_PUDDING)
                .build();
    }

    static void spicy(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.SPICY)
                .add(RDCuisineItems.STINKY_TOFU)
                .add(RDCuisineItems.MAPO_TOFU)
                .add(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW)
                .add(RDCuisineItems.SCREAMING_ODEN)
                .add(RDCuisineItems.HELL_THRILL_WARNING)
                .add(RDCuisineItems.BEEF_HOT_POT)
                .add(RDCuisineItems.HULA_SOUP)
                .build();
    }

    static void sweet(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.SWEET)
                .add(RDCuisineItems.UDUMBARA_CAKE)
                .add(RDCuisineItems.PEACH_BLOSSOM_SOUP)
                .add(RDCuisineItems.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD)
                .add(RDCuisineItems.POETRY_AND_GINKGO)
                .add(RDCuisineItems.HOT_WAFFLES)
                .add(RDCuisineItems.MOONLIGHT_DUMPLINGS)
                .add(RDCuisineItems.MOCHI)
                .add(RDCuisineItems.WHITE_PEACH_EIGHT_BRIDGE)
                .add(RDCuisineItems.MOON_LOVERS)
                .add(RDCuisineItems.MOON_CAKE)
                .add(RDCuisineItems.MAOYU_TRICOLOR_ICE_CREAM)
                .add(RDCuisineItems.SCARLET_DEVILS_CAKE)
                .add(RDCuisineItems.HONEY_BBQ_PORK)
                .add(RDCuisineItems.UNCONSCIOUS_MONSTER_MOUSSE)
                .add(RDCuisineItems.SEA_URCHIN_SHINGEN_PANCAKE)
                .add(RDCuisineItems.MILKY_MUSHROOM_SOUP)
                .add(RDCuisineItems.ORDINARY_SMALL_CAKE)
                .add(RDCuisineItems.SEVEN_COLORED_YOKAN)
                .add(RDCuisineItems.PUMPKIN_SHRIMP_CAKE)
                .add(RDCuisineItems.GIANT_TAMAGOYAKI)
                .add(RDCuisineItems.SAKURA_PUDDING)
                .add(RDCuisineItems.REFRESHING_PUDDING)
                .add(RDCuisineItems.BURNT_PUDDING)
                .add(RDCuisineItems.FISH_LEAPS_OVER_DRAGON_GATE)
                .add(RDCuisineItems.BAKED_SWEET_POTATOES)
                .add(RDCuisineItems.YUNSHAN_COTTON_CANDY)
                .add(RDCuisineItems.CANDIED_CHESTNUTS)
                .add(RDCuisineItems.CANDIED_SWEET_POTATO)
                .add(RDCuisineItems.RED_BEAN_DAIFUKU)
                .add(RDCuisineItems.DORAYAKI)
                .add(RDCuisineItems.THE_DREAM)
                .add(RDCuisineItems.A_LITTLE_SWEET_POISON)
                .add(RDCuisineItems.CAT_KULULI)
                .add(RDCuisineItems.CATS_PLAYING_IN_WATER)
                .add(RDCuisineItems.MAD_HATTER_TEA_PARTY)
                .add(RDCuisineItems.PEACH_BLOSSOM_GLAZE_ROLL)
                .add(RDCuisineItems.MOONLIGHT_OVER_LOTUS_POND)
                .add(RDCuisineItems.LONGYIN_PEACH)
                .add(RDCuisineItems.MOLECULAR_EGG)
                .add(RDCuisineItems.HEART_PORRIDGE_GRUEL)
                .build();
    }


    static void fiery(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.FIERY)
                .add(RDCuisineItems.STRENGTH_SOUP)
                .add(RDCuisineItems.WARM_RICE_BALL)
                .add(RDCuisineItems.GAME_SOUP)
                .add(RDCuisineItems.TOFU_POT)
                .add(RDCuisineItems.ZHAJI)
                .add(RDCuisineItems.MAGMA)
                .add(RDCuisineItems.ROASTED_MUSHROOMS)
                .add(RDCuisineItems.GINKGO_AND_RADISH_PORK_RIB_SOUP)
                .add(RDCuisineItems.MAPO_TOFU)
                .add(RDCuisineItems.BOILED_FISH)
                .add(RDCuisineItems.ALL_MEAT_FEAST)
                .add(RDCuisineItems.PSEUDO_JIRITAMA)
                .add(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW)
                .add(RDCuisineItems.SCREAMING_ODEN)
                .add(RDCuisineItems.HELL_THRILL_WARNING)
                .add(RDCuisineItems.BISCAY_BISCUITS)
                .add(RDCuisineItems.PAN_FRIED_MUSHROOM_MEAT_ROLL)
                .add(RDCuisineItems.BEEF_HOT_POT)
                .add(RDCuisineItems.HULA_SOUP)
                .build();
    }

    static void fruity(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.FRUITY)
                .add(RDCuisineItems.PEACH_BLOSSOM_SOUP)
                .add(RDCuisineItems.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD)
                .add(RDCuisineItems.WHITE_PEACH_EIGHT_BRIDGE)
                .add(RDCuisineItems.MILKY_MUSHROOM_SOUP)
                .add(RDCuisineItems.ORDINARY_SMALL_CAKE)
                .add(RDCuisineItems.SEVEN_COLORED_YOKAN)
                .add(RDCuisineItems.GLOOMY_FRUIT_PIE)
                .add(RDCuisineItems.SAKURA_PUDDING)
                .add(RDCuisineItems.REFRESHING_PUDDING)
                .add(RDCuisineItems.BURNT_PUDDING)
                .add(RDCuisineItems.YUNSHAN_COTTON_CANDY)
                .add(RDCuisineItems.BRAISED_PORK_WITH_PEACH)
                .add(RDCuisineItems.LONGYIN_PEACH)
                .add(RDCuisineItems.THE_MARS)
                .build();
    }

    static void umami(Function<FoodProperty, Factory> factory) {
        factory.apply(FoodProperties.UMAMI)
                .add(RDCuisineItems.BRAISED_EEL)
                .add(RDCuisineItems.ZHAJI)
                .add(RDCuisineItems.BEAR_PAW)
                .add(RDCuisineItems.SECRET_DRIED_FISH)
                .add(RDCuisineItems.RISOTTO)
                .add(RDCuisineItems.PAN_FRIED_SALMON)
                .add(RDCuisineItems.MAOYU_LAVA_TOFU)
                .add(RDCuisineItems.BAKED_CRAB_WITH_CREAM)
                .add(RDCuisineItems.SECRET_MUSHROOM_CASSEROLE)
                .add(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW)
                .add(RDCuisineItems.NIGIRI_SUSHI)
                .add(RDCuisineItems.PUMPKIN_SHRIMP_CAKE)
                .add(RDCuisineItems.DEPRESSED_CHEESE_STICKS)
                .add(RDCuisineItems.GLOOMY_FRUIT_PIE)
                .add(RDCuisineItems.SCREAMING_ODEN)
                .add(RDCuisineItems.BEETLE_STEAMED_CAKE)
                .add(RDCuisineItems.LION_HEAD)
                .add(RDCuisineItems.OEDO_BOAT_FESTIVAL)
                .add(RDCuisineItems.CAT_FOOD)
                .add(RDCuisineItems.SALMON_TEMPURA)
                .add(RDCuisineItems.FISH_LEAPS_OVER_DRAGON_GATE)
                .add(RDCuisineItems.CHEESE_EGG)
                .add(RDCuisineItems.LUOHAN_VEGETARIAN)
                .add(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP)
                .add(RDCuisineItems.TAICHI_BAGUA_FISH_MAW)
                .add(RDCuisineItems.STEAMED_EGG_WITH_SEA_URCHIN)
                .add(RDCuisineItems.BAMBOO_TUBE_ROASTED_DRUNKEN_SHRIMP)
                .add(RDCuisineItems.SUPERME_SEAFOOD_NOODLES)
                .build();
    }
}
