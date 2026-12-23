package cc.thonly.reverie_dreams;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.resources.Identifier;

@SuppressWarnings("SpellCheckingInspection")
@Config(name = ReverieDreams.MOD_ID)
public class ReverieDreamsConfiguration implements ConfigData {
    // AutoConfig groups fields before it filters hidden entries.
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public int configVersion = 2;

    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public boolean enableGensokyoFarLands = false;
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public int gensokyoFarLandsStart = 12_550_824;
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public boolean forceGensokyoBoundaryReturn = true;

    /** Server-side policy; manual structure commands remain available when automatic upgrades are off. */
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public boolean gensokyoStructureAutoUpgrade = false;
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public int gensokyoStructureUpdateBudgetMs = 2;
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public int gensokyoStructureUpdateMaxChunks = 1024;
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public int gensokyoStructureUnloadTimeoutTicks = 1200;
    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    public java.util.List<String> gensokyoStructureUpdateExcluded = new java.util.ArrayList<>();

    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean enableTimeStoppingMultiplayer = false;

    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public int maxUpgradedHealthValue = 40;

    @ConfigEntry.Category("gameplay")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public int maxNpcUpgradedHealthValue = 1024;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean enableYouseiSpawn = true;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean enableGensokyoNpcs = true;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean enableGhostSpawn = false;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean enableAquaticSpawn = true;

