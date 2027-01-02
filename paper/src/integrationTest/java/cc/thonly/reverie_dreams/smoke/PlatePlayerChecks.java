package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.plate.PlateController;
import cc.thonly.reverie_dreams.paper.plate.PlateModule;
import net.kyori.adventure.text.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.block.entity.renderer.constant.ItemDisplayBlockEntityElementConfig;
import net.momirealms.craftengine.core.util.Direction;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

import java.util.Collection;
import java.util.UUID;

/** Real block-use packets, actual CE controllers and display entities on a disposable server. */
final class PlatePlayerChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    private static final String MILK = "beverage/milk";
    private static final String DISH = "cuisine/seafood_miso_soup";
    private static final UUID BELL = new UUID(19, 1), GUEST = new UUID(19, 2);
    private final PlayerSmokeChecks checks;
    private final JavaPlugin plugin;
    private final Player player;
    private final boolean restart;
    private final Runnable done;
    private final ProbeActions actions;
    private final Block block, lower;
    private final Difficulty difficulty;
    private boolean denyInteraction, denyConsume, denyEject;
    private int interactions, consumed, ejected;

    PlatePlayerChecks(PlayerSmokeChecks checks, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.checks = checks;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        this.done = done;
        actions = new ProbeActions(checks, player, restart);
        block = player.getWorld().getBlockAt(9, 142, 8);
        lower = player.getWorld().getBlockAt(5, 142, 6);
        difficulty = player.getWorld().getDifficulty();
    }

    void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        player.getWorld().setDifficulty(Difficulty.EASY);
        player.getInventory().setHeldItemSlot(4);
        verifyStates();
        actions.arrive(() -> {
            if (restart) resume();
            else actions.click(item("plate", 2), block.getRelative(BlockFace.DOWN), 1, 5, this::placed);
        });
    }

    private void verifyStates() {
        var states = CraftEngineBlocks.byId(Key.of(NS + "plate")).variantProvider().states();
        int count = 0;
        for (var state : states) {
            var raw = (BlockState) state.customBlockState().minecraftState();
            var face = state.get(state.<Direction>getProperty("facing"));
            var support = state.get(state.<String>getProperty("support"));
            boolean paired = state.get(state.<Boolean>getProperty("has_drink"));
            double dy = switch (support) { case "path" -> -9.0 / 16; case "slab" -> -.5; case "floor" -> 0;
                default -> throw new AssertionError(support); };
            var renderer = (ItemDisplayBlockEntityElementConfig) state.constantRenderers()[0];
            var offset = renderer.translation();
            var right = face.counterClockWise();
            double x = paired ? -2.5 / 16 : 0;
            var axis = renderer.rotation().transform(new Vector3f(-1, 0, 0));
            check(raw.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
                    && renderer.itemId().asString().equals(NS + "plated_cuisine/plate")
                    && near(offset.x, right.stepX() * x) && near(offset.z, right.stepZ() * x) && near(offset.y, dy)
                    && near(axis.x, right.stepX()) && near(axis.z, right.stepZ())
                    && near(renderer.scale().x, paired ? 10f / 14 : 1) && near(renderer.scale().y, 1)
                    && near(renderer.scale().x, renderer.scale().z), "state " + state + " right=" + axis + " offset=" + offset);
            count++;
        }
        check(count == 24, "all 24 plate states");
    }

    private void placed() {
        var p = plate(block);
        check(p.dish() == null && p.drink() == null && held().equals(item("plate", 1)), "empty plate, hand=" + held());
        check(facing(block).name().equals(player.getFacing().getOppositeFace().name()),
                "placed facing " + facing(block) + " opposite player " + player.getFacing());
        denyInteraction = true;
        click(block, item(DISH, 2), false, () -> {
            denyInteraction = false;
            check(interactions == 1 && p.dish() == null && held().equals(item(DISH, 2)), "cancelled interaction");
            click(block, null, false, () -> {
                check(p.dish().equals(item(DISH, 1)) && held().equals(p.dish()) && displays(block).size() == 1,
                        "placed one display and kept one meal");
                player.getInventory().setItemInOffHand(item(MILK, 2));
                actions.click(null, block, 1, true, 5, this::paired);
            });
        });
    }

    private void paired() {
        var p = plate(block);
        check(p.drink() != null && p.drink().equals(item(MILK, 1)) && paired(block)
                && player.getInventory().getItemInOffHand().equals(item(MILK, 1)), "offhand added one milk");
        var parts = displays(block);
        check(parts.size() == 2, "two independent transient displays " + parts.size());
        var dish = display(block, "plated_" + DISH);
        var cup = display(block, "plated_drink/" + MILK);
        var right = facing(block).counterClockWise();
        for (var part : parts) {
            var pose = part.getTransformation();
            var offset = pose.getTranslation();
            double dx = part.equals(cup) ? 5.25 / 16 : -2.5 / 16;
            double scale = part.equals(cup) ? 4.5 / 8 : 10f / 14;
            check(!part.isPersistent() && near(offset.x, right.stepX() * dx) && near(offset.z, right.stepZ() * dx)
                    && near(pose.getScale().x, scale) && near(offset.y, scale / 2 + (part.equals(cup) ? 0 : 1.0 / 16) - .5),
                    "display position and scale " + dx);
        }
        dish.remove();
        checks.next(23, () -> {
            check(displays(block).size() == 2 && !display(block, "plated_" + DISH).equals(dish)
                    && p.dish().equals(item(DISH, 1)), "lost display regenerated without changing inventory");
            player.getInventory().setItemInOffHand(null);
            player.setFoodLevel(20);
            actions.input("sneak", 4, this::full);
        });
    }

    private void full() {
        var tool = ItemStack.of(Material.DIAMOND_AXE);
        click(block, tool, false, () -> {
            check(plate(block).dish() != null && consumed == 0, "full hunger keeps food");
            player.setFoodLevel(8);
            player.setSaturation(0);
            player.setExhaustion(0);
            denyConsume = true;
            click(block, null, false, () -> {
                denyConsume = false;
                check(consumed == 1 && plate(block).dish() != null && player.getFoodLevel() == 8, "cancelled eating");
                click(block, null, false, () -> {
                    var p = plate(block);
                    check(consumed == 2 && player.getFoodLevel() == 10 && p.dish() == null && p.drink() != null
                            && held().equals(tool), "sneak ate only main dish with held axe, remainder=" + p.dish());
                    player.setFoodLevel(20);
                    click(block, null, true, this::drank);
                });
            });
        });
    }

    private void drank() {
        var p = plate(block);
        int ticks = ReverieDreamsPlugin.getMod().getFood().protectionTicks(player);
        check(consumed == 3 && ticks > 1780 && p.drink() != null && p.drink().getType() == Material.GLASS_BOTTLE
                && paired(block) && held().getType() == Material.DIAMOND_AXE, "cup remainder and effects " + ticks);
        display(block, "plated_drink/minecraft/glass_bottle");
        actions.input("stand", 3, () -> {
            denyEject = true;
            click(block, ItemStack.empty(), true, () -> {
                denyEject = false;
                check(ejected == 1 && p.drink() != null && drops(block).isEmpty(), "cancelled item spawn preserved cup");
                click(block, null, true, () -> {
                    var items = drops(block);
                    check(p.drink() == null && !paired(block) && items.size() == 1 && displays(block).isEmpty()
                            && items.iterator().next().getItemStack().equals(ItemStack.of(Material.GLASS_BOTTLE)), "cup ejected once");
                    items.forEach(Item::remove);
                    lower.getRelative(BlockFace.DOWN).setType(Material.OAK_SLAB);
                    actions.click(item("plate", 1), lower.getRelative(BlockFace.DOWN), 1, 5, this::slab);
                });
            });
        });
    }

    private void slab() {
        var p = plate(lower);
        check(support(lower).equals("slab"), "placed on lower slab");
        player.setGameMode(GameMode.CREATIVE);
        click(lower, ItemStack.of(Material.BREAD, 4), false, () -> {
            player.setGameMode(GameMode.SURVIVAL);
            check(held().getAmount() == 4 && p.dish().equals(ItemStack.of(Material.BREAD))
                    && near(display(lower, "plated_food/minecraft/bread").getY(), lower.getY()), "creative bread at lower height");
            var below = lower.getRelative(BlockFace.DOWN);
            var slab = (Slab) below.getBlockData();
            slab.setType(Slab.Type.DOUBLE);
            below.setBlockData(slab, true);
            checks.next(5, () -> {
                check(plate(lower) == p && support(lower).equals("floor") && p.dish().getType() == Material.BREAD
                        && near(display(lower, "plated_food/minecraft/bread").getY(), lower.getY() + .5), "slab merge raised setting");
                below.setType(Material.STONE_SLAB);
                checks.next(4, () -> {
                    check(support(lower).equals("slab"), "support lowered again");
                    below.setType(Material.AIR);
                    checks.next(5, this::supportRemoved);
                });
            });
        });
    }

    private void supportRemoved() {
        var items = drops(lower);
        check(PlateModule.controllerAt(lower) == null && displays(lower).isEmpty() && items.size() == 2
                && items.stream().anyMatch(it -> it.getItemStack().equals(ItemStack.of(Material.BREAD)))
                && items.stream().anyMatch(it -> it.getItemStack().equals(item("plate", 1))),
                "removed support returns plate and bread once " + items.stream().map(Item::getItemStack).toList());
        items.forEach(Item::remove);
        var p = plate(block);
        var food = named();
        check(p.serve(food, BELL, GUEST) && !p.serve(food, BELL, GUEST), "restaurant dish cannot overwrite");
        food.setAmount(3);
        check(p.dish().equals(named()) && p.takeDish(BELL, BELL) == null, "storage snapshot isolated and guest protected");
        click(block, item(MILK, 1), false, () -> {
            check(p.canTakeDish(BELL, GUEST) && p.drink() != null && paired(block), "side drink preserves restaurant assignment");
            finish();
        });
    }

    private void resume() {
        var p = plate(block);
        check(p.dish().equals(named()) && p.drink().equals(item(MILK, 1)) && paired(block) && displays(block).size() == 2,
                "both servings, custom name and displays restored");
        check(p.hasRestaurantDish() && p.canTakeDish(BELL, GUEST) && !p.canTakeDish(GUEST, GUEST),
                "restaurant and guest survived restart");
        p.releaseDish(GUEST);
        check(p.isUnassignedDish(BELL) && !p.canTakeDish(BELL, GUEST) && !p.assign(GUEST, BELL)
                && p.assign(BELL, GUEST) && p.canTakeDish(BELL, GUEST), "reservation released and reassigned");
        player.getInventory().setItemInMainHand(ItemStack.empty());
        check(player.breakBlock(block), "break setting");
        checks.next(4, () -> {
            var items = drops(block);
            check(items.size() == 3 && displays(block).isEmpty() && PlateModule.controllerAt(block) == null
                    && items.stream().anyMatch(it -> it.getItemStack().equals(named()))
                    && items.stream().anyMatch(it -> it.getItemStack().equals(item(MILK, 1)))
                    && items.stream().anyMatch(it -> it.getItemStack().equals(item("plate", 1))),
                    "dropped exactly three items " + items.stream().map(Item::getItemStack).toList());
            items.forEach(Item::remove);
            finish();
        });
    }

    private void finish() {
        HandlerList.unregisterAll(this);
        player.getWorld().setDifficulty(difficulty);
        done.run();
    }

    private void click(Block target, ItemStack stack, boolean cup, Runnable after) {
        var right = facing(target).counterClockWise();
        double shift = cup ? 5.25 / 16 : paired(target) ? -2.5 / 16 : 0;
        actions.clickAt(stack, target, 1, false, new Vector(.5 + right.stepX() * shift, .5, .5 + right.stepZ() * shift), 5, after);
    }

    private static Direction facing(Block target) {
        var state = CraftEngineBlocks.getCustomBlockState(target);
        return state.get(state.<Direction>getProperty("facing"));
    }

    private static boolean paired(Block target) {
        var state = CraftEngineBlocks.getCustomBlockState(target);
        return state.get(state.<Boolean>getProperty("has_drink"));
    }

    private static String support(Block target) {
        var state = CraftEngineBlocks.getCustomBlockState(target);
        return state.get(state.<String>getProperty("support"));
    }

    private static PlateController plate(Block target) {
        var host = PlateModule.controllerAt(target);
        if (host == null || !host.available()) throw new AssertionError("No usable plate at " + target);
        return host;
    }

    private static Collection<Item> drops(Block at) {
        return at.getWorld().getNearbyEntitiesByType(Item.class, at.getLocation().toCenterLocation(), 1.6);
    }

    private static Collection<ItemDisplay> displays(Block at) {
        return at.getWorld().getNearbyEntitiesByType(ItemDisplay.class, at.getLocation().toCenterLocation(), .7);
    }

    private static ItemDisplay display(Block at, String id) {
        return displays(at).stream().filter(it -> SmokeProbe.matches(it.getItemStack(), NS + id, 1)).findFirst()
                .orElseThrow(() -> new AssertionError("Missing " + id + " at " + at));
    }

    private static boolean near(double x, double expected) { return Math.abs(x - expected) < .0001; }
    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private static ItemStack item(String path, int n) { return CraftEngineItems.byId(NS + path).buildBukkitItem().asQuantity(n); }
    private static ItemStack named() {
        var dish = item(DISH, 1);
        dish.editMeta(meta -> meta.customName(Component.text("Reserved soup")));
        return dish;
    }

    private void check(boolean ok, String message) { checks.check(ok, "Plate " + message); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void interact(PlayerInteractEvent event) {
        if (denyInteraction && event.getPlayer() == player && block.equals(event.getClickedBlock())) {
            interactions++;
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void consume(PlayerItemConsumeEvent event) {
        if (event.getPlayer() != player) return;
        consumed++;
        if (denyConsume) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void spawn(ItemSpawnEvent event) {
        if (denyEject && event.getEntity().getItemStack().getType() == Material.GLASS_BOTTLE) {
            ejected++;
            event.setCancelled(true);
        }
    }
}
