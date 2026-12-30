package cc.thonly.reverie_dreams.paper.spellcard;

import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import cc.thonly.reverie_dreams.paper.album.AlbumRegistry;
import cc.thonly.reverie_dreams.paper.farming.FarmingLootBridge;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/** Mirrors RDLootModifies. Keys, not the world name, determine membership in each independent pool. */
public final class StructureRewards {
    private static final Set<String> CARD_TABLES = List.of(
            BuiltInLootTables.VILLAGE_WEAPONSMITH, BuiltInLootTables.VILLAGE_PLAINS_HOUSE,
            BuiltInLootTables.VILLAGE_SAVANNA_HOUSE, BuiltInLootTables.VILLAGE_TEMPLE,
            BuiltInLootTables.VILLAGE_TOOLSMITH, BuiltInLootTables.ABANDONED_MINESHAFT,
            BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.DESERT_PYRAMID,
            BuiltInLootTables.JUNGLE_TEMPLE, BuiltInLootTables.PILLAGER_OUTPOST,
            BuiltInLootTables.SHIPWRECK_TREASURE, BuiltInLootTables.SHIPWRECK_SUPPLY,
            BuiltInLootTables.BURIED_TREASURE, BuiltInLootTables.UNDERWATER_RUIN_BIG,
            BuiltInLootTables.UNDERWATER_RUIN_SMALL, BuiltInLootTables.RUINED_PORTAL,
            BuiltInLootTables.STRONGHOLD_CROSSING, BuiltInLootTables.STRONGHOLD_LIBRARY,
            BuiltInLootTables.WOODLAND_MANSION, BuiltInLootTables.IGLOO_CHEST,
            BuiltInLootTables.ANCIENT_CITY, BuiltInLootTables.TRIAL_CHAMBERS_SUPPLY,
            BuiltInLootTables.TRIAL_CHAMBERS_CORRIDOR
    ).stream().map(ResourceKey::identifier).map(Object::toString).collect(Collectors.toUnmodifiableSet());

    private StructureRewards() {}

    public static Set<String> cardTables() { return CARD_TABLES; }

    public static List<ItemStack> roll(String table, RandomGenerator random) {
        boolean common = FarmingLootBridge.CHESTS.contains(table);
        boolean cards = CARD_TABLES.contains(table);
        if (!common && !cards) return List.of();
        List<ItemStack> drops = new ArrayList<>(5);
        if (common) {
            if (random.nextFloat() < .20f) {
                var albums = AlbumRegistry.albums();
                drops.add(item(albums.get(random.nextInt(albums.size())).item(), 1));
            }
            if (random.nextFloat() < .30f) {
                drops.add(reward(random.nextInt(2) == 0 ? "upgraded_health_fragment" : "bomb_fragment",
                        random.nextInt(1, 4)));
            }
            if (random.nextFloat() < .20f)
                drops.add(reward(random.nextInt(2) == 0 ? "upgraded_health" : "bomb", 1));
        }
        if (cards && !PatternLibrary.cards().isEmpty()) {
            // Each pool uses the original full list. A repeat is legal.
            if (random.nextFloat() < .25f) drops.add(card(random));
            if (random.nextFloat() < .12f) drops.add(card(random));
        }
        return drops;
    }

    private static ItemStack card(RandomGenerator random) {
        var deck = PatternLibrary.cards();
        return PatternItems.create(deck.get(random.nextInt(deck.size())));
    }

    private static ItemStack reward(String path, int count) {
        return item(Ids.MOD_ID + ":" + path, count);
    }

    private static ItemStack item(String path, int count) {
        var definition = CraftEngineItems.byId(path);
        if (definition == null) throw new IllegalStateException("Missing chest reward " + path);
        var reward = definition.buildBukkitItem();
        reward.setAmount(count);
        return reward;
    }
}
