package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.Locale;

public final class KeepsakeLang {
    private KeepsakeLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        for (var slot : Keepsake.NEW_SLOTS) {
            builder.add(slot.nameKey(), text.get("slot." + slot.name().toLowerCase(Locale.ROOT)));
        }
        for (var piece : Keepsake.ALL) {
            String key = piece.name().toLowerCase(Locale.ROOT);
            builder.add(piece.item.asItem(), text.get(key + ".name"));
            builder.add(piece.key("description"), text.get(key + ".description"));
            builder.add(piece.key("hint"), text.get(key + ".hint"));
        }
        text.addGroup(builder, "message.", "keepsake.reverie_dreams.");
    }
}
