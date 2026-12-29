package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.lang.AdornmentLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.AdvancementLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.BeverageDescriptionLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.BlockLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.ChallengeLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CommandHelpLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CommandLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.ConfigLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CuisineLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CustomerEvaluationLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CustomerOrderLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.DanmakuLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.DialogLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.EffectLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.EntityLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.FoodDescriptionLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.GuidebookLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.HumanShopLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.ItemLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.ItemTooltipLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.LandmarkLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.LunarCapitalLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.NPCLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.RoleLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.SoundLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.WingLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.WorldLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.YoukaiSpawnLang;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public final class SimpChineseLangProvider extends FabricLanguageProvider {
    public SimpChineseLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, "zh_cn", lookup);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
        CustomerEvaluationLang.add(builder);
        CustomerOrderLang.add(builder);
        RoleLang.add(builder);
        ConfigLang.add(builder);
        AdvancementLang.add(builder);
        CommandLang.add(builder);
        CommandHelpLang.add(builder, "zh_cn");
        YoukaiSpawnLang.add(builder, "zh_cn");
        HumanShopLang.add(builder, "zh_cn");
        WingLang.add(builder, "zh_cn");
        ChallengeLang.add(builder, "zh_cn");
        AdornmentLang.add(builder, "zh_cn");
        EntityLang.add(registries, builder);
        ItemLang.add(builder);
        EffectLang.add(builder);
        DialogLang.add(builder);
        ItemTooltipLang.add(builder);
        SoundLang.add(builder);
        DanmakuLang.add(builder);
        WorldLang.add(builder);
        cc.thonly.reverie_dreams.fabric.datagen.lang.NetherworldLang.add(builder, "zh_cn");
        LandmarkLang.add(builder);
        LunarCapitalLang.add(builder);
        NPCLang.add(builder);
        BlockLang.add(builder);
        CuisineLang.add(builder);
        FoodDescriptionLang.add(builder);
        BeverageDescriptionLang.add(builder);
        GuidebookLang.add(builder);
    }
}
