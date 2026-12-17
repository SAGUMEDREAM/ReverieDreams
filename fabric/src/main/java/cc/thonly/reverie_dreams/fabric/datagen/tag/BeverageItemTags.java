package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.*;

final class BeverageItemTags {
    static void generate(java.util.function.Function<TagKey<Item>, TagAppender<Item, Item>> tags) {
        TagAppender<Item, Item> dlc0 = tags.apply(RDItemTags.DLC0);
        TagAppender<Item, Item> dlc1 = tags.apply(RDItemTags.DLC1);
        TagAppender<Item, Item> dlc2 = tags.apply(RDItemTags.DLC2);
        TagAppender<Item, Item> dlc3 = tags.apply(RDItemTags.DLC3);
        TagAppender<Item, Item> dlc4 = tags.apply(RDItemTags.DLC4);
        TagAppender<Item, Item> dlc5 = tags.apply(RDItemTags.DLC5);
        TagAppender<Item, Item> dlc6 = tags.apply(RDItemTags.DLC6);

        // DLC0
        dlc0.add(RDBeverageItems.GREEN_TEA.asItem());
        dlc0.add(RDBeverageItems.FRUITY_HIGH_BALL.asItem());
        dlc0.add(RDBeverageItems.FRUITY_SOUR.asItem());
        dlc0.add(RDBeverageItems.QI.asItem());
        dlc0.add(RDBeverageItems.BEER.asItem());
        dlc0.add(RDBeverageItems.SUN_MOON_STAR.asItem());
        dlc0.add(RDBeverageItems.PLUM_WINE.asItem());
        dlc0.add(RDBeverageItems.TENGU_DANCE.asItem());
        dlc0.add(RDBeverageItems.SCARLET_DEVIL.asItem());
        dlc0.add(RDBeverageItems.GODS_WHEAT.asItem());
        dlc0.add(RDBeverageItems.OTTER_FESTIVAL.asItem());
        dlc0.add(RDBeverageItems.DAWN.asItem());
        dlc0.add(RDBeverageItems.SPARROW_SAKE.asItem());
        dlc0.add(RDBeverageItems.SCARLET_DEVIL_MANSION_BLACK_TEA.asItem());
        dlc0.add(RDBeverageItems.AFFGADO.asItem());
        dlc0.add(RDBeverageItems.RED_MIST.asItem());
        dlc0.add(RDBeverageItems.NEGRONI.asItem());
        dlc0.add(RDBeverageItems.GODFATHER.asItem());
        dlc0.add(RDBeverageItems.BLESSING_WIND.asItem());
        dlc0.add(RDBeverageItems.WINTER_BREW.asItem());
        dlc0.add(RDBeverageItems.FOURTEENTH_NIGHT.asItem());
        dlc0.add(RDBeverageItems.FIRE_RAT_FUR.asItem());
        dlc0.add(RDBeverageItems.GYOKURO_TEA.asItem());
        dlc0.add(RDBeverageItems.MOON_ROCKET.asItem());
        dlc0.add(RDBeverageItems.MILK.asItem());
        dlc0.add(RDBeverageItems.RED_GRAPEFRUIT_JUICE.asItem());
        dlc0.add(RDBeverageItems.SODA.asItem());
        dlc0.add(RDBeverageItems.ICEBERG_MAPLE_FROZEN_LEMON.asItem());
        dlc0.add(RDBeverageItems.BIG_POPSICLE.asItem());

        // DLC1
        dlc1.add(RDBeverageItems.DAIGINJO.asItem());
        dlc1.add(RDBeverageItems.COFFEE.asItem());
        dlc1.add(RDBeverageItems.FAIRY_RAIN.asItem());
        dlc1.add(RDBeverageItems.PALEO_CREAMY_SMOOTHIE.asItem());
        dlc1.add(RDBeverageItems.ORDINARY_FITNESS_TEA.asItem());

        // DLC2
        dlc2.add(RDBeverageItems.DEMON_SLAYER.asItem());
        dlc2.add(RDBeverageItems.QI_HEALTH.asItem());
        dlc2.add(RDBeverageItems.KOMEIJI_ICE_CREAM.asItem());

        // DLC3
        dlc3.add(RDBeverageItems.MANGO_POMELO_SAGO.asItem());
        dlc3.add(RDBeverageItems.QILIN.asItem());

        // DLC4
        dlc4.add(RDBeverageItems.HEAVEN_AND_EARTH_ARE_USELESS.asItem());
        dlc4.add(RDBeverageItems.DRUNK_ACTOR.asItem());

        // DLC5
        dlc5.add(RDBeverageItems.DAUGHTER_OF_THE_SEA.asItem());
        dlc5.add(RDBeverageItems.DEMONIC_COFFEE.asItem());
        dlc5.add(RDBeverageItems.MOJITO_BURST_BALL.asItem());
        dlc5.add(RDBeverageItems.SPACE_BEER.asItem());
        dlc5.add(RDBeverageItems.SATELLITE_ICED_COFFEE.asItem());

        // DLC6
        }
    private BeverageItemTags() {}
}
