package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.*;

final class IngredientItemTags {
    static void generate(java.util.function.Function<TagKey<Item>, TagAppender<Item, Item>> tags) {
        TagAppender<Item, Item> dlc0 = tags.apply(RDItemTags.DLC0);
        TagAppender<Item, Item> dlc1 = tags.apply(RDItemTags.DLC1);
        TagAppender<Item, Item> dlc2 = tags.apply(RDItemTags.DLC2);
        TagAppender<Item, Item> dlc3 = tags.apply(RDItemTags.DLC3);
        TagAppender<Item, Item> dlc4 = tags.apply(RDItemTags.DLC4);
        TagAppender<Item, Item> dlc5 = tags.apply(RDItemTags.DLC5);
        TagAppender<Item, Item> dlc6 = tags.apply(RDItemTags.DLC6);

        // DLC0
        dlc0.add(RDIngredientItems.EGG.asItem());
        dlc0.add(RDIngredientItems.BLUE_EGG.asItem());
        dlc0.add(RDIngredientItems.BROWN_EGG.asItem());
        dlc0.add(RDIngredientItems.PORKCHOP.asItem());
        dlc0.add(RDIngredientItems.BEEF.asItem());
        dlc0.add(RDIngredientItems.VENISON.asItem());
        dlc0.add(RDIngredientItems.WILD_BOAR_MEAT.asItem());
        dlc0.add(RDIngredientItems.TOFU.asItem());
        dlc0.add(RDIngredientItems.POTATO.asItem());
        dlc0.add(RDIngredientItems.ONION.asItem());
        dlc0.add(RDIngredientItems.PUMPKIN.asItem());
        dlc0.add(RDIngredientItems.WHITE_RADISH.asItem());
        dlc0.add(RDIngredientItems.KELP.asItem());
        dlc0.add(RDIngredientItems.TROUT.asItem());
        dlc0.add(RDIngredientItems.HAGFISH.asItem());
        dlc0.add(RDIngredientItems.SALMON.asItem());
        dlc0.add(RDIngredientItems.TUNA.asItem());
        dlc0.add(RDIngredientItems.BLACK_PORK.asItem());
        dlc0.add(RDIngredientItems.WAGYU_BEEF.asItem());
        dlc0.add(RDIngredientItems.BROWN_MUSHROOM.asItem());
        dlc0.add(RDIngredientItems.RED_MUSHROOM.asItem());
        dlc0.add(RDIngredientItems.TRUFFLE.asItem());
        dlc0.add(RDIngredientItems.SUPREME_TUNA.asItem());
        dlc0.add(RDIngredientItems.PUFFERFISH.asItem());
        dlc0.add(RDIngredientItems.PEACH.asItem());
        dlc0.add(RDIngredientItems.GINKGO.asItem());
        dlc0.add(RDIngredientItems.SHRIMP.asItem());
        dlc0.add(RDIngredientItems.HONEY_BOTTLE.asItem());
        dlc0.add(RDIngredientItems.CICADA_SHELL.asItem());
        dlc0.add(RDIngredientItems.UDUMBARA.asItem());
        dlc0.add(RDIngredientItems.DEW.asItem());
        dlc0.add(RDIngredientItems.BAMBOO_SHOOTS.asItem());
        dlc0.add(RDIngredientItems.BUTTER.asItem());
        dlc0.add(RDIngredientItems.FLOUR.asItem());
        dlc0.add(RDIngredientItems.BAMBOO.asItem());
        dlc0.add(RDIngredientItems.STICKY_RICE.asItem());
        dlc0.add(RDIngredientItems.MOONFLOWER.asItem());
        dlc0.add(RDIngredientItems.MAGIC_ICE_BLOCK.asItem());
        dlc0.add(RDIngredientItems.CHILI.asItem());
        dlc0.add(RDIngredientItems.GRAPE.asItem());

        // DLC1
        dlc1.add(RDIngredientItems.CUCUMBER.asItem());
        dlc1.add(RDIngredientItems.OCTOPUS.asItem());
        dlc1.add(RDIngredientItems.SEA_URCHIN.asItem());
        dlc1.add(RDIngredientItems.BLACK_SALT.asItem());
        dlc1.add(RDIngredientItems.CREAM.asItem());
        dlc1.add(RDIngredientItems.CRAB.asItem());

        // DLC2
        dlc2.add(RDIngredientItems.TWIN_LOTUS.asItem());
        dlc2.add(RDIngredientItems.LEMON.asItem());
        dlc2.add(RDIngredientItems.CHEESE.asItem());

        // DLC3
        dlc3.add(RDIngredientItems.LOTUS_NUTS.asItem());
        dlc3.add(RDIngredientItems.SWEET_POTATO.asItem());
        dlc3.add(RDIngredientItems.PINE_NUT.asItem());
        dlc3.add(RDIngredientItems.CHESTNUT.asItem());

        // DLC4
        dlc4.add(RDIngredientItems.PLUM.asItem());
        dlc4.add(RDIngredientItems.RED_BEANS.asItem());
        dlc4.add(RDIngredientItems.FLOWERS.asItem());
        dlc4.add(RDIngredientItems.TOON.asItem());
        dlc4.add(RDIngredientItems.TOMATO.asItem());

        // DLC5
        dlc5.add(RDIngredientItems.COCOA_BEANS.asItem());
        dlc5.add(RDIngredientItems.BROCCOLI.asItem());
        dlc5.add(RDIngredientItems.PUFF_YO_FRUIT.asItem());
        dlc5.add(RDIngredientItems.FICUS_MICROCARPA.asItem());
        dlc5.add(RDIngredientItems.TREMELLA.asItem());
        dlc5.add(RDIngredientItems.CAPSAICIN.asItem());

        // DLC6
        }
    private IngredientItemTags() {}
}
