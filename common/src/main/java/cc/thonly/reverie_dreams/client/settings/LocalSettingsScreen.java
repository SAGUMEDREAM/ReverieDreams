package cc.thonly.reverie_dreams.client.settings;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ReverieDreamsConfiguration;
import cc.thonly.reverie_dreams.config.ConfigFiles;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Only expose settings that are editable on this installation. */
final class LocalSettingsScreen {
    private static final String OPTION = "text.autoconfig.reverie_dreams.option.";
    private static final String UI = "reverie_dreams.settings.";
    private final ConfigBuilder builder = ConfigBuilder.create();
    private final ConfigEntryBuilder entries = builder.entryBuilder();
    private ConfigCategory page;
    private boolean farLandsEnabled;
    private int farLandsStart;

    static Screen create(Screen parent) {
        return new LocalSettingsScreen().build(parent);
    }

    private Screen build(Screen parent) {
        var holder = AutoConfig.getConfigHolder(ReverieDreamsConfiguration.class);
        var c = holder.getConfig();
        var d = new ReverieDreamsConfiguration();
        var files = ReverieDreams.configFiles();
        var terrain = files.configuredFarLands();
        farLandsEnabled = terrain.enabled();
        farLandsStart = terrain.start();
        builder.setParentScreen(parent).setTitle(Component.translatable(UI + "general"))
                .setAlwaysShowTabs(true).setSavingRunnable(() -> {
                    var edited = new ConfigFiles.FarLands(farLandsEnabled, farLandsStart);
                    if (!edited.equals(terrain)) files.editFarLands(edited);
                    holder.save();
                });

        page("gensokyo");
        toggle("enableGensokyoFarLands", farLandsEnabled, d.enableGensokyoFarLands, v -> farLandsEnabled = v);
        number("gensokyoFarLandsStart", farLandsStart, d.gensokyoFarLandsStart, 1, 29_999_983, v -> farLandsStart = v);
        toggle("forceGensokyoBoundaryReturn", c.forceGensokyoBoundaryReturn, d.forceGensokyoBoundaryReturn,
                v -> c.forceGensokyoBoundaryReturn = v);

        page("work");
        number("npcWorkRange", c.npcWorkRange, d.npcWorkRange, 1, 16, v -> c.npcWorkRange = v);
        number("npcWorkVerticalRange", c.npcWorkVerticalRange, d.npcWorkVerticalRange, 1, 8, v -> c.npcWorkVerticalRange = v);
        number("npcWorkUnloadThreshold", c.npcWorkUnloadThreshold, d.npcWorkUnloadThreshold, 1, 18, v -> c.npcWorkUnloadThreshold = v);
        number("chestSortReserveFood", c.chestSortReserveFood, d.chestSortReserveFood, 0, 2304, v -> c.chestSortReserveFood = v);
        number("chestSortReserveTools", c.chestSortReserveTools, d.chestSortReserveTools, 0, 2304, v -> c.chestSortReserveTools = v);
        strings("chestSortCategoryTags", c.chestSortCategoryTags, d.chestSortCategoryTags,
                tag -> Identifier.tryParse(tag) != null, v -> c.chestSortCategoryTags = v);

        page("restaurant");
        number("maxCustomerTickTime", c.maxCustomerTickTime, d.maxCustomerTickTime, 1, Integer.MAX_VALUE, v -> c.maxCustomerTickTime = v);
        number("maxCustomerCooldownTickTime", c.maxCustomerCooldownTickTime, d.maxCustomerCooldownTickTime, 0, Integer.MAX_VALUE, v -> c.maxCustomerCooldownTickTime = v);
        page("farming");
        number("npcBreedMaxAnimals", c.npcBreedMaxAnimals, d.npcBreedMaxAnimals, 2, 128, v -> c.npcBreedMaxAnimals = v);
        number("npcBreedFoodReserve", c.npcBreedFoodReserve, d.npcBreedFoodReserve, 0, 64, v -> c.npcBreedFoodReserve = v);
        choice("npcHoneyProduct", c.npcHoneyProduct, d.npcHoneyProduct, v -> c.npcHoneyProduct = v, "auto", "honey", "honeycomb");
        toggle("npcHoneyRequireSmoke", c.npcHoneyRequireSmoke, d.npcHoneyRequireSmoke, v -> c.npcHoneyRequireSmoke = v);
        page("spawning");
        number("aquaticLocalPopulationLimit", c.aquaticLocalPopulationLimit, d.aquaticLocalPopulationLimit, 0, 16, v -> c.aquaticLocalPopulationLimit = v);

        page("combat");
        toggle("npcCombatPatrol", c.npcCombatPatrol, d.npcCombatPatrol, v -> c.npcCombatPatrol = v);
        choice("npcCombatTargetPriority", c.npcCombatTargetPriority, d.npcCombatTargetPriority, v -> c.npcCombatTargetPriority = v,
                "owner_threat", "npc_threat", "nearest");
        page("music");
        toggle("npcMusicLoop", c.npcMusicLoop, d.npcMusicLoop, v -> c.npcMusicLoop = v);
        number("npcMusicVolume", c.npcMusicVolume, d.npcMusicVolume, 0, 100, v -> c.npcMusicVolume = v);
        number("npcMusicRange", c.npcMusicRange, d.npcMusicRange, 8, 128, v -> c.npcMusicRange = v);
        strings("npcMusicPlaylist", c.npcMusicPlaylist, d.npcMusicPlaylist,
                ReverieDreamsConfiguration::validMusicFile, v -> c.npcMusicPlaylist = v);

        page("maintenance");
        toggle("checkUpdate", c.checkUpdate, d.checkUpdate, v -> c.checkUpdate = v);
        toggle("reportResourceReloadError", c.reportResourceReloadError, d.reportResourceReloadError, v -> c.reportResourceReloadError = v);
        toggle("debugMode", c.debugMode, d.debugMode, v -> c.debugMode = v);
        var status = ReverieDreams.configFiles().badAI() ? UI + "invalid"
                : c.enableAIReplacesGeneralChat ? "options.on" : "options.off";
        page.addEntry(entries.startTextDescription(Component.translatable(UI + "ai.info", Component.translatable(status))).build());
        page.addEntry(entries.startTextDescription(Component.translatable(UI + "reload.info")).build());
        return builder.build();
    }

