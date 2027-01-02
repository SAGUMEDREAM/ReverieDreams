package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.registry.content.ItemPropDescriptionConsts;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.Locale;

public final class WingLang {
    private WingLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        builder.add("trinkets.slot.chest.rd_wings", text.get("wing.slot"));
        builder.add(WingAccessory.BLANK.asItem(), text.get("wing.blank"));
        builder.add(ItemPropDescriptionConsts.WING_BLANK_DESCRIPTION, text.get("wing.blank.description"));
        AdvancementLang.addAdvancement(builder, RDBuiltInAdvancements.FIRST_WINGS,
                text.get("first_wings.title"), text.get("first_wings.description"));
        AdvancementLang.addAdvancement(builder, RDBuiltInAdvancements.SCARLET_SISTERS,
                text.get("scarlet_sisters.title"), text.get("scarlet_sisters.description"));
        AdvancementLang.addAdvancement(builder, RDBuiltInAdvancements.GENSOKYO_SKY,
                text.get("gensokyo_sky.title"), text.get("gensokyo_sky.description"));
        builder.add(WingAccessory.DESCRIPTION, text.get("wing.description"));
        for (var wing : WingAccessory.ALL) {
            String key = "wing." + wing.name().toLowerCase(Locale.ROOT);
            builder.add(wing.descriptionKey(), text.get(key + ".effect"));
            builder.add(wing.item().asItem(), text.get(key + ".name"));
        }
    }
}
