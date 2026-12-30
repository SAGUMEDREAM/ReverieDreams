package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import cc.thonly.reverie_dreams.paper.album.AlbumRegistry;
import cc.thonly.reverie_dreams.paper.farming.FarmingLootBridge;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.paper.spellcard.StructureRewards;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import net.minecraft.resources.Identifier;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootContext;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import static cc.thonly.reverie_dreams.smoke.SmokeProbe.matches;

final class StructurePlayerChecks implements Listener {
    private static final String TEMPLE = "minecraft:chests/village/village_temple";
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final ProbeActions actions;
    private final Runnable done;
    private final List<Identifier> cards = PatternLibrary.cards();
    private final Identifier move = SokuMoves.catalog().getLast().id();
    private int events;
    private boolean reject;

    StructurePlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        this.done = done;
    }

    void start(boolean restart) {
        actions.arrive(() -> {
            if (restart) {
                check(cards.getLast().equals(PatternItems.pattern(player.getInventory().getItem(7))), "issued card restored");
                check(move.equals(PatternItems.pattern(player.getInventory().getItem(8))), "issued technique restored");
                new AlbumPlayerChecks(tests, player, actions, done).start(true);
                return;
            }
            pools();
            actualLoot();
            command();
        });
    }

    private void pools() {
        check(StructureRewards.cardTables().size() == 23 && FarmingLootBridge.CHESTS.size() == 11, "source table counts");
        for (String table : StructureRewards.cardTables()) {
            boolean common = FarmingLootBridge.CHESTS.contains(table);
            var roll = common ? new Rolls(0, .20f, .30f, .20f, 0, 0) : new Rolls(0, 0, 0);
            var results = StructureRewards.roll(table, roll);
            check(Bukkit.getLootTable(Objects.requireNonNull(NamespacedKey.fromString(table))) != null
                            && results.size() == 2 && results.getFirst() != results.getLast()
                            && results.stream().allMatch(card -> cards.getFirst().equals(PatternItems.pattern(card))),
                    "eligible and independent draws " + table);
        }
        for (String table : FarmingLootBridge.CHESTS) {
            var hit = StructureRewards.roll(table, StructureRewards.cardTables().contains(table)
                    ? new Rolls(1, .20f, .299f, .199f, .25f, .12f) : new Rolls(1, .20f, .299f, .199f));
            check(hit.size() == 2 && matches(hit.getFirst(), "reverie_dreams:bomb_fragment", 3)
                    && matches(hit.getLast(), "reverie_dreams:bomb", 1), "fragments and full item " + table);
        }
        var albums = AlbumRegistry.albums();
        for (int i = 0; i < albums.size(); i++) {
            var pool = StructureRewards.roll("minecraft:chests/end_city_treasure",
                    new Rolls(i, Math.nextDown(.20f), .30f, .20f));
            check(pool.size() == 1 && matches(pool.getFirst(), albums.get(i).item(), 1), "disc " + albums.get(i).item());
        }
        var all = StructureRewards.roll("minecraft:chests/abandoned_mineshaft", new Rolls(0, 0, 0, 0, 0, 0));
        check(all.size() == 5 && matches(all.getFirst(), albums.getFirst().item(), 1)
                && cards.getFirst().equals(PatternItems.pattern(all.getLast())), "independent album, rewards and cards");
        var health = StructureRewards.roll("minecraft:chests/nether_bridge", new Rolls(0, .20f, .01f, .02f));
        check(matches(health.getFirst(), "reverie_dreams:upgraded_health_fragment", 1)
                && matches(health.getLast(), "reverie_dreams:upgraded_health", 1), "other reward branch and minimum");
        check(StructureRewards.roll(TEMPLE, new Rolls(0, .25f, .12f)).isEmpty(), "both exact thresholds miss");
        check(StructureRewards.roll("minecraft:chests/end_city_treasure", new Rolls(0, .20f, .30f, .20f)).isEmpty(),
                "common but no card roll in end city");
        check(StructureRewards.roll("other:chests/village/village_temple", new Rolls(0)).isEmpty(),
                "full namespace is significant");
        for (int i = 0; i < cards.size(); i++) {
            var list = StructureRewards.roll(TEMPLE, i % 2 == 0
                    ? new Rolls(i, Math.nextDown(.25f), .12f) : new Rolls(i, .25f, Math.nextDown(.12f)));
            if (list.size() != 1 || !cards.get(i).equals(PatternItems.pattern(list.getFirst())))
                throw new AssertionError("Unreachable or wrong card " + cards.get(i));
        }
        check(!cards.contains(PatternLibrary.PRACTICE) && !cards.contains(move), "reachable cards=" + cards.size());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void observe(LootGenerateEvent event) {
        if (!TEMPLE.equals(event.getLootTable().getKey().asString())) return;
        events++;
        if (reject) event.setCancelled(true);
    }

    private void actualLoot() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        try {
            var chest = Bukkit.createInventory(null, 27);
            var table = Objects.requireNonNull(Bukkit.getLootTable(Objects.requireNonNull(NamespacedKey.fromString(TEMPLE))));
            var location = player.getLocation();
            var context = new LootContext.Builder(location).build();
            var random = new Random(730);
            reject = true;
            table.fillInventory(chest, random, context);
            check(events == 1 && chest.isEmpty(), "cancelled native fill untouched");
            reject = false;
            boolean found = false;
            for (int attempt = 1; attempt <= 80 && !found; attempt++) {
                chest.clear();
                table.fillInventory(chest, random, context);
                int nativeItems = 0;
                int rewards = 0;
                for (var stack : chest.getStorageContents()) {
                    if (stack == null || stack.isEmpty()) continue;
                    if (CraftEngineItems.getCustomItemId(stack) == null) nativeItems++;
                    else if (PatternItems.pattern(stack) != null && cards.contains(PatternItems.pattern(stack))) rewards++;
                }
                if (nativeItems == 0 || rewards > 2 || events != attempt + 1)
                    throw new AssertionError("Native fill mismatch " + nativeItems + "/" + rewards + "/" + events);
                found = rewards > 0;
            }
            check(found, "vanilla temple loot plus a registered card in " + (events - 1) + " fills");
        } finally {
            HandlerList.unregisterAll(this);
        }
    }

    private void command() {
        var inv = player.getInventory();
        for (int i = 0; i < 36; i++) inv.setItem(i, null);
        String prefix = "touhou pattern ";
        var source = ((CraftPlayer) player).getHandle().createCommandSourceStack();
        var dispatcher = ((CraftServer) Bukkit.getServer()).getServer().getCommands().getDispatcher();
        var command = dispatcher.getRoot().getChild("touhou").getChild("pattern");
        check(!command.canUse(source) && dispatcher.parse(prefix + cards.getFirst(), source).getReader().canRead(),
                "no pattern command for an ordinary account");
        var permission = player.addAttachment(plugin, "reverie_dreams.admin.pattern", true);
        try {
            check(command.canUse(source), "permission grants access without op");
            var typed = prefix + "touhou/th06";
            var suggestions = dispatcher.getCompletionSuggestions(dispatcher.parse(typed, source)).getNow(null);
            var expected = cards.stream().filter(id -> id.getPath().startsWith("touhou/th06")).count();
            check(suggestions != null && expected > 0 && suggestions.getList().size() == expected
                    && suggestions.getList().stream().allMatch(s -> s.getText().startsWith("reverie_dreams:touhou/th06")),
                    "programmed cards only in path completion");
            var absent = TouhouSpells.catalog().stream().filter(row -> row.patternFactory() == null).findFirst().orElseThrow();
            player.performCommand(prefix + absent.id());
            player.performCommand(prefix + "other:missing");
            check(Arrays.stream(inv.getStorageContents()).allMatch(stack -> stack == null || stack.isEmpty()), "no grant for missing or art-only IDs");
            player.performCommand(prefix + cards.getLast());
            player.performCommand(prefix + move);
            player.performCommand(prefix + PatternLibrary.PRACTICE);
            check(cards.getLast().equals(PatternItems.pattern(inv.getItem(0)))
                    && move.equals(PatternItems.pattern(inv.getItem(1)))
                    && PatternLibrary.PRACTICE.equals(PatternItems.pattern(inv.getItem(2))), "three command kinds");
            inv.setItem(7, inv.getItem(0));
            inv.setItem(8, inv.getItem(1));
            for (int i = 0; i < 36; i++) if (i != 7 && i != 8) inv.setItem(i, new ItemStack(Material.STONE, 64));
            var original = inv.getStorageContents();
            player.performCommand(prefix + cards.getFirst());
            check(Arrays.equals(inv.getStorageContents(), original), "full inventory does not replace existing rewards");
            for (int i = 0; i < 36; i++) if (i != 7 && i != 8) inv.setItem(i, null);
        } finally {
            permission.remove();
        }
        check(!command.canUse(source) && dispatcher.parse(prefix + cards.getFirst(), source).getReader().canRead(),
                "permission revoked");
        new AlbumPlayerChecks(tests, player, actions, done).start(false);
    }

    private static final class Rolls extends Random {
        private final int index;
        private final float[] chances;
        private int step;

        Rolls(int index, float... chances) {
            this.index = index;
            this.chances = chances;
        }

        @Override public float nextFloat() { return chances[step++]; }
        @Override public int nextInt(int bound) {
            if (index >= bound) throw new AssertionError("Wrong pool bound " + bound);
            return index;
        }
        @Override public int nextInt(int lower, int upper) {
            if (lower != 1 || upper != 4) throw new AssertionError("Wrong fragment range");
            return index == 0 ? lower : upper - 1;
        }
    }

    private void check(boolean ok, String text) { tests.check(ok, "Structure " + text); }
}
