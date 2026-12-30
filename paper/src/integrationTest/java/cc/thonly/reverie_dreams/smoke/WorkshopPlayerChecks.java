package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.farming.FarmingModule;
import cc.thonly.reverie_dreams.paper.workshop.WorkshopController;
import cc.thonly.reverie_dreams.paper.workshop.WorkshopModule;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.smoke.SmokeProbe.matches;

/** One real protocol player, independent block entities for every recipe, then a full Paper restart. */
final class WorkshopPlayerChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    // The forced chunk also contains an NPC floor at y=259 and plant fixtures up to y=295.
    private static final int Y = 303;
    private static final Path PROGRESS = Path.of("probe-workshop-progress.txt");
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final World world;
    private final PlayerInventory inventory;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable done;
    private final Location home;
    private final Block yagen, mill, tray, roof;
    private final List<Batch> batches = new ArrayList<>();
    private boolean reject, rejected, processed;

    private record Batch(WorkshopController host, String id, String output, int count) {}

    WorkshopPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.player = player;
        this.world = player.getWorld();
        this.inventory = player.getInventory();
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
        home = new Location(world, 7.5, Y, 6.5);
        yagen = block(6, 8);
        mill = block(7, 8);
        tray = block(8, 8);
        roof = tray.getRelative(0, 3, 0);
        if (!restart) Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler public void deny(PlayerInteractEvent event) {
        if (reject && player == event.getPlayer() && event.getAction().isRightClick()) {
            rejected = true;
            event.setCancelled(true);
        }
    }

    void start() {
        inventory.setHeldItemSlot(4);
        clear();
        if (!restart) {
            for (int x = 1; x < 15; x++) for (int z = 2; z < 15; z++) {
                block(x, z).getRelative(0, -1, 0).setType(Material.STONE, false);
            }
            check(world.getHighestBlockYAt(tray.getX(), tray.getZ()) < Y,
                    "clear sky column above tray before temporary cover");
            place(yagen, "yagen");
            place(mill, "stone_mill");
            place(tray, "herb_drying_tray");
            roof.setType(Material.STONE);
        }
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(6000);
        check(player.teleport(home), "player at private workshop platform");
        actions.arrive(restart ? this::restore : this::catalogs);
    }

    private void catalogs() {
        check(parts(yagen).size() == 1 && matches(parts(yagen).getFirst().getItemStack(),
                NS + "workshop/yagen_wheel", 1), "one transient wheel at rest");
        check(yagen.getCollisionShape().getBoundingBoxes().isEmpty() && tray.getCollisionShape().getBoundingBoxes().isEmpty()
                && !mill.getCollisionShape().getBoundingBoxes().isEmpty(), "two passable stations and solid mill");
        actions.click(ItemStack.empty(), yagen, 1, 8, () -> {
            check(menu().getSize() == 54 && menu().getItem(20) != null && menu().getItem(21) == null
                    && menu().getItem(49).getType() == Material.BOOK, "21 ghost outputs and yagen guide slots=" + menu().getSize());
            batches();
            tests.click(0, ClickType.SHIFT_LEFT);
            tests.click(1, ClickType.DOUBLE_CLICK);
            tests.click(2, ClickType.MIDDLE);
            tests.click(60, ClickType.LEFT);
            var drag = new InventoryDragEvent(player.getOpenInventory(), null, ItemStack.of(Material.STONE),
                    false, Map.of(0, ItemStack.of(Material.STONE)));
            Bukkit.getPluginManager().callEvent(drag);
            check(drag.isCancelled() && player.getItemOnCursor().isEmpty() && station(yagen).item(0) == null,
                    "catalogue locks drag and both inventories");
            tests.click(51, ClickType.LEFT);
            tests.next(3, this::millMenu);
        });
    }

    private void millMenu() {
        check(menu().getSize() != 54, "close button closes on following tick");
        actions.click(ItemStack.empty(), mill, 1, 4, () -> {
            check(menu().getSize() == 54 && matches(menu().getItem(2), NS + "ingredient/soybean", 1)
                    && matches(menu().getItem(6), NS + "ingredient/soy_milk", 1)
                    && matches(menu().getItem(11), "minecraft:wheat", 1)
                    && matches(menu().getItem(15), NS + "ingredient/flour", 1)
                    && menu().getItem(48).getType() == Material.BOOK, "two stone mill recipe rows and guide");
            player.closeInventory();
            reject = true;
            actions.click(ItemStack.of(Material.BONE, 3), yagen, 1, 5, () -> {
                check(rejected && station(yagen).item(0) == null && inventory.getItemInMainHand().getAmount() == 3,
                        "cancelled packet moved nothing");
                reject = false;
                actions.click(null, yagen, 1, 4, this::grindStart);
            });
        });
    }

    private void grindStart() {
        check(matches(station(yagen).item(0), "minecraft:bone", 1) && inventory.getItemInMainHand().getAmount() == 2,
                "survival takes one bone");
        actions.click(null, yagen, 1, 4, () -> {
            check(inventory.getItemInMainHand().getAmount() == 2 && station(yagen).progress(0) == 0, "full mill rejects overlapping work");
            actions.click(ItemStack.empty(), yagen, 1, 5, () -> {
                check(station(yagen).progress(0) == 1 && station(yagen).angle() == 1
                                && parts(yagen).size() == 2 && parts(yagen).stream().anyMatch(d -> d.getInterpolationDuration() == 4),
                        "first click moves wheel 22.5 degrees over four ticks");
                harvest();
            });
        });
    }

    private void batches() {
        try {
            var index = SmokeProbe.sourceRow("workshop-shared-assets.json");
            for (String type : List.of("grinding", "milling")) {
                for (var key : index.getAsJsonArray(type + "RecipeIds")) {
                    String id = key.getAsString();
                    var row = SmokeProbe.sourceRow("data/reverie_dreams/" + type
                            + "_recipe/" + id.split(":")[1] + ".json");
                    int i = batches.size();
                    var target = block(2 + i % 12, 11 + i / 12);
                    var host = place(target, type.equals("milling") ? "stone_mill" : "yagen");
                    var input = item(row.get("ingredient").getAsString());
                    check(host.insert(input) && !host.insert(input) && host.item(0).equals(input), "independent input " + id);
                    var output = row.getAsJsonObject("output");
                    batches.add(new Batch(host, id, output.get("id").getAsString(), output.get("count").getAsInt()));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        check(batches.size() == 23, "all manual rows");
        step(1);
    }

    private void step(int n) {
        for (var batch : batches) {
            var host = batch.host;
            if (!host.grind() || host.grind() || host.angle() != n) throw new AssertionError("mill throttling " + n + " " + batch.id);
            if (n < 8) {
                if (host.item(4) != null || host.progress(0) != n) throw new AssertionError("early output " + n + " " + batch.id);
            } else {
                check(host.item(0) == null && matches(host.item(4), batch.output, batch.count)
                        && host.progress(0) == 0 && !host.insert(ItemStack.of(Material.BONE)), "exact output " + batch.id);
                check(matches(host.take(), batch.output, batch.count) && host.take() == null, "single pickup " + batch.id);
                remove(host.location().getBlock());
            }
        }
        if (n < 8) tests.next(4, () -> step(n + 1));
        else processed = true;
    }

    private void harvest() {
        var crop = block(5, 6);
        crop.getRelative(0, -1, 0).setType(Material.FARMLAND);
        check(CraftEngineBlocks.place(crop.getLocation(), Key.of(NS + "soy_beans"), false)
                && FarmingModule.advance(crop, 4) && FarmingModule.age(crop) == 4, "mature soybean on farmland");
        actions.click(ItemStack.empty(), crop, 1, 3, () -> {
            var drops = world.getNearbyEntitiesByType(Item.class, crop.getLocation().add(.5, .5, .5), 1.5);
            int seeds = 0, beans = 0;
            ItemStack harvested = null;
            for (Item drop : drops) {
                var stack = drop.getItemStack();
                int amount = stack.getAmount();
                if (matches(stack, NS + "soy_beans_seeds", amount)) seeds += amount;
                if (matches(stack, NS + "ingredient/soybean", amount)) {
                    beans += amount;
                    harvested = stack.asQuantity(1);
                }
                drop.remove();
            }
            check(FarmingModule.age(crop) == 0 && seeds >= 2 && seeds <= 3 && beans >= 1 && beans <= 3,
                    "soy harvest reset seed=" + seeds + " bean=" + beans);
            var food = harvested.getData(DataComponentTypes.FOOD);
            check(food != null && food.nutrition() == 1 && Math.abs(food.saturation() - .4f) < .0001, "soybean native food");
            inventory.setItemInOffHand(harvested);
            actions.click(ItemStack.of(Material.STICK), mill, 1, true, 4, this::millInput);
        });
    }

    private void millInput() {
        check(inventory.getItemInOffHand().isEmpty() && inventory.getItemInMainHand().getType() == Material.STICK
                && matches(station(mill).item(0), NS + "ingredient/soybean", 1), "offhand only consumed harvested bean");
        clear();
        millStep(1);
    }

    private void millStep(int step) {
        actions.click(ItemStack.empty(), mill, 1, 4, () -> {
            var host = station(mill);
            if (step < 8) {
                check(host.progress(0) == step && host.item(4) == null, "protocol grinding " + step);
                millStep(step + 1);
                return;
            }
            check(matches(host.item(4), NS + "ingredient/soy_milk", 1) && parts(mill).size() == 1,
                    "soy milk waits in output slot with one visible item");
            var food = host.item(4).getData(DataComponentTypes.FOOD);
            check(food != null && food.nutrition() == 1 && Math.abs(food.saturation() - .8f) < .0001, "soy milk native food");
            actions.click(ItemStack.of(Material.WHEAT), mill, 1, 4, () -> {
                check(host.item(0) == null && host.item(4) != null && inventory.getItemInMainHand().getAmount() == 1,
                        "output blocks fresh wheat");
                actions.click(ItemStack.empty(), mill, 1, 4, this::tofu);
            });
        });
    }

    private void tofu() {
        ItemStack milk = null;
        for (var stack : inventory.getStorageContents()) if (matches(stack, NS + "ingredient/soy_milk", 1)) milk = stack;
        check(milk != null && station(mill).item(4) == null && parts(mill).isEmpty(), "one milk transferred on next click");
        var matrix = new ItemStack[9];
        matrix[0] = milk;
        matrix[1] = item(NS + "ingredient/black_salt");
        check(matches(Bukkit.craftItem(matrix, world), NS + "ingredient/tofu", 1), "harvest to soy milk to tofu");
        clear();
        player.setInvulnerable(false);
        player.setNoDamageTicks(0);
        double health = player.getHealth();
        check(player.teleport(mill.getLocation().add(.5, 1, .5)), "standing on mill");
        actions.arrive(() -> tests.next(22, () -> {
            check(player.getHealth() == health, "stone mill has no carrier contact damage");
            player.setInvulnerable(true);
            player.teleport(home);
            actions.arrive(this::loadingTray);
        }));
    }

    private void loadingTray() {
        player.setGameMode(GameMode.CREATIVE);
        actions.click(ItemStack.of(Material.FERN, 2), tray, 1, 4, () -> {
            check(matches(station(tray).item(0), "minecraft:fern", 1) && inventory.getItemInMainHand().getAmount() == 2,
                    "creative inserts one without consumption");
            player.setGameMode(GameMode.SURVIVAL);
            var host = station(tray);
            check(host.insert(ItemStack.of(Material.DANDELION)) && host.insert(ItemStack.of(Material.BLUE_ORCHID)),
                    "all three herb tag choices");
            var marked = ItemStack.of(Material.FERN);
            marked.editMeta(meta -> meta.displayName(Component.text("preserve me")));
            check(host.insert(marked) && !host.insert(ItemStack.of(Material.FERN)), "four independent slots with overflow blocked");
            clear();
            actions.input("sneak", 3, () -> actions.click(ItemStack.empty(), tray, 1, 4, () -> {
                check(host.item(3) == null && host.item(2) != null && inventory.containsAtLeast(marked, 1),
                        "reverse pickup of exact unfinished stack");
                clear();
                check(host.insert(marked), "reinsert marked fern");
                actions.input("stand", 3, () -> actions.click(ItemStack.empty(), tray, 1, 4, this::covered));
            }));
        });
    }

    private void covered() {
        var host = station(tray);
        check(processed && parts(tray).size() == 4 && host.conditions() == WorkshopController.Conditions.COVERED
                        && host.progress(0) == 0, "covered tray paused, 23 manual rows finished");
        check(menu().getSize() == 27 && menu().getItem(1) != null && menu().getItem(2) != null && menu().getItem(3) != null
                        && menu().getItem(5).getType() == Material.SUNFLOWER && matches(menu().getItem(6), NS + "sgui/elements/next", 1)
                        && matches(menu().getItem(7), NS + "dried_herbs", 1) && menu().getItem(21).getType() == Material.BOOK
                        && menu().getItem(22).getType() == Material.OAK_SLAB && menu().getItem(22).lore().size() == 4,
                "drying menu 3 ingredients, duration, output, guide and per-slot status");
        world.setTime(18000);
        // Clock, light engine and menu run on different ticks. Change only one condition at once.
        tests.next(20, () -> {
            check(world.getTime() >= 18000 && world.getTime() < 18200, "midnight clock " + world.getTime());
            roof.setType(Material.AIR);
            awaitCondition(WorkshopController.Conditions.LOW_LIGHT, Material.BLACK_DYE, 100, () -> {
                tests.next(42, () -> {
                    check(host.conditions() == WorkshopController.Conditions.LOW_LIGHT && host.progress(0) == 0,
                            "night pauses drying " + details());
                    roof.setType(Material.STONE);
                    awaitCondition(WorkshopController.Conditions.COVERED, Material.OAK_SLAB, 100, this::rain);
                });
            });
        });
    }

    private void awaitCondition(WorkshopController.Conditions expected, Material icon, int left, Runnable ready) {
        var host = station(tray);
        if (host.conditions() == expected && menu().getItem(22) != null && menu().getItem(22).getType() == icon) {
            check(true, "matched " + expected + " " + details());
            ready.run();
        } else if (left <= 0) throw new AssertionError("Waiting for " + expected + " and " + icon + " " + details());
        else tests.next(2, () -> awaitCondition(expected, icon, left - 2, ready));
    }

    private String details() {
        var host = station(tray);
        var icon = menu().getItem(22);
        return "time=" + world.getTime() + " sky=" + tray.getRelative(0, 1, 0).getLightFromSky()
                + " top=" + world.getHighestBlockYAt(tray.getX(), tray.getZ()) + " weather=" + world.hasStorm() + " state=" + host.conditions()
                + " icon=" + (icon == null ? "none" : icon.getType()) + " progress="
                + List.of(host.progress(0), host.progress(1), host.progress(2), host.progress(3));
    }

    private void rain() {
        world.setClearWeatherDuration(0);
        world.setStorm(true);
        world.setWeatherDuration(1200);
        world.setTime(6000);
        awaitCondition(WorkshopController.Conditions.RAIN, Material.WATER_BUCKET, 120, () -> {
            roof.setType(Material.AIR);
            tests.next(46, () -> {
                var host = station(tray);
                check(host.conditions() == WorkshopController.Conditions.RAIN && host.progress(0) == 0,
                        "exposed tray still paused in rain " + details());
                roof.setType(Material.STONE);
                tests.next(18, () -> {
                    world.setStorm(false);
                    world.setClearWeatherDuration(3600);
                    awaitCondition(WorkshopController.Conditions.COVERED, Material.OAK_SLAB, 150, this::sunny);
                });
            });
        });
    }

    private void sunny() {
        var host = station(tray);
        check(host.progress(0) == 0, "paused until sunny " + details());
        roof.setType(Material.AIR);
        awaitCondition(WorkshopController.Conditions.SUNNY, Material.SUNFLOWER, 100, () -> {
            int start = host.progress(0);
            tests.next(80, () -> {
                check(host.progress(0) == start + 80, "exactly four 20-tick advances " + details());
                player.teleport(new Location(world, 1.5, Y, 2.5));
                tests.next(6, this::save);
            });
        });
    }

    private void save() {
        check(menu().getSize() != 27, "out of range closes catalogue");
        player.teleport(home);
        roof.setType(Material.STONE);
        tests.next(30, this::recordProgress);
    }

    private void recordProgress() {
        var host = station(tray);
        int saved = host.progress(0);
        for (int i = 0; i < 4; i++) check(host.progress(i) == saved, "parallel tray slot " + i);
        check(host.conditions() == WorkshopController.Conditions.COVERED, "covered before restart");
        try {
            Files.writeString(PROGRESS, Integer.toString(saved));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        check(station(yagen).progress(0) == 1 && station(yagen).angle() == 1, "partially ground bone before restart");
        check(station(mill).insert(ItemStack.of(Material.WHEAT)), "reserve one wheat for break");
        HandlerList.unregisterAll(this);
        clear();
        done.run();
    }

    private void restore() {
        int saved;
        try {
            saved = Integer.parseInt(Files.readString(PROGRESS));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var host = station(tray);
        check(host.conditions() == WorkshopController.Conditions.COVERED && saved > 0 && saved < 1200, "covered on restart");
        for (int i = 0; i < 4; i++) check(host.progress(i) == saved, "exact retained progress " + i + " = " + saved);
        check(Component.text("preserve me").equals(host.item(3).getItemMeta().displayName()), "retained custom input name");
        check(parts(tray).size() == 4 && parts(yagen).size() == 2 && parts(mill).size() == 1, "no cloned displays on restart");
        check(station(yagen).angle() == 1 && station(yagen).progress(0) == 1, "angle and partial work restored");
        var old = station(mill);
        check(matches(old.item(0), "minecraft:wheat", 1), "wheat stored on restart");
        remove(mill);
        check(!old.available() && old.take() == null && parts(mill).isEmpty(), "removed station unusable, no display");
        var drops = world.getNearbyEntitiesByType(Item.class, mill.getLocation().add(.5, .5, .5), 1.4);
        check(drops.size() == 1 && matches(drops.iterator().next().getItemStack(), "minecraft:wheat", 1),
                "break recovers exactly one stored input");
        drops.forEach(Item::remove);
        roof.setType(Material.AIR);
        finishBone(2);
        waitForDry(saved, 0);
    }

    private void finishBone(int step) {
        var host = station(yagen);
        check(host.grind() && host.angle() == step, "resumed bone click " + step);
        if (step < 8) tests.next(4, () -> finishBone(step + 1));
        else {
            check(matches(host.item(4), "minecraft:bone_meal", 4), "four bone meal after resumed grind");
            for (int i = 0; i < 36; i++) inventory.setItem(i, ItemStack.of(Material.STONE, 64));
            inventory.setHeldItemSlot(4);
            // A nearly full inventory with one free hand still receives exactly four.
            inventory.setItemInMainHand(null);
            actions.click(null, yagen, 1, 4, () -> {
                check(host.item(4) == null && matches(inventory.getItemInMainHand(), "minecraft:bone_meal", 4), "resumed output delivered");
                clear();
            });
        }
    }

    private void waitForDry(int previous, int ticks) {
        if (ticks > 1240) throw new AssertionError("Drying timeout at " + previous);
        var host = station(tray);
        int current = host.progress(0);
        if (current != previous) {
            int expected = previous + 20;
            check(current == expected % 1200, "active drying ticks " + expected);
            for (int i = 1; i < 4; i++) {
                if (host.progress(i) != current) throw new AssertionError("Unequal slots at " + expected);
            }
            if (expected == 1200) {
                tests.next(5, this::finished);
                return;
            }
        }
        tests.next(5, () -> waitForDry(current, ticks + 5));
    }

    private void finished() {
        var host = station(tray);
        check(parts(tray).stream().filter(d -> matches(d.getItemStack(), NS + "dried_herbs", 1)).count() == 4,
                "exactly four dry outputs after 1200 active ticks");
        check(matches(host.take(), NS + "dried_herbs", 1) && host.item(3) == null, "dry output pickup in reverse order");
        actions.click(ItemStack.empty(), tray, 1, 5, () -> {
            check(menu().getSize() == 27 && menu().getItem(22).lore().size() == 3, "three finished rows ready");
            remove(tray);
            check(menu().getSize() != 27 && parts(tray).isEmpty(), "removal closes viewers and clears tray");
            int count = world.getNearbyEntitiesByType(Item.class, tray.getLocation().add(.5, .5, .5), 1.4)
                    .stream().map(Item::getItemStack).filter(s -> matches(s, NS + "dried_herbs", s.getAmount()))
                    .mapToInt(ItemStack::getAmount).sum();
            check(count == 3 && host.take() == null, "three recoverable outputs after one already collected");
            remove(yagen);
            check(parts(yagen).isEmpty(), "wheel removed");
            clear();
            done.run();
        });
    }

    private Block block(int x, int z) { return world.getBlockAt(x, Y, z); }

    private WorkshopController place(Block block, String name) {
        check(CraftEngineBlocks.place(block.getLocation(), Key.of(NS + name), false), "CE placement " + name);
        return station(block);
    }

    private void remove(Block block) {
        check(CraftEngineBlocks.remove(block, null, false, false, true)
                && WorkshopModule.controllerAt(block) == null, "CE station removed");
    }

    private WorkshopController station(Block block) {
        var controller = WorkshopModule.controllerAt(block);
        if (controller == null || !controller.available()) throw new AssertionError("No workshop at " + block);
        return controller;
    }

    private List<ItemDisplay> parts(Block block) {
        return world.getNearbyEntitiesByType(ItemDisplay.class, block.getLocation().add(.5, .5, .5), .49)
                .stream().filter(e -> !e.isPersistent() && e.getItemDisplayTransform() == ItemDisplay.ItemDisplayTransform.NONE)
                .toList();
    }

    private static ItemStack item(String id) {
        return id.startsWith("minecraft:") ? ItemStack.of(Material.matchMaterial(id)) : CraftEngineItems.byId(id).buildBukkitItem();
    }

    private void clear() {
        for (int i = 0; i < 36; i++) inventory.setItem(i, null);
        inventory.setItemInOffHand(null);
    }

    private Inventory menu() { return player.getOpenInventory().getTopInventory(); }
    private void check(boolean passed, String message) { tests.check(passed, "Workshop " + message); }
}