    @ConfigEntry.Category("spawning")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 16)
    public int aquaticLocalPopulationLimit = 6;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 16)
    public int npcWorkRange = 8;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 8)
    public int npcWorkVerticalRange = 8;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean npcWorkAutoLogistics = true;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 18)
    public int npcWorkUnloadThreshold = 14;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean chestSortClaimEmptyChests = true;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 2304)
    public int chestSortReserveFood = 16;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 2304)
    public int chestSortReserveTools = 1;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public List<String> chestSortCategoryTags = new ArrayList<>(List.of(
            "minecraft:logs", "minecraft:planks", "minecraft:wool", "minecraft:saplings",
            "minecraft:coals", "c:ores", "c:ingots", "c:nuggets", "c:gems"));

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 2, max = 128)
    public int npcBreedMaxAnimals = 32;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 64)
    public int npcBreedFoodReserve = 2;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public String npcHoneyProduct = "auto";

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public boolean npcHoneyRequireSmoke = true;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public List<String> npcMusicPlaylist = new ArrayList<>();

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public boolean npcMusicLoop = true;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 100)
    public int npcMusicVolume = 100;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 8, max = 128)
    public int npcMusicRange = 64;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public boolean npcCombatPatrol = true;

    @ConfigEntry.Category("npc_logistics")
    @ConfigEntry.Gui.Tooltip
    public String npcCombatTargetPriority = "owner_threat";

    @ConfigEntry.Category("restaurant")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean enableManualCustomerMode = false;

    @ConfigEntry.Category("restaurant")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 4096)
    public int maxCustomerTickTime = 20 * 60;

    @ConfigEntry.Category("restaurant")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 4096)
    public int maxCustomerCooldownTickTime = 20 * 20;

    @ConfigEntry.Category("restaurant")
    @ConfigEntry.Gui.Excluded
    @Deprecated
    public boolean npcCustomerResetTimerPerOrder = false;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public boolean enableAIReplacesGeneralChat = false;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public String apiUrl = "https://api.deepseek.com/v1/chat/completions";

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public String apiKey = "";

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public String aiProxyUrl = "";

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public String model = "deepseek-chat";

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public String chatType = "deepseek";

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int maxChatHistory = 40;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int maxTokens = 512;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public double temperature = 0.7;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int aiDailyRequests = 200;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int aiPlayerDailyRequests = 40;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int aiBackgroundDailyRequests = 20;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int aiDailyTokenBudget = 500000;

    @ConfigEntry.Category("ai")
    @ConfigEntry.Gui.Excluded
    public int aiPlayerDailyTokenBudget = 100000;

    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Tooltip
    public boolean checkUpdate = true;

    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Tooltip
    public boolean debugMode = false;

    /** Optional startup settings. An omitted value follows the loader's development environment. */
    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Excluded
    public Boolean enableVanillaWoolAliases;

    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Excluded
    public Boolean enableVanillaPoplarAliases;

    /** Optional 26.2 decorative sulfur aliases; omitted follows the development environment. */
    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Excluded
    public Boolean enableVanillaSulfurAliases;

    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Tooltip
    public boolean reportResourceReloadError = true;

    /** Changes the writer after restart; existing Zstd chunks remain readable when disabled. */
    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Excluded
    public boolean enableGensokyoChunkZstd = false;

    @ConfigEntry.Category("advanced")
    @ConfigEntry.BoundedDiscrete(min = 1, max = 19)
    @ConfigEntry.Gui.Excluded
    public int gensokyoChunkZstdLevel = 8;

    @ConfigEntry.Category("advanced")
    @ConfigEntry.Gui.Excluded
    public boolean enableDanmakuGlow = true;

    private static void range(String field, int value, int min, int max) throws ValidationException {
        if (value < min || value > max) throw new ValidationException(field + " (" + min + ".." + max + ")");
    }

    public static boolean validMusicFile(String name) {
        return name != null && !name.contains("/") && !name.contains("\\") && !name.contains("..")
                && name.toLowerCase(Locale.ROOT).endsWith(".nbs");
    }

    public String effectiveApiKey() {
        String key = System.getenv("REVERIE_DREAMS_AI_API_KEY");
        return key == null || key.isBlank() ? apiKey : key.strip();
    }

    @Override
    public void validatePostLoad() throws ValidationException {
        range("gensokyoFarLandsStart", gensokyoFarLandsStart, 1, 29_999_983);
        range("npcWorkRange", npcWorkRange, 1, 16);
        range("npcWorkVerticalRange", npcWorkVerticalRange, 1, 8);
        range("npcWorkUnloadThreshold", npcWorkUnloadThreshold, 1, 18);
        range("npcBreedMaxAnimals", npcBreedMaxAnimals, 2, 128);
        range("npcBreedFoodReserve", npcBreedFoodReserve, 0, 64);
        range("npcMusicVolume", npcMusicVolume, 0, 100);
        range("npcMusicRange", npcMusicRange, 8, 128);
        if (!Set.of("auto", "honey", "honeycomb").contains(npcHoneyProduct == null ? "" : npcHoneyProduct)
                || !Set.of("nearest", "owner_threat", "npc_threat").contains(npcCombatTargetPriority == null ? "" : npcCombatTargetPriority))
            throw new ValidationException("npcHoneyProduct / npcCombatTargetPriority");
        if (npcMusicPlaylist == null || npcMusicPlaylist.size() > 64 || npcMusicPlaylist.stream().anyMatch(s -> !validMusicFile(s)))
            throw new ValidationException("npcMusicPlaylist must contain at most 64 local NBS filenames");
        if (this.maxCustomerTickTime < 1) {
            throw new ValidationException("maxCustomerTickTime must be at least 1 tick");
        }
        if (this.maxCustomerCooldownTickTime < 0) {
            throw new ValidationException("maxCustomerCooldownTickTime must be at least 0 ticks");
        }
        if (this.chestSortReserveFood < 0 || this.chestSortReserveFood > 2304
                || this.chestSortReserveTools < 0 || this.chestSortReserveTools > 2304) {
            throw new ValidationException("chestSortReserveFood / chestSortReserveTools must be between 0 and 2304");
        }
        if (this.chestSortCategoryTags == null || this.chestSortCategoryTags.size() > 64
                || this.chestSortCategoryTags.stream().anyMatch(tag -> tag == null
                || Identifier.tryParse(tag) == null)) {
            throw new ValidationException("chestSortCategoryTags must contain at most 64 valid tag identifiers");
        }
    }
}
