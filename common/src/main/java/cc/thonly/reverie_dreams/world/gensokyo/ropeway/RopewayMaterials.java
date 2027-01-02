package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayNetwork.Installation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A one-use quote. Positive differences are collected, negative ones are refunded. */
final class RopewayMaterials {
    private final UUID owner;
    private final boolean creative;
    private final Installation result;
    private final int chainDelta;
    private final int carDelta;
    private boolean settled;

    private record Debit(int slot, int count) {}

    static int chains(RopewayLine line) {
        var nodes = line.nodes();
        double length = 0;
        for (int i = 1; i < nodes.size(); i++) length += Math.sqrt(nodes.get(i).distSqr(nodes.get(i - 1)));
        return (int) Math.ceil(length / 8) + 2 * (nodes.size() - 2);
    }

    static RopewayMaterials plan(ServerPlayer player, Installation old, RopewayLine line) {
        return new RopewayMaterials(player.getUUID(), player.hasInfiniteMaterials(), old, line);
    }

    RopewayMaterials(UUID owner, boolean creative, Installation old, RopewayLine line) {
        if (old == null && line == null) throw new IllegalArgumentException("No ropeway to settle");
        if (old != null && !owner.equals(old.line().owner()) || line != null && !owner.equals(line.owner())
                || old != null && line != null && old.line().id() != line.id())
            throw new IllegalArgumentException("Mismatched ropeway or owner for " + owner);
        this.owner = owner;
        this.creative = creative;
        int paid = old == null ? 0 : old.paidChains();
        boolean car = old != null && old.paidCar();
        int needed = line == null ? 0 : chains(line);
        int retained = creative ? Math.min(paid, needed) : needed;
        boolean keepCar = line != null && (!creative || car);
        result = line == null ? null : new Installation(line, retained, keepCar, false);
        chainDelta = retained - paid;
        carDelta = Boolean.compare(keepCar, car);
    }

    Installation result() {
        return result;
    }

    String summary() {
        var parts = new ArrayList<String>();
        if (chainDelta != 0) parts.add((chainDelta > 0 ? "消耗 " : "退还 ") + Math.abs(chainDelta) + " 条铁链");
        if (carDelta != 0) parts.add(carDelta > 0 ? "消耗 1 辆矿车" : "退还 1 辆矿车");
        return parts.isEmpty() ? "无需补交或退还材料" : String.join("，", parts);
    }

    String shortage(ServerPlayer player) {
        return prepare(player, new ArrayList<>());
    }

    private String prepare(ServerPlayer player, List<Debit> debits) {
        if (settled || !owner.equals(player.getUUID()) || player.hasInfiniteMaterials() != creative
                || !player.isAlive() || player.isSpectator()) return "结算状态已变化，请重新预览。";
        if (chainDelta <= 0 && carDelta <= 0) return null;
        var inventory = player.getInventory();
        var chains = new ItemStack(Items.IRON_CHAIN);
        var cart = new ItemStack(Items.MINECART);
        int missingChains = Math.max(chainDelta, 0);
        int missingCarts = Math.max(carDelta, 0);
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (missingChains > 0 && ItemStack.isSameItemSameComponents(stack, chains)) {
                int count = Math.min(stack.getCount(), missingChains);
                debits.add(new Debit(slot, count));
                missingChains -= count;
            } else if (missingCarts > 0 && ItemStack.isSameItemSameComponents(stack, cart)) {
                debits.add(new Debit(slot, 1));
                missingCarts--;
            }
            if (missingChains == 0 && missingCarts == 0) return null;
        }
        String lack = missingChains > 0 ? missingChains + " 条铁链" : "";
        if (missingCarts > 0) lack += (lack.isEmpty() ? "" : "和") + "1 辆矿车";
        return "还缺 " + lack + "。仅使用未改名、无附加数据的普通材料。";
    }

    /** Run on the owning server thread after all geometry, ownership and capacity checks. */
    void settle(ServerPlayer player) {
        var debits = new ArrayList<Debit>();
        String failure = prepare(player, debits);
        if (failure != null) throw new IllegalStateException("Ropeway payment for " + owner + " failed. " + failure);
        settled = true;
        var inventory = player.getInventory();
        for (var debit : debits) inventory.removeItem(debit.slot(), debit.count());
        if (chainDelta < 0) inventory.placeItemBackInInventory(new ItemStack(Items.IRON_CHAIN, -chainDelta));
        if (carDelta < 0) inventory.placeItemBackInInventory(new ItemStack(Items.MINECART));
        if (chainDelta != 0 || carDelta != 0) {
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
    }
}
