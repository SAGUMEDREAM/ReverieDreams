package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.lang.AdornmentLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CuisineLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.HeavenLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.HumanShopLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.KeepsakeLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.NetherworldLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.ResidentBondLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.SimplifiedChinese;
import cc.thonly.reverie_dreams.fabric.datagen.lang.TranslationTable;
import cc.thonly.reverie_dreams.fabric.datagen.lang.WingLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.WorldLang;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.util.BundledLanguage;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

/** Owns one {@code assets/reverie_dreams/lang/<locale>.json}, including all derived translations. */
public final class LocalizedLangProvider extends FabricLanguageProvider {
    private final BundledLanguage language;

    public LocalizedLangProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                                 BundledLanguage language) {
        super(output, language.code(), lookup);
        this.language = language;
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
        if (language == BundledLanguage.ZH_HK) {
            TranslationTable.use(language, "overrides", overrides ->
                    generate(BundledLanguage.ZH_TW, registries, overrides.override(builder)));
        } else {
            generate(language, registries, builder);
        }
    }

    private static void generate(BundledLanguage language, HolderLookup.Provider registries, TranslationBuilder builder) {
        TranslationTable.use(language, "catalog", text -> addCatalog(text, builder, language));
        if (language == BundledLanguage.ZH_CN) {
            SimplifiedChinese.add(registries, builder);
        }
        TranslationTable.use(language, "commands", text -> text.addGroup(builder, "", "command.touhou."));
        TranslationTable.use(language, "challenge", text -> text.addGroup(builder, "", "challenge.reverie_dreams."));
        TranslationTable.use(language, "journey", text -> JourneyAdvancements.language(builder, text));
        TranslationTable.use(language, "ropeway", text -> {
            builder.add(RDEntityTypes.ROPEWAY_CABIN.value(), text.get("cabin"));
            text.addGroup(builder, "sign.", "block.reverie_dreams.ropeway_sign.");
            text.addGroup(builder, "message.", "message.reverie_dreams.ropeway.");
        });
        TranslationTable.use(language, "interface", text -> {
            builder.add(RDBlocks.DIRT_PATH_SLAB.asBlock(), text.get("dirt_path_slab"));
            text.addGroup(builder, "settings.", "reverie_dreams.settings.client.");
            text.addGroup(builder, "moon_signal.", "moon_signal.");
            text.addGroup(builder, "lunar_survey.", "lunar_survey.");
            text.addGroup(builder, "redstone.", "block.reverie_dreams.");
        });
        TranslationTable.use(language, "settlement", text -> HumanShopLang.add(builder, text));
        TranslationTable.use(language, "relationships", text -> ResidentBondLang.add(builder, text));
        TranslationTable.use(language, "keepsakes", text -> KeepsakeLang.add(builder, text));
        TranslationTable.use(language, "accessories", text -> {
            WingLang.add(builder, text);
            AdornmentLang.add(builder, text);
        });
        TranslationTable.use(language, "world", text -> {
            WorldLang.addPreset(builder, text);
            NetherworldLang.add(builder, text);
            HeavenLang.add(builder, text);
        });
    }

    private static void addCatalog(TranslationTable text, TranslationBuilder builder, BundledLanguage language) {
        var names = new HashMap<String, String>();
        text.addGroup((key, value) -> {
            if (retiredGhostKey(key)) {
                return;
            }
            builder.add(key, value);
            names.put(key, value);
        }, "", "");
        if (language != BundledLanguage.ZH_CN) {
            CuisineLang.addBlockNames(builder, names);
        }
    }

    // Preserve the source translations for the disabled encounter without shipping obsolete entries.
    private static boolean retiredGhostKey(String key) {
        return switch (key) {
            case "entity.reverie_dreams.ghost", "item.reverie_dreams.ghost_spawn_egg", "gamerule.doGhost",
                 "reverie_dreams.configuration.enableGhostSpawn", "text.autoconfig.reverie_dreams.option.enableGhostSpawn",
                 "text.autoconfig.reverie_dreams.option.enableGhostSpawn.@Tooltip" -> true;
            default -> false;
        };
    }
}
