package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.lang.ChallengeLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CommandHelpLang;
import cc.thonly.reverie_dreams.fabric.datagen.lang.CuisineLang;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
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
                .filter(e -> !retiredGhostKey(e.getKey()))
                .filter(e -> !cc.thonly.reverie_dreams.fabric.datagen.lang.WorldLang.overridesCatalog(e.getKey()))
                .sorted(java.util.Map.Entry.comparingByKey()).forEach(e -> builder.add(e.getKey(), e.getValue()));
        builder.add(RDBlocks.DIRT_PATH_SLAB.asBlock(), switch (locale) {
            case "ja_jp" -> "土の道のハーフブロック";
            case "zh_tw" -> "草徑半磚";
            default -> "Dirt Path Slab";
        });
        CuisineLang.addBlockNames(builder, entries);
        CommandHelpLang.add(builder, locale);
        ChallengeLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.LunarFieldLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.YoukaiSpawnLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.DanmakuRenderLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.HumanShopLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.WingLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.AdornmentLang.add(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.WorldLang.addPreset(builder, locale);
        cc.thonly.reverie_dreams.fabric.datagen.lang.NetherworldLang.add(builder, locale);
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
