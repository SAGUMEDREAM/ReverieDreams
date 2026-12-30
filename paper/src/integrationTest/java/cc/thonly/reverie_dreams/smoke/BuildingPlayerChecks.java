package cc.thonly.reverie_dreams.smoke;

import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.List;

final class BuildingPlayerChecks {
    private static final List<String> TYPES = List.of("door", "trapdoor", "fence_gate", "pressure_plate");
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final Runnable done;
    private final boolean restart;

    BuildingPlayerChecks(PlayerSmokeChecks tests, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
    }

    void start() {
        player.getInventory().setHeldItemSlot(4);
        actions.arrive(() -> visit(0));
    }

    private void visit(int index) {
        if (index == TYPES.size()) {
            done.run();
            return;
        }
        String id = "reverie_dreams:spiritual_" + TYPES.get(index);
        Block target = player.getWorld().getBlockAt(index < 2 ? 9 : 5, 142, index % 2 == 0 ? 7 : 9);
        boolean plate = index == 3;
        if (restart) {
            verify(target, id, !plate, "after restart");
            if (plate) breakOnce(index, target, id);
            else actions.click(ItemStack.empty(), target, 4, 5, () -> {
                verify(target, id, false, "closed");
                breakOnce(index, target, id);
            });
            return;
        }
        var stack = CraftEngineItems.byId(id).buildBukkitItem();
        actions.click(stack, target.getRelative(0, -1, 0), 1, 5, () -> {
            verify(target, id, false, "placed");
            check(player.getInventory().getItemInMainHand().isEmpty(), "consumed one " + id);
            if (plate) {
                var item = target.getWorld().dropItem(target.getLocation().add(.5, .3, .5), new ItemStack(Material.STONE));
                item.setVelocity(new Vector());
                item.setPickupDelay(100);
                tests.next(10, () -> {
                    verify(target, id, true, "weighted");
                    item.remove();
                    tests.next(24, () -> {
                        verify(target, id, false, "weight removed");
                        visit(index + 1);
                    });
                });
            } else actions.click(null, target, 4, 5, () -> {
                verify(target, id, true, "opened");
                visit(index + 1);
            });
        });
    }

    private void verify(Block target, String id, boolean active, String phase) {
        var state = CraftEngineBlocks.getCustomBlockState(target);
        String property = id.endsWith("_plate") ? "powered" : "open";
        check(matches(state, id, property, active), phase + " " + id + " state=" + state);
        if (id.endsWith("_door")) {
            var upper = CraftEngineBlocks.getCustomBlockState(target.getRelative(0, 1, 0));
            check(matches(upper, id, property, active), phase + " upper half " + upper);
        }
    }

    private static boolean matches(ImmutableBlockState state, String id, String property, boolean value) {
        return state != null && state.owner().value().id().toString().equals(id) && state.propertyEntries().entrySet()
                .stream().anyMatch(e -> e.getKey().name().equals(property) && Boolean.valueOf(value).equals(e.getValue()));
    }

    private void breakOnce(int index, Block target, String id) {
        check(player.breakBlock(target), "break " + id);
        tests.next(3, () -> {
            var drops = target.getWorld().getNearbyEntitiesByType(Item.class, target.getLocation().toCenterLocation(), 2.5)
                    .stream().filter(item -> SmokeProbe.matches(item.getItemStack(), id, 1)).toList();
            check(drops.size() == 1 && target.isEmpty() && (index != 0 || target.getRelative(0, 1, 0).isEmpty()),
                    "one drop and no orphan half " + id + " drops=" + drops.size());
            drops.getFirst().remove();
            visit(index + 1);
        });
    }

    private void check(boolean ok, String message) { tests.check(ok, "Building " + message); }
}
