package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.core.HolderLookup;

/** Existing registry-backed and programmatic Simplified Chinese contributions. */
public final class SimplifiedChinese {
    private SimplifiedChinese() {}

    public static void add(HolderLookup.Provider registries, TranslationBuilder builder) {
        CustomerEvaluationLang.add(builder);
        CustomerOrderLang.add(builder);
        RoleLang.add(builder);
        ConfigLang.add(builder);
        AdvancementLang.add(builder);
        EntityLang.add(registries, builder);
        ItemLang.add(builder);
        EffectLang.add(builder);
        DialogLang.add(builder);
        ItemTooltipLang.add(builder);
        SoundLang.add(builder);
        DanmakuLang.add(builder);
        WorldLang.add(builder);
        LandmarkLang.add(builder);
        TenjoLang.add(builder);
        LunarCapitalLang.add(builder);
        NPCLang.add(builder);
        BlockLang.add(builder);
        CuisineLang.add(builder);
        FoodDescriptionLang.add(builder);
        BeverageDescriptionLang.add(builder);
        GuidebookLang.add(builder);
    }
}
