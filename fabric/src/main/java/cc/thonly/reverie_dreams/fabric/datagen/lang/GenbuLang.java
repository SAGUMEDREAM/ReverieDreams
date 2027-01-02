package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.item.prop.GenbuDevice.Type;
import cc.thonly.reverie_dreams.registry.content.item.RDGenbuItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

final class GenbuLang {
    private GenbuLang() {}

    static void add(TranslationBuilder builder, TranslationTable text) {
        for (Type type : Type.values()) {
            String key = "device." + type.id();
            builder.add(RDGenbuItems.CATALOG.get(type).asItem(), text.get(key));
            builder.add(type.instructions(), text.get(key + ".instructions"));
        }
        text.addGroup(builder, "genbu.", "genbu.reverie_dreams.");
    }
}
