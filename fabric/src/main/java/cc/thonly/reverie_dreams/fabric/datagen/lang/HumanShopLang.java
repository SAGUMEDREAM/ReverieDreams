package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.settlement.MoonbowShop.Stall;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.Locale;

/** Binds the settlement catalog to residents, daily markets and physical shops. */
public final class HumanShopLang {
    private HumanShopLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        SettlementDialogLang.add(builder, text);
        builder.add(RDEntityTypes.MOONBOW_MERCHANT.value(), text.get("entity.moonbow_merchant"));
        for (Stall stall : Stall.values()) {
            builder.add(stall.key(), text.get("stall." + stall.name().toLowerCase(Locale.ROOT)));
        }
        text.addGroup(builder, "shop.", "shop.reverie_dreams.");
    }
}
