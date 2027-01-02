package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

final class KappaLang {
    private KappaLang() {}

    static void add(TranslationBuilder builder, TranslationTable text) {
        builder.add(RDEntityTypes.KAPPA.value(), text.get("entity.kappa"));
        builder.add(RDEntityTypes.KAPPA_EGG.asItem(), text.get("item.kappa_spawn_egg"));
        GenbuLang.add(builder, text);
        text.addGroup(builder, "kappa.dialog.", SettlementDialogLang.PREFIX + "kappa.");
        text.addGroup(builder, "kappa.feedback.", "entity.reverie_dreams.kappa.");
        for (KappaProfession job : KappaProfession.values()) {
            String key = "kappa.profession." + job.id();
            builder.add(job.label(), text.get(key));
            builder.add(job.label() + ".greet", text.get(key + ".greet"));
            builder.add(job.label() + ".talk", text.get(key + ".talk"));
        }
    }
}
