package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.Locale;

final class SettlementDialogLang {
    static final String PREFIX = "dialog.reverie_dreams.settlement.";

    private SettlementDialogLang() {}

    static void add(TranslationBuilder builder, TranslationTable text) {
        TenguIndustryLang.add(builder, text);
        KappaLang.add(builder, text);
        addRequests(builder, text,
                SettlementRequest.NET, SettlementRequest.COIL, SettlementRequest.LENS,
                SettlementRequest.WRAPPING, SettlementRequest.PICKLES, SettlementRequest.RESERVOIR,
                SettlementRequest.SHRIMP, SettlementRequest.RAIL, SettlementRequest.DETECTOR,
                SettlementRequest.SENDER, SettlementRequest.RECEIVER, SettlementRequest.SCOPE,
                SettlementRequest.DELAY, SettlementRequest.TONIC, SettlementRequest.RADIO,
                SettlementRequest.CUCUMBERS, SettlementRequest.RATIONS, SettlementRequest.LEATHER);
        TenguRequestLang.add(builder, text);
        addRequests(builder, text,
                SettlementRequest.WINE, SettlementRequest.PAPER, SettlementRequest.WATCH,
                SettlementRequest.DRILL, SettlementRequest.BANQUET, SettlementRequest.NIGHT,
                SettlementRequest.PRANK, SettlementRequest.VILLAGE_GOODS, SettlementRequest.MOUNTAIN_GOODS,
                SettlementRequest.MOON_GOODS, SettlementRequest.ONI_GOODS, SettlementRequest.GROVE_GOODS);
        text.addGroup(builder, "dialog.", PREFIX);
        addRequests(builder, text,
                SettlementRequest.SOYBEANS, SettlementRequest.NEWSPRINT, SettlementRequest.TEA,
                SettlementRequest.FEAST, SettlementRequest.CARROTS, SettlementRequest.BREAKFAST,
                SettlementRequest.ROUNDS);
        text.addGroup(builder, "objective.", PREFIX);
    }

    private static void addRequests(TranslationBuilder builder, TranslationTable text, SettlementRequest... requests) {
        for (SettlementRequest request : requests) {
            builder.add(request.key(), text.get("request." + request.name().toLowerCase(Locale.ROOT)));
        }
    }
}
