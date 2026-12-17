package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.lang.CommandHelpLang;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;
import java.util.concurrent.CompletableFuture;

/** Owns the complete locale file, preserving authored translations outside the help namespace. */
public final class LocalizedLangProvider extends FabricLanguageProvider {
    private final String locale;

    public LocalizedLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> lookup, String locale) {
        super(output, locale, lookup);
        this.locale = locale;
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
        var entries = DataProviderHelper.readResource(LocalizedLangProvider.class,
                "/reverie_dreams/datagen/lang/" + locale + ".json", Codec.unboundedMap(Codec.STRING, Codec.STRING));
        entries.entrySet().stream().filter(e -> !e.getKey().startsWith("command.touhou.help."))
                .sorted(java.util.Map.Entry.comparingByKey()).forEach(e -> builder.add(e.getKey(), e.getValue()));
        CommandHelpLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.YoukaiSpawnLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.DanmakuRenderLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.HumanShopLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.WorldLang.addPreset(builder, locale);
    }
}
