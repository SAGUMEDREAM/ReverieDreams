package cc.thonly.reverie_dreams.creative_tab;

import cc.thonly.reverie_dreams.creative_tab.content.AccessoryCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.BaseCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.BeverageCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.DanmakuCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.DecorationCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.FoodCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.FumoCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.IngredientCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.ItemBlockCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.KitchenwareCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.NPCSpawnEggCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.RoleCardCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.SeedCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.SpawnEggCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.SpellcardCreativeTab;
import cc.thonly.reverie_dreams.creative_tab.content.TemplateCreativeTab;

public class RDCreativeTabs {
    public static void initialize() {
        BaseCreativeTab.bootstrap();
        ItemBlockCreativeTab.bootstrap();
        AccessoryCreativeTab.bootstrap();
        DecorationCreativeTab.bootstrap();
        DanmakuCreativeTab.bootstrap();
        SpellcardCreativeTab.bootstrap();
        TemplateCreativeTab.bootstrap();
        FumoCreativeTab.bootstrap();
        RoleCardCreativeTab.bootstrap();

        KitchenwareCreativeTab.bootstrap();
        IngredientCreativeTab.bootstrap();
        FoodCreativeTab.bootstrap();
        BeverageCreativeTab.bootstrap();
        SeedCreativeTab.bootstrap();

        SpawnEggCreativeTab.bootstrap();
        NPCSpawnEggCreativeTab.bootstrap();
    }
}
