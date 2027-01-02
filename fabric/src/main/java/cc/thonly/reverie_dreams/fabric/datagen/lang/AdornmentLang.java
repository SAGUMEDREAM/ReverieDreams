package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.creative_tab.content.AccessoryCreativeTab;
import cc.thonly.reverie_dreams.registry.content.ItemPropDescriptionConsts;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.Locale;

public final class AdornmentLang {
    private AdornmentLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        builder.add(AccessoryCreativeTab.TITLE_KEY, text.get("tab"));
        builder.add("hud.reverie_dreams.wolf_alert", text.get("wolf_alert"));
        builder.add(RDItems.HAKUREI_RIBBON.asItem(), text.get("hakurei_ribbon"));
        builder.add(RDItems.TENGU_CHARM.asItem(), text.get("tengu_charm"));
        builder.add(RDItems.GRAZE_BELL.asItem(), text.get("graze_bell"));
        builder.add(ItemPropDescriptionConsts.HAKUREI_RIBBON_DESCRIPTION, text.get("hakurei_ribbon.description"));
        builder.add(ItemPropDescriptionConsts.TENGU_CHARM_DESCRIPTION, text.get("tengu_charm.description"));
        builder.add(ItemPropDescriptionConsts.GRAZE_BELL_DESCRIPTION, text.get("graze_bell.description"));
        builder.add(ItemPropDescriptionConsts.HAGOROMO_DESCRIPTION, text.get("tengu_hagoromo.description"));
        builder.add(ItemPropDescriptionConsts.HAGOROMO_HINT, text.get("tengu_hagoromo.hint"));
        builder.add("trinkets.slot.head.rd_horns", text.get("horns.slot"));
        builder.add("trinkets.slot.legs.rd_tails", text.get("tails.slot"));
        builder.add("item.reverie_dreams.rd_horns.description", text.get("horns.description"));
        builder.add("item.reverie_dreams.rd_tails.description", text.get("tails.description"));
        for (var piece : Adornment.ALL) {
            String key = "adornment." + piece.name().toLowerCase(Locale.ROOT);
            builder.add(piece.item.asItem(), text.get(key + ".name"));
            builder.add(piece.descriptionKey(), text.get(key + ".effect"));
            builder.add(piece.hintKey(), text.get(key + ".hint"));
        }
    }
}
