package cc.thonly.reverie_dreams.registry.content.recipe;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/** Published vanilla crafting recipe IDs for Japanese living and workshop content. */
public final class RDJapaneseRecipeKeys {
    public static final ResourceKey<Recipe<?>> SHRINE_BELL = key("shrine_bell");
    public static final ResourceKey<Recipe<?>> BELL_ROPE = key("bell_rope");
    public static final ResourceKey<Recipe<?>> WIND_CHIME = key("wind_chime");
    public static final ResourceKey<Recipe<?>> OSHIIRE = key("oshiire");
    public static final ResourceKey<Recipe<?>> TANSU = key("tansu");
    public static final ResourceKey<Recipe<?>> FUTON = key("futon");
    public static final ResourceKey<Recipe<?>> FOLDED_FUTON = key("folded_futon");
    public static final ResourceKey<Recipe<?>> IRORI = key("irori");
    public static final ResourceKey<Recipe<?>> JIZAIKAGI = key("jizaikagi");
    public static final ResourceKey<Recipe<?>> TIMBER_WHITE_WALL = key("timber_white_wall");
    public static final ResourceKey<Recipe<?>> TIMBER_WHITE_WALL_HORIZONTAL = key("timber_white_wall_horizontal");
    public static final ResourceKey<Recipe<?>> TIMBER_WHITE_WALL_CROSS = key("timber_white_wall_cross");
    public static final ResourceKey<Recipe<?>> TIMBER_WHITE_WALL_HORIZONTAL_FROM_TIMBER_WHITE_WALL = key("timber_white_wall_horizontal_from_timber_white_wall");
    public static final ResourceKey<Recipe<?>> TIMBER_WHITE_WALL_CROSS_FROM_TIMBER_WHITE_WALL_HORIZONTAL = key("timber_white_wall_cross_from_timber_white_wall_horizontal");
    public static final ResourceKey<Recipe<?>> TIMBER_WHITE_WALL_FROM_TIMBER_WHITE_WALL_CROSS = key("timber_white_wall_from_timber_white_wall_cross");
    public static final ResourceKey<Recipe<?>> EMA_RACK = key("ema_rack");
    public static final ResourceKey<Recipe<?>> OFUDA_RACK = key("ofuda_rack");
    public static final ResourceKey<Recipe<?>> OMAMORI_CABINET = key("omamori_cabinet");
    public static final ResourceKey<Recipe<?>> KOMAINU_A = key("komainu_a");
    public static final ResourceKey<Recipe<?>> KOMAINU_UN = key("komainu_un");
    public static final ResourceKey<Recipe<?>> FUMIZUKUE = key("fumizukue");
    public static final ResourceKey<Recipe<?>> SUZURI = key("suzuri");
    public static final ResourceKey<Recipe<?>> SCROLL_RACK = key("scroll_rack");
    public static final ResourceKey<Recipe<?>> BOOK_STACK = key("book_stack");
    public static final ResourceKey<Recipe<?>> BOOK_BOX = key("book_box");
    public static final ResourceKey<Recipe<?>> MEDICINE_CABINET = key("medicine_cabinet");
    public static final ResourceKey<Recipe<?>> YAGEN = key("yagen");
    public static final ResourceKey<Recipe<?>> STONE_MILL = key("stone_mill");
    public static final ResourceKey<Recipe<?>> HERB_DRYING_TRAY = key("herb_drying_tray");
    public static final ResourceKey<Recipe<?>> MEDICINE_JAR_RACK = key("medicine_jar_rack");
    public static final ResourceKey<Recipe<?>> VERMILION_RAILING = key("vermilion_railing");
    public static final ResourceKey<Recipe<?>> TAIKO_BRIDGE_APPROACH = key("taiko_bridge_approach");
    public static final ResourceKey<Recipe<?>> TAIKO_BRIDGE_RISE = key("taiko_bridge_rise");
    public static final ResourceKey<Recipe<?>> TAIKO_BRIDGE_CROWN = key("taiko_bridge_crown");
    public static final ResourceKey<Recipe<?>> FLOWER_VASE = key("flower_vase");
    public static final ResourceKey<Recipe<?>> SAKURA_BYOBU = key("sakura_byobu");
    public static final ResourceKey<Recipe<?>> CONNECTED_COUNTER = key("connected_counter");
    public static final ResourceKey<Recipe<?>> MERCHANDISE_SHELF = key("merchandise_shelf");
    public static final ResourceKey<Recipe<?>> SAKE_CASK_RACK = key("sake_cask_rack");
    public static final ResourceKey<Recipe<?>> INGREDIENT_BASKET = key("ingredient_basket");
    public static final ResourceKey<Recipe<?>> SHOP_BENCH = key("shop_bench");
    public static final ResourceKey<Recipe<?>> EMA = key("ema");
    public static final ResourceKey<Recipe<?>> OFUDA = key("ofuda");
    public static final ResourceKey<Recipe<?>> OMAMORI = key("omamori");

    private static ResourceKey<Recipe<?>> key(String path) { return ResourceKey.create(Registries.RECIPE, ReverieDreams.id(path)); }
    private RDJapaneseRecipeKeys() {}
}
