package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

/** Instructions shared by settlement request details and the player's journal. */
final class TenguRequestLang {
    private TenguRequestLang() {}

    static void add(TranslationBuilder builder, TranslationTable text) {
        String prefix = SettlementDialogLang.PREFIX;
        builder.add(prefix + "issuer", text.get("journal.issuer"));
        builder.add(prefix + "return_to", text.get("journal.return_to"));
        builder.add(prefix + "ready_return", text.get("journal.ready_return"));
        text.addGroup(builder, "journal.tengu.", prefix + "tengu.");
    }
}
