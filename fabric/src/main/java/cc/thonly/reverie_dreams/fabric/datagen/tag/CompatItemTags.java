package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.tag.FarmersDelightCommonItemTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.*;

final class CompatItemTags {
    static void generate(java.util.function.Function<TagKey<Item>, TagAppender<Item, Item>> tags) {
        TagAppender<Item, Item> onion = valueLookupCommon(tags, "crops/onion");
        TagAppender<Item, Item> tomatoCrop = valueLookupCommon(tags, "crops/tomato");
        TagAppender<Item, Item> cabbage = valueLookupCommon(tags, "crops/cabbage");
        TagAppender<Item, Item> chillPepper = valueLookupCommon(tags, "crops/chillpepper");
        TagAppender<Item, Item> rawSalmon = valueLookupCommon(tags, "foods/raw_salmon");
        TagAppender<Item, Item> rawFish = valueLookupCommon(tags, "foods/raw_fish");
        TagAppender<Item, Item> rawBeef = valueLookupCommon(tags, "foods/raw_beef");
        TagAppender<Item, Item> rawPork = valueLookupCommon(tags, "foods/raw_pork");
        TagAppender<Item, Item> tomatoFood = valueLookupCommon(tags, "foods/tomato");
        TagAppender<Item, Item> vegetable = valueLookupCommon(tags, "foods/vegetable");
        TagAppender<Item, Item> soup = valueLookupCommon(tags, "foods/soup");
        TagAppender<Item, Item> fruit = valueLookupCommon(tags, "foods/fruit");
        TagAppender<Item, Item> tofu = valueLookupCommon(tags, "foods/tofu");
        TagAppender<Item, Item> chiliPepperSeed = valueLookupCommon(tags, "seeds/chilipepper");
        TagAppender<Item, Item> tomatoSeed = valueLookupCommon(tags, "seeds/tomato");

        onion.add(RDIngredientItems.ONION.asItem());
        tomatoCrop.add(RDIngredientItems.TOMATO.asItem());
        chillPepper.add(RDIngredientItems.CHILI.asItem());
        rawSalmon.add(RDIngredientItems.SALMON.asItem());
        rawBeef.add(RDIngredientItems.WAGYU_BEEF.asItem());
        rawFish.add(RDIngredientItems.SALMON.asItem(), RDIngredientItems.HAGFISH.asItem(), RDIngredientItems.TUNA.asItem(), RDIngredientItems.SUPREME_TUNA.asItem());
        tomatoFood.add(RDIngredientItems.TOMATO.asItem());
        rawPork.add(RDIngredientItems.BLACK_PORK.asItem())
               .add(RDIngredientItems.WILD_BOAR_MEAT.asItem());

        soup.add(RDCuisineItems.GAME_SOUP.asItem())
            .add(RDCuisineItems.HULA_SOUP.asItem())
            .add(RDCuisineItems.MILKY_MUSHROOM_SOUP.asItem())
            .add(RDCuisineItems.PEACH_BLOSSOM_SOUP.asItem())
            .add(RDCuisineItems.REAL_SEAFOOD_MISO_SOUP.asItem())
            .add(RDCuisineItems.SEAFOOD_MISO_SOUP.asItem())
            .add(RDCuisineItems.STRENGTH_SOUP.asItem())
            .add(RDCuisineItems.GINKGO_AND_RADISH_PORK_RIB_SOUP.asItem());
        fruit.add(RDIngredientItems.FICUS_MICROCARPA.asItem())
             .add(RDIngredientItems.GRAPE.asItem())
             .add(RDIngredientItems.PLUM.asItem())
             .add(RDIngredientItems.PUFF_YO_FRUIT.asItem())
             .add(RDIngredientItems.PEACH.asItem())
             .add(RDIngredientItems.LEMON.asItem());
        tofu.add(RDIngredientItems.TOFU.asItem());
        chiliPepperSeed.add(RDCropBlocks.CHILL.getSeed().asItem());
        tomatoSeed.add(RDCropBlocks.TOMATO.getSeed().asItem());
        FoodProperties.PROPERTY_CACHE.forEach((property, items) -> {
            if (property.is(FoodProperties.VEGETARIAN)) {
                for (Item item : items) {
                    vegetable.addOptional(item);
                }
            }
        });

        TagAppender<Item, Item> meals = valueLookupFarmerDelight(tags, "meals");
        meals.add(
                RDIngredientItems.BLACK_PORK.asItem(),
                RDIngredientItems.VENISON.asItem(),
                RDIngredientItems.WAGYU_BEEF.asItem(),
                RDIngredientItems.WILD_BOAR_MEAT.asItem()
        );

        tags.apply(FarmersDelightCommonItemTags.FOODS_TOMATO).add(RDIngredientItems.TOMATO.asItem());
        tags.apply(FarmersDelightCommonItemTags.FOODS_ONION).add(RDIngredientItems.ONION.asItem());
        }

    private static TagAppender<Item, Item> valueLookupFarmerDelight(java.util.function.Function<TagKey<Item>, TagAppender<Item, Item>> tags, String name) {
        return tags.apply(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("farmersdelight", name)));
    }

    private static TagAppender<Item, Item> valueLookupCommon(java.util.function.Function<TagKey<Item>, TagAppender<Item, Item>> tags, String name) {
        return tags.apply(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", name)));
    }
    private CompatItemTags() {}
}
