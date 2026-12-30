package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.api.event.CustomBlockPlaceEvent;
import net.momirealms.craftengine.bukkit.block.entity.renderer.constant.ItemDisplayBlockEntityElementConfig;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.function.BiConsumer;

final class CuisinePlayerChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    private static final String DISH = NS + "cuisine/seafood_miso_soup";
    private static final String SECOND = NS + "cuisine/horai-dama_no_eda";
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final ProbeActions actions;
    private final Block dish, other;
    private final boolean restart;
    private final Runnable done;
    private final Difficulty difficulty;
    private int cancelled;
    private boolean deny;

    CuisinePlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
        difficulty = player.getWorld().getDifficulty();
        dish = player.getWorld().getBlockAt(9, 142, 7);
        other = player.getWorld().getBlockAt(5, 142, 9);
    }

    static void verifyStates(Map<String, ConfigurationSection> blocks, BiConsumer<Boolean, String> require) {
        int count = 0;
        for (String id : blocks.keySet()) {
            if (!id.startsWith(NS + "cuisine/")) continue;
            var block = CraftEngineBlocks.byId(Key.of(id));
            var state = block.defaultState();
            var raw = (BlockState) state.customBlockState().minecraftState();
            var visual = (BlockState) state.visualBlockState().minecraftState();
            var renderers = state.constantRenderers();
            var empty = EmptyBlockGetter.INSTANCE;
            var box = visual.getShape(empty, BlockPos.ZERO).bounds();
            require.accept(visual.is(Blocks.TRIPWIRE) && box.maxY == .5 && box.minY == 0
                            && raw.getCollisionShape(empty, BlockPos.ZERO).isEmpty()
                            && visual.getCollisionShape(empty, BlockPos.ZERO).isEmpty()
                            && state.settings().hardness() == .1f && state.settings().resistance() == .1f
                            && renderers.length == 1 && renderers[0] instanceof ItemDisplayBlockEntityElementConfig model
                            && model.itemId().asString().equals(id.replace(":cuisine/", ":plated_cuisine/"))
                            && model.scale().x == 1 && model.displayContext().toString().equalsIgnoreCase("NONE"),
                    "Dish display and collision " + id + " " + visual + " " + box);
            count++;
        }
        require.accept(count == 164, "All 164 dish states checked");
    }

    void start() {
        player.getInventory().setHeldItemSlot(4);
        actions.arrive(() -> {
            if (restart) {
                check(placed(dish, DISH) && placed(other, SECOND), "two different dishes survived restart");
                breakDish(dish, DISH, () -> breakDish(other, SECOND, done));
                return;
            }
            Bukkit.getPluginManager().registerEvents(this, plugin);
            player.getWorld().setDifficulty(Difficulty.EASY);
            player.setFoodLevel(8);
            player.setSaturation(0);
            player.setExhaustion(0);
            actions.click(item(DISH, 2), dish.getRelative(BlockFace.DOWN), 1, 3, () -> {
                check(dish.isEmpty() && held().getAmount() == 2, "normal right click does not place");
                actions.use(null, 39, this::ate);
            });
        });
    }

    private void ate() {
        check(held().equals(item(DISH, 1)) && player.getFoodLevel() == 10 && Math.abs(player.getSaturation() - 1.4f) < .001,
                "no extra food per property, hunger=" + player.getFoodLevel() + " saturation=" + player.getSaturation());
        player.setFoodLevel(20);
        player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 600, 0));
        actions.use(item(NS + "beverage/milk", 1), 40, () -> {
            int remaining = ReverieDreamsPlugin.getMod().getFood().protectionTicks(player);
            check(held().getType() == Material.GLASS_BOTTLE && !player.hasPotionEffect(PotionEffectType.POISON)
                    && remaining > 1760 && remaining <= 1800, "milk at full hunger, glass bottle, cleanse, ticks=" + remaining);
            player.setFoodLevel(8);
            actions.use(item(NS + "ingredient/butter", 1), 38, () -> {
                check(held().getType() == Material.BOWL && player.getFoodLevel() == 9,
                        "butter bowl and ingredient hunger=" + player.getFoodLevel());
                actions.input("sneak", 4, this::cancel);
            });
        });
    }

    @EventHandler(priority = EventPriority.LOW)
    public void block(CustomBlockPlaceEvent event) {
        if (deny && event.player() == player && event.customBlock().id().asString().equals(DISH)) {
            cancelled++;
            event.setCancelled(true);
        }
    }

    private void cancel() {
        check(player.isSneaking(), "secondary use active");
        deny = true;
        actions.click(item(DISH, 2), dish.getRelative(BlockFace.DOWN), 1, 5, () -> {
            deny = false;
            check(cancelled == 1 && dish.isEmpty() && held().equals(item(DISH, 2)) && !player.hasActiveItem(),
                    "cancelled placement no consumption, hook count=" + cancelled);
            actions.click(null, dish.getRelative(BlockFace.DOWN), 1, 5, () -> {
                check(placed(dish, DISH) && held().equals(item(DISH, 1)), "survival placed one serving");
                player.setGameMode(GameMode.CREATIVE);
                actions.click(item(SECOND, 1), other.getRelative(BlockFace.DOWN), 1, 5, () -> {
                    check(placed(other, SECOND) && held().equals(item(SECOND, 1)), "creative placed without deduction");
                    HandlerList.unregisterAll(this);
                    player.setGameMode(GameMode.SURVIVAL);
                    player.getWorld().setDifficulty(difficulty);
                    actions.input("stand", 3, done);
                });
            });
        });
    }

    private void breakDish(Block target, String key, Runnable next) {
        player.getInventory().setItemInMainHand(ItemStack.empty());
        check(player.breakBlock(target), "break " + key);
        tests.next(3, () -> {
            var drops = target.getWorld().getNearbyEntitiesByType(Item.class, target.getLocation().toCenterLocation(), 1.2);
            check(drops.size() == 1 && SmokeProbe.matches(drops.iterator().next().getItemStack(), key, 1),
                    "one edible drop " + key + " count=" + drops.size());
            drops.forEach(Item::remove);
            next.run();
        });
    }

    private static boolean placed(Block block, String id) {
        var state = CraftEngineBlocks.getCustomBlockState(block);
        return state != null && state.owner().value().id().asString().equals(id);
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private static ItemStack item(String id, int n) {
        var stack = CraftEngineItems.byId(id).buildBukkitItem();
        stack.setAmount(n);
        return stack;
    }

    private void check(boolean passed, String detail) { tests.check(passed, "Cuisine " + detail); }
}
