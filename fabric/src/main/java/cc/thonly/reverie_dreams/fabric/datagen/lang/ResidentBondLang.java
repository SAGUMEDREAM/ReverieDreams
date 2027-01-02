package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

import java.util.List;
import java.util.Locale;

public final class ResidentBondLang {
    private ResidentBondLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        text.addGroup(builder, "bond.", "relationship.reverie_dreams.");
        for (var piece : List.of(Keepsake.REIMU, Keepsake.MARISA, Keepsake.CIRNO, Keepsake.SAKUYA,
                Keepsake.YOUMU, Keepsake.ALICE, Keepsake.SANAE, Keepsake.YUKARI)) {
            builder.add(piece.key("inscription"), text.get("inscription." + piece.name().toLowerCase(Locale.ROOT)));
        }
    }
}
