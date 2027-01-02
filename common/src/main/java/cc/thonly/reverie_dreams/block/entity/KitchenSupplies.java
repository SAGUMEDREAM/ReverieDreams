package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopCounterBlock;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.ItemComparatorView;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** One server-side menu refresh or cooking attempt. Never retain a withdrawal across clicks. */
public final class KitchenSupplies {
    private static final int MAX_COUNTERS = 64;
    private final List<IngredientStack> local;
    private final int vacancies;
    private final Map<Item, List<Source>> stock = new HashMap<>();
    private int counterCount;

    public KitchenSupplies(KitchenwareBlockEntity kitchen, @Nullable Player player) {
        local = kitchen.readInputs();
        vacancies = (int) local.stream().filter(IngredientStack::isEmpty).count();
        if (player != null && kitchen.getLevel() instanceof ServerLevel level && player.level() == level
                && player.isAlive() && Container.stillValidBlockEntity(kitchen, player)) {
            readCounters(level, kitchen.getBlockPos().below(), player);
        }
    }

    private void readCounters(ServerLevel level, BlockPos start, Player player) {
        // Same horizontal neighbours as WorkshopCounterBlock. Prefer the nearest stock, even in loops.
        var queue = new ArrayDeque<BlockPos>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty() && counterCount < MAX_COUNTERS) {
            BlockPos pos = queue.remove();
            if (!level.hasChunkAt(pos) || !(level.getBlockState(pos).getBlock() instanceof WorkshopCounterBlock)
                    || !(level.getBlockEntity(pos) instanceof WorkshopStorageBlockEntity counter)
                    || counter.isRemoved() || counter.isLocked() || !counter.canManage(player)) continue;
            var restaurant = counter.restaurant();
            if (restaurant != null && !restaurant.canEdit(player)) continue;
            counterCount++;
            for (int slot = 0; slot < counter.getContainerSize(); slot++) {
                ItemStack stack = counter.getItem(slot);
                if (!stack.isEmpty()) {
                    stock.computeIfAbsent(stack.getItem(), ignored -> new ArrayList<>()).add(new Source(counter, slot));
                }
            }
            for (Direction direction : WorkshopConnections.DIRECTIONS) {
                BlockPos next = pos.relative(direction);
                if (visited.add(next)) queue.add(next);
            }
        }
    }

    public int counterCount() {
        return counterCount;
    }

    public record Dish(KitchenRecipe recipe, List<IngredientStack> inputs, List<ItemStack> fromCounters) {}

    public Optional<Dish> preview(KitchenRecipe recipe) {
        return plan(recipe).map(plan -> new Dish(recipe, plan.inputs, plan.withdrawals.entrySet().stream()
                .map(entry -> entry.getKey().stack().copyWithCount(entry.getValue())).toList()));
    }

    Optional<Plan> plan(KitchenRecipe recipe) {
        var ingredients = recipe.getIngredients();
        if (ingredients.isEmpty() || ingredients.size() > local.size()) return Optional.empty();
        var localCosts = KitchenRecipeType.ingredientCosts(recipe, local);
        if (localCosts.isPresent()) return Optional.of(new Plan(local, localCosts.get(), Map.of()));
        if (vacancies == 0 || stock.isEmpty()) return Optional.empty();

        // Each borrowed entry fills one free input slot. Try the smallest subsets first (at most five bits).
        int available = 0;
        for (int i = 0; i < ingredients.size(); i++) {
            IngredientStack entry = ingredients.get(i);
            if (entry.isEmpty() || entry.getCount() <= 0) return Optional.empty();
            if (stock.containsKey(entry.asItem())) available |= 1 << i;
        }
        int minimum = Math.max(1, ingredients.size() - (local.size() - vacancies));
        for (int count = minimum; count <= Math.min(vacancies, Integer.bitCount(available)); count++) {
            for (int mask = available; mask != 0; mask = (mask - 1) & available) {
                if (Integer.bitCount(mask) != count) continue;
                var required = new ArrayList<IngredientStack>();
                var borrowed = new ArrayList<IngredientStack>();
                for (int i = 0; i < ingredients.size(); i++) {
                    ((mask & (1 << i)) == 0 ? required : borrowed).add(ingredients.get(i));
                }
                var costs = KitchenRecipeType.slotCosts(required, local);
                if (costs.isEmpty()) continue;
                var withdrawals = reserve(borrowed);
                if (withdrawals.isEmpty()) continue;
                var inputs = new ArrayList<>(local);
                var iterator = borrowed.iterator();
                for (int i = 0; i < inputs.size() && iterator.hasNext(); i++) {
                    if (inputs.get(i).isEmpty()) inputs.set(i, iterator.next());
                }
                return Optional.of(new Plan(inputs, costs.get(), withdrawals));
            }
        }
        return Optional.empty();
    }

    private Map<Source, Integer> reserve(List<IngredientStack> borrowed) {
        // Component-specific entries must be satisfied before generic entries of the same item.
        borrowed.sort(Comparator.comparing(entry -> entry.getComponents().isEmpty()));
        Map<Source, Integer> withdrawals = new LinkedHashMap<>();
        for (IngredientStack entry : borrowed) {
            var required = ItemComparatorView.of(entry);
            int remaining = entry.getCount();
            for (Source source : stock.get(entry.asItem())) {
                ItemStack stack = source.stack();
                if (!required.test(stack)) continue;
                int reserved = withdrawals.getOrDefault(source, 0);
                int take = Math.min(remaining, stack.getCount() - reserved);
                if (take == 0) continue;
                withdrawals.put(source, reserved + take);
                remaining -= take;
                if (remaining == 0) break;
            }
            if (remaining != 0) return Map.of();
        }
        return withdrawals;
    }

    private record Source(WorkshopStorageBlockEntity counter, int slot) {
        ItemStack stack() {
            return counter.getItem(slot);
        }
    }

    record Plan(List<IngredientStack> inputs, int[] costs, Map<Source, Integer> withdrawals) {
        void consume(ServerLevel level, KitchenwareBlockEntity kitchen) {
            BlockPos pos = kitchen.getBlockPos();
            for (int slot = 0; slot < costs.length; slot++) {
                CookingIngredients.consume(level, pos, kitchen.getItem(slot), costs[slot]);
            }
            withdrawals.forEach((source, amount) -> CookingIngredients.consume(level, pos, source.stack(), amount));
            withdrawals.keySet().stream().map(Source::counter).distinct().forEach(WorkshopStorageBlockEntity::setChanged);
        }
    }
}