    private void page(String key) {
        page = builder.getOrCreateCategory(Component.translatable(UI + key));
    }

    private static Component tip(String key) {
        return Component.translatable(OPTION + key + ".@Tooltip");
    }

    private void number(String key, int current, int fallback, int min, int max, Consumer<Integer> save) {
        page.addEntry(entries.startIntField(Component.translatable(OPTION + key), current)
                .setMin(min).setMax(max).setDefaultValue(fallback).setTooltip(tip(key)).setSaveConsumer(save).build());
    }

    private void toggle(String key, boolean current, boolean fallback, Consumer<Boolean> save) {
        page.addEntry(entries.startBooleanToggle(Component.translatable(OPTION + key), current)
                .setDefaultValue(fallback).setTooltip(tip(key)).setSaveConsumer(save).build());
    }

    private void choice(String key, String current, String fallback, Consumer<String> save, String... choices) {
        page.addEntry(entries.startSelector(Component.translatable(OPTION + key), choices, current)
                .setNameProvider(value -> Component.translatable(UI + "choice." + value))
                .setDefaultValue(fallback).setTooltip(tip(key)).setSaveConsumer(save).build());
    }

    private void strings(String key, List<String> current, List<String> fallback, Predicate<String> valid, Consumer<List<String>> save) {
        page.addEntry(entries.startStrList(Component.translatable(OPTION + key), new ArrayList<>(current))
                .setExpanded(false).setDefaultValue(() -> new ArrayList<>(fallback))
                .setCellErrorSupplier(value -> valid.test(value) ? Optional.empty() : Optional.of(tip(key)))
                .setErrorSupplier(list -> list.size() <= 64 ? Optional.empty() : Optional.of(Component.translatable(UI + "limit")))
                .setTooltip(tip(key)).setSaveConsumer(list -> save.accept(new ArrayList<>(list))).build());
    }
}
