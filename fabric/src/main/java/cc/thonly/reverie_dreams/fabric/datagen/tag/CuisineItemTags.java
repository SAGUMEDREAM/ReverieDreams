package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.*;

final class CuisineItemTags {
    static void generate(java.util.function.Function<TagKey<Item>, TagAppender<Item, Item>> tags) {
        TagAppender<Item, Item> dlc0 = tags.apply(RDItemTags.DLC0);
        TagAppender<Item, Item> dlc1 = tags.apply(RDItemTags.DLC1);
        TagAppender<Item, Item> dlc2 = tags.apply(RDItemTags.DLC2);
        TagAppender<Item, Item> dlc3 = tags.apply(RDItemTags.DLC3);
        TagAppender<Item, Item> dlc4 = tags.apply(RDItemTags.DLC4);
        TagAppender<Item, Item> dlc5 = tags.apply(RDItemTags.DLC5);
        TagAppender<Item, Item> dlc6 = tags.apply(RDItemTags.DLC6);

        // DLC0
        dlc0.add(RDCuisineItems.SEAFOOD_MISO_SOUP.asItem());
        dlc0.add(RDCuisineItems.TOFU_MISO.asItem());
        dlc0.add(RDCuisineItems.STRENGTH_SOUP.asItem());
        dlc0.add(RDCuisineItems.PORK_AND_TROUT_SMOKED.asItem());
        dlc0.add(RDCuisineItems.GRILLED_HAGFISH.asItem());
        dlc0.add(RDCuisineItems.ENERGY_STRING.asItem());
        dlc0.add(RDCuisineItems.TWO_HEAVENS_ONE_STYLE.asItem());
        dlc0.add(RDCuisineItems.RICE_BALL.asItem());
        dlc0.add(RDCuisineItems.GRILLED_PORK_RICE_BALLS.asItem());
        dlc0.add(RDCuisineItems.WARM_RICE_BALL.asItem());
        dlc0.add(RDCuisineItems.FAILING_SAKURA_SNOW.asItem());
        dlc0.add(RDCuisineItems.FRIED_PORK_SHREDS.asItem());
        dlc0.add(RDCuisineItems.COLD_TOFU.asItem());
        dlc0.add(RDCuisineItems.BRAISED_EEL.asItem());
        dlc0.add(RDCuisineItems.POTATO_CROQUETTES.asItem());
        dlc0.add(RDCuisineItems.GAME_SOUP.asItem());
        dlc0.add(RDCuisineItems.PORK_RICE.asItem());
        dlc0.add(RDCuisineItems.BEEF_RICE.asItem());
        dlc0.add(RDCuisineItems.FRIED_HAGFISH.asItem());
        dlc0.add(RDCuisineItems.VEGETABLE_SPECIAL.asItem());
        dlc0.add(RDCuisineItems.SNOW_WHITE.asItem());
        dlc0.add(RDCuisineItems.TOFU_POT.asItem());
        dlc0.add(RDCuisineItems.ZHAJI.asItem());
        dlc0.add(RDCuisineItems.SASHIMI_PLATTER.asItem());
        dlc0.add(RDCuisineItems.GRAND_BANQUET.asItem());
        dlc0.add(RDCuisineItems.TONKOTSU_RAMEN.asItem());
        dlc0.add(RDCuisineItems.MAGMA.asItem());
        dlc0.add(RDCuisineItems.DEEP_FRIED_CICADA_SHELLS.asItem());
        dlc0.add(RDCuisineItems.DEW_BOILED_EGGS.asItem());
        dlc0.add(RDCuisineItems.UDUMBARA_CAKE.asItem());
        dlc0.add(RDCuisineItems.BEAR_PAW.asItem());
        dlc0.add(RDCuisineItems.SECRET_DRIED_FISH.asItem());
        dlc0.add(RDCuisineItems.COLD_DISH_CARVING.asItem());
        dlc0.add(RDCuisineItems.PEACH_BLOSSOM_SOUP.asItem());
        dlc0.add(RDCuisineItems.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD.asItem());
        dlc0.add(RDCuisineItems.FRIED_TOFU.asItem());
        dlc0.add(RDCuisineItems.POETRY_AND_GINKGO.asItem());
        dlc0.add(RDCuisineItems.REAL_SEAFOOD_MISO_SOUP.asItem());
        dlc0.add(RDCuisineItems.ROASTED_MUSHROOMS.asItem());
        dlc0.add(RDCuisineItems.COOKING_TOFU.asItem());
        dlc0.add(RDCuisineItems.FRIED_PORK_CUTLET.asItem());
        dlc0.add(RDCuisineItems.BUTTER_STEAK.asItem());
        dlc0.add(RDCuisineItems.RISOTTO.asItem());
        dlc0.add(RDCuisineItems.BEEF_WELLINGTON.asItem());
        dlc0.add(RDCuisineItems.EGGS_BENEDICT.asItem());
        dlc0.add(RDCuisineItems.HOT_WAFFLES.asItem());
        dlc0.add(RDCuisineItems.SCONES.asItem());
        dlc0.add(RDCuisineItems.PAN_FRIED_SALMON.asItem());
        dlc0.add(RDCuisineItems.CREAM_STEW.asItem());
        dlc0.add(RDCuisineItems.HONEY_BBQ_PORK.asItem());
        dlc0.add(RDCuisineItems.GINKGO_AND_RADISH_PORK_RIB_SOUP.asItem());
        dlc0.add(RDCuisineItems.TAKETORIHIME.asItem());
        dlc0.add(RDCuisineItems.PHOENIX.asItem());
        dlc0.add(RDCuisineItems.MOONLIGHT_DUMPLINGS.asItem());
        dlc0.add(RDCuisineItems.MOCHI.asItem());
        dlc0.add(RDCuisineItems.WHITE_PEACH_EIGHT_BRIDGE.asItem());
        dlc0.add(RDCuisineItems.MOON_LOVERS.asItem());
        dlc0.add(RDCuisineItems.PIG_DEER_BUTTERFLY.asItem());
        dlc0.add(RDCuisineItems.FLOWING_WATER_NOODLES.asItem());
        dlc0.add(RDCuisineItems.BAMBOO_SHOOTS_FRIED_MEAT.asItem());
        dlc0.add(RDCuisineItems.BAMBOO_STEAMED_EGG.asItem());
        dlc0.add(RDCuisineItems.HORAI_DAMA_NO_EDA.asItem());
        dlc0.add(RDCuisineItems.STINKY_TOFU.asItem());
        dlc0.add(RDCuisineItems.COLORFUL_JADE_FRIED_BUNS.asItem());
        dlc0.add(RDCuisineItems.MAPO_TOFU.asItem());
        dlc0.add(RDCuisineItems.BOILED_FISH.asItem());
        dlc0.add(RDCuisineItems.MOON_CAKE.asItem());
        dlc0.add(RDCuisineItems.MAOYU_TRICOLOR_ICE_CREAM.asItem());
        dlc0.add(RDCuisineItems.MAOYU_LAVA_TOFU.asItem());
        dlc0.add(RDCuisineItems.SCARLET_DEVILS_CAKE.asItem());
        dlc0.add(RDCuisineItems.UNCONSCIOUS_MONSTER_MOUSSE.asItem());
        dlc0.add(RDCuisineItems.DUMPLING.asItem());
        dlc0.add(RDCuisineItems.GLUTINOUS_RICE_BALLS.asItem());

        // DLC1
        dlc1.add(RDCuisineItems.FRIED_SHRIMP_TEMPURA.asItem());
        dlc1.add(RDCuisineItems.GOLDEN_CRISPY_FISH_CAKE.asItem());
        dlc1.add(RDCuisineItems.ALL_MEAT_FEAST.asItem());
        dlc1.add(RDCuisineItems.PICKLED_CUCUMBERS.asItem());
        dlc1.add(RDCuisineItems.BAKED_CRAB_WITH_CREAM.asItem());
        dlc1.add(RDCuisineItems.PSEUDO_JIRITAMA.asItem());
        dlc1.add(RDCuisineItems.OKONOMIYAKI.asItem());
        dlc1.add(RDCuisineItems.TAKOYAKI.asItem());
        dlc1.add(RDCuisineItems.SEA_URCHIN_SASHIMI.asItem());
        dlc1.add(RDCuisineItems.MUSHROOM_MEAT_SLICES.asItem());
        dlc1.add(RDCuisineItems.SECRET_MUSHROOM_CASSEROLE.asItem());
        dlc1.add(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW.asItem());
        dlc1.add(RDCuisineItems.MILKY_MUSHROOM_SOUP.asItem());
        dlc1.add(RDCuisineItems.ORDINARY_SMALL_CAKE.asItem());
        dlc1.add(RDCuisineItems.SEVEN_COLORED_YOKAN.asItem());
        dlc1.add(RDCuisineItems.NIGIRI_SUSHI.asItem());
        dlc1.add(RDCuisineItems.PUMPKIN_SHRIMP_CAKE.asItem());
        dlc1.add(RDCuisineItems.GENSOKYO_BUDDHA_JUMPS_OVER_THE_WALL.asItem());

        // DLC2
        dlc2.add(RDCuisineItems.DEPRESSED_CHEESE_STICKS.asItem());
        dlc2.add(RDCuisineItems.GLOOMY_FRUIT_PIE.asItem());
        dlc2.add(RDCuisineItems.SCREAMING_ODEN.asItem());
        dlc2.add(RDCuisineItems.CRISP_CYCLONE.asItem());
        dlc2.add(RDCuisineItems.LOOKING_UP_AT_THE_CEILING_FRUIT_PIE.asItem());
        dlc2.add(RDCuisineItems.BEETLE_STEAMED_CAKE.asItem());
        dlc2.add(RDCuisineItems.LION_HEAD.asItem());
        dlc2.add(RDCuisineItems.GIANT_TAMAGOYAKI.asItem());
        dlc2.add(RDCuisineItems.OEDO_BOAT_FESTIVAL.asItem());
        dlc2.add(RDCuisineItems.SAKURA_PUDDING.asItem());
        dlc2.add(RDCuisineItems.REFRESHING_PUDDING.asItem());
        dlc2.add(RDCuisineItems.BURNT_PUDDING.asItem());
        dlc2.add(RDCuisineItems.CAT_FOOD.asItem());
        dlc2.add(RDCuisineItems.SALMON_TEMPURA.asItem());
        dlc2.add(RDCuisineItems.FISH_LEAPS_OVER_DRAGON_GATE.asItem());
        dlc2.add(RDCuisineItems.CHEESE_EGG.asItem());
        dlc2.add(RDCuisineItems.ONE_HIT_KILL.asItem());
        dlc2.add(RDCuisineItems.HELL_THRILL_WARNING.asItem());

        // DLC3
        dlc3.add(RDCuisineItems.BAKED_SWEET_POTATOES.asItem());
        dlc3.add(RDCuisineItems.SKINNY_HORSE_DUMPLING.asItem());
        dlc3.add(RDCuisineItems.FRIGHT_ADVENTURE.asItem());
        dlc3.add(RDCuisineItems.BISCAY_BISCUITS.asItem());
        dlc3.add(RDCuisineItems.PIRATE_BACON.asItem());
        dlc3.add(RDCuisineItems.LUOHAN_VEGETARIAN.asItem());
        dlc3.add(RDCuisineItems.YUNSHAN_COTTON_CANDY.asItem());
        dlc3.add(RDCuisineItems.HOLY_WHITE_LOTUS_SEED_CAKE.asItem());
        dlc3.add(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP.asItem());
        dlc3.add(RDCuisineItems.PINE_NUT_CAKE.asItem());
        dlc3.add(RDCuisineItems.SHIRAGA_SADAMATSU.asItem());
        dlc3.add(RDCuisineItems.TAICHI_BAGUA_FISH_MAW.asItem());
        dlc3.add(RDCuisineItems.CANDIED_CHESTNUTS.asItem());
        dlc3.add(RDCuisineItems.TIANSHI_BRAISED_CHESTNUT_MUSHROOMS.asItem());
        dlc3.add(RDCuisineItems.LOTUS_FISH_RICE_BOWL.asItem());
        dlc3.add(RDCuisineItems.CANDIED_SWEET_POTATO.asItem());
        dlc3.add(RDCuisineItems.PAN_FRIED_MUSHROOM_MEAT_ROLL.asItem());
        dlc3.add(RDCuisineItems.ASSORTED_TEMPURA.asItem());

        // DLC4
        dlc4.add(RDCuisineItems.FRIED_TOMATO_STRIPS.asItem());
        dlc4.add(RDCuisineItems.BRAISED_PORK_WITH_PEACH.asItem());
        dlc4.add(RDCuisineItems.REVERSING_THE_WORLD.asItem());
        dlc4.add(RDCuisineItems.RED_BEAN_DAIFUKU.asItem());
        dlc4.add(RDCuisineItems.DORAYAKI.asItem());
        dlc4.add(RDCuisineItems.THE_BEAUTY_OF_HAN_PALACE.asItem());
        dlc4.add(RDCuisineItems.BAMBOO_SHOOTS_STEWED_IN_STONE_POT.asItem());
        dlc4.add(RDCuisineItems.BAMBOO_TUBE_STEAMED_PORK.asItem());
        dlc4.add(RDCuisineItems.GREEN_BAMBOO_WELCOMES_SPRING.asItem());
        dlc4.add(RDCuisineItems.PLUM_TEA_RICE.asItem());
        dlc4.add(RDCuisineItems.STEAMED_EGG_WITH_SEA_URCHIN.asItem());
        dlc4.add(RDCuisineItems.FANTASY_IS_ALL_THE_RAGE.asItem());
        dlc4.add(RDCuisineItems.GREEN_FAIRY_MUSHROOM.asItem());
        dlc4.add(RDCuisineItems.FLOWERS_BIRDS_WIND_AND_MOON.asItem());
        dlc4.add(RDCuisineItems.THE_DREAM.asItem());
        dlc4.add(RDCuisineItems.TOON_PANCAKES.asItem());
        dlc4.add(RDCuisineItems.POISONOUS_GARDEN.asItem());
        dlc4.add(RDCuisineItems.A_LITTLE_SWEET_POISON.asItem());

        // DLC5
        dlc5.add(RDCuisineItems.EEL_EGG_DONBURI.asItem());
        dlc5.add(RDCuisineItems.BAMBOO_TUBE_ROASTED_DRUNKEN_SHRIMP.asItem());
        dlc5.add(RDCuisineItems.BEEF_HOT_POT.asItem());
        dlc5.add(RDCuisineItems.CAT_KULULI.asItem());
        dlc5.add(RDCuisineItems.CAT_PIZZA.asItem());
        dlc5.add(RDCuisineItems.CATS_PLAYING_IN_WATER.asItem());
        dlc5.add(RDCuisineItems.RAPUNZEL.asItem());
        dlc5.add(RDCuisineItems.SEA_URCHIN_SHINGEN_PANCAKE.asItem());
        dlc5.add(RDCuisineItems.MAD_HATTER_TEA_PARTY.asItem());
        dlc5.add(RDCuisineItems.PEACH_BLOSSOM_GLAZE_ROLL.asItem());
        dlc5.add(RDCuisineItems.MOONLIGHT_OVER_LOTUS_POND.asItem());
        dlc5.add(RDCuisineItems.LONGYIN_PEACH.asItem());
        dlc5.add(RDCuisineItems.MOLECULAR_EGG.asItem());
        dlc5.add(RDCuisineItems.THE_SOURCE_OF_LIFE.asItem());
        dlc5.add(RDCuisineItems.THE_MARS.asItem());
        dlc5.add(RDCuisineItems.HEART_PORRIDGE_GRUEL.asItem());
        dlc5.add(RDCuisineItems.HULA_SOUP.asItem());
        dlc5.add(RDCuisineItems.SUPERME_SEAFOOD_NOODLES.asItem());

        // DLC6
        }
    private CuisineItemTags() {}
}
