package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

final class ResidentQuestInventory {
    interface GainObserver { void gained(ServerPlayer player, Holder<Item> item, int amount, ResidentQuestCheck.Snapshot snapshot); }
    private final Predicate<ServerPlayer> extraWatch;
    private final GainObserver observer;
    private final ResidentQuestBook book;
    private final Map<UUID, Map<Holder<Item>, Integer>> observations = new HashMap<>();
    private final Set<UUID> transactions = new HashSet<>();

    ResidentQuestInventory(ResidentQuestBook book) {
        this(book, player -> false, (player, item, amount, snapshot) -> {});
    }
    ResidentQuestInventory(ResidentQuestBook book, Predicate<ServerPlayer> extraWatch, GainObserver observer) {
        this.book = book; this.extraWatch = extraWatch; this.observer = observer;
    }

    <T> T observe(ServerPlayer player, Supplier<T> operation) {
        UUID id = player.getUUID();
        if (transactions.contains(id) || !watches(player)) return operation.get();
        reconcile(player);
        transactions.add(id);
        try {
            return operation.get();
        } finally {
            transactions.remove(id);
            reconcile(player);
        }
    }

    void reconcile(ServerPlayer player) {
        UUID id = player.getUUID();
        if (!watches(player)) {
            observations.remove(id);
            return;
        }
        if (transactions.contains(id)) return;
        var after = contents(player);
        var before = observations.put(id, after);
        if (before == null || before.equals(after)) return;
        for (var entry : after.entrySet()) {
            int gained = entry.getValue() - before.getOrDefault(entry.getKey(), 0);
            if (gained > 0) {
                var snapshot = ResidentQuestCheck.Snapshot.capture(player).with(Map.of(ResidentQuestCounter.TARGET,
                        BuiltInRegistries.ITEM.getKey(entry.getKey().value()).toString()), Map.of());
                book.record(player, ResidentQuest.Event.OBTAIN, snapshot, count -> count.matches(entry.getKey()) ? gained : 0);
                observer.gained(player, entry.getKey(), gained, snapshot);
            }
        }
    }

    void forget(ServerPlayer player) {
        observations.remove(player.getUUID());
    }

    private boolean watches(ServerPlayer player) {
        var server = player.level().getServer();
        return server.isSameThread() && server.getPlayerList().getPlayer(player.getUUID()) == player
                && player.isAlive() && !player.isSpectator()
                && (book.watches(player, ResidentDefinition.prototype(), ResidentQuest.Event.OBTAIN) || extraWatch.test(player));
    }

    private static Map<Holder<Item>, Integer> contents(ServerPlayer player) {
        var result = new HashMap<Holder<Item>, Integer>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            add(result, inventory.getItem(slot));
        }
        // A regular click can keep the acquired stack on the cursor until the next click.
        add(result, player.containerMenu.getCarried());
        return result;
    }

    private static void add(Map<Holder<Item>, Integer> totals, ItemStack stack) {
        if (!stack.isEmpty()) totals.merge(stack.getItem().builtInRegistryHolder(), stack.getCount(), Integer::sum);
    }
}
