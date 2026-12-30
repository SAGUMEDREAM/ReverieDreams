package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.ofuda.OfudaController;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Optional gate fixture. Real 26.1 packets for right clicks. Server positioning for deterministic crossings. */
final class OfudaSmokeChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final boolean restart;
    private final Runnable complete;
    private final World home;
    private final ProbeActions actions;
    private World land;
    private Block shrine;
    private Block frame;
    private Block statue;
    private Block alarm;
    private Block lamp;
    private Block ward;
    private Block marker;
    private Block farMarker;
    private Husk direct;
    private Husk nearby;

    OfudaSmokeChecks(PlayerSmokeChecks tests, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.restart = restart;
        this.complete = complete;
        this.home = player.getWorld();
        this.actions = new ProbeActions(tests, player, restart);
    }

    void start() {
        land = Bukkit.getWorld(Ids.namespacedKey("gensokyo"));
        check(land != null && land != home && land.getMaxHeight() - land.getMinHeight() == 1536,
                "Empty high dimension loaded at reverie_dreams:gensokyo, worlds=" +
                        Bukkit.getWorlds().stream().map(w -> w.getKey().toString()).toList());
        player.getInventory().setHeldItemSlot(6);
        frame = home.getBlockAt(7, 142, -4);
        statue = frame.getRelative(-3, 0, 0);
        shrine = land.getBlockAt(11386, 768, 5020);
        alarm = home.getBlockAt(6, 142, 9);
        lamp = alarm.getRelative(-1, 0, 0);
        ward = home.getBlockAt(9, 142, 9);
        marker = home.getBlockAt(6, 142, 7);
        farMarker = home.getBlockAt(10, 142, 7);
        if (restart) {
            restored();
            return;
        }
        home.setGameRule(GameRules.SPAWN_MOBS, false);
        home.setDifficulty(Difficulty.NORMAL);
        for (int x = 0; x <= 15; x++) for (int z = -10; z <= 15; z++)
            home.getBlockAt(x, 141, z).setType(Material.STONE, false);
        lamp.setType(Material.REDSTONE_LAMP);
        next(5, this::clean);
    }

    private void clean() {
        player.clearActivePotionEffects();
        actions.use(stack("purifying_ofuda"), 6, () -> {
            check(amount() == 2 && !cooling("purifying_ofuda"), "No negative effects, no consumption or cooldown");
            for (var type : List.of(PotionEffectType.POISON, PotionEffectType.WEAKNESS, PotionEffectType.SPEED))
                player.addPotionEffect(new PotionEffect(type, 200, 0));
            actions.use(held(), 5, this::purified);
        });
    }

    private void purified() {
        check(amount() == 1 && cooling("purifying_ofuda") && !cooling("revealing_ofuda")
                && !player.hasPotionEffect(PotionEffectType.POISON) && !player.hasPotionEffect(PotionEffectType.WEAKNESS)
                && player.hasPotionEffect(PotionEffectType.SPEED), "Purification consumes exactly one paper and keeps positive effects");
        player.removePotionEffect(PotionEffectType.SPEED);
        actions.use(stack("revealing_ofuda"), 5, () -> {
            check(amount() == 2 && !cooling("revealing_ofuda"), "No supernatural targets, no consumption or cooldown");
            direct = husk(7.5, 12.5);
            nearby = husk(9.5, 12.5);
            actions.use(held(), 6, this::revealed);
        });
    }

    private Husk husk(double x, double z) {
        return home.spawn(new Location(home, x, 142, z), Husk.class, mob -> {
            mob.setAdult();
            mob.setAI(false);
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(false);
            mob.getEquipment().clear();
        });
    }

    private void revealed() {
        check(amount() == 1 && cooling("revealing_ofuda") && direct.hasPotionEffect(PotionEffectType.GLOWING)
                && nearby.hasPotionEffect(PotionEffectType.GLOWING), "Both undead in range revealed");
        actions.use(stack("sealing_ofuda"), 9, this::sealed);
    }

    private boolean timed(Husk mob, String id) {
        return mob.getPersistentDataContainer().getOrDefault(Ids.namespacedKey(id), PersistentDataType.LONG, -1L)
                > home.getGameTime();
    }

    private void sealed() {
        check(amount() == 1 && cooling("sealing_ofuda") && timed(direct, "sealed_until")
                && timed(direct, "seal_resistance_until") && direct.getHealth() == 20
                && !timed(nearby, "sealed_until"), "Thrown seal immobilizes exactly the hit mob, no snowball damage");
        var teleport = new EntityTeleportEvent(direct, direct.getLocation(), direct.getLocation().add(0, 0, 1));
        check(!teleport.callEvent(), "Sealed mob teleport event cancelled");
        actions.use(stack("exorcism_paper"), 9, this::exorcised);
    }

    private void exorcised() {
        check(amount() == 1 && cooling("exorcism_paper") && direct.getHealth() == 9 && nearby.getHealth() == 12.5
                && direct.hasPotionEffect(PotionEffectType.WEAKNESS) && nearby.hasPotionEffect(PotionEffectType.SLOWNESS),
                "Exorcism deals 11 direct and 7.5 splash exactly once, health=" + direct.getHealth() + "," + nearby.getHealth());
        check(!timed(direct, "sealed_until") && timed(direct, "seal_resistance_until"), "Damage releases seal but not resistance");
        direct.remove();
        nearby.remove();
        place(alarm, "alarm_ofuda", () -> {
            check(!lit(), "Alarm idle without hostile mobs");
            direct = husk(7.5, 11.5);
            next(12, this::alarmed);
        });
    }

    private boolean lit() { return lamp.getBlockData() instanceof Lightable state && state.isLit(); }

    private void alarmed() {
        var control = OfudaController.at(alarm);
        check(control != null && control.alarmEndsAt() > home.getGameTime() && control.alarmEndsAt() <= home.getGameTime() + 20
                && lit() && lamp.getBlockPower() == 15, "Alarm supplies power 15 to a real redstone lamp for one second, lit=" + lit() + ", power=" + lamp.getBlockPower()
                        + ", remaining=" + (control == null ? null : control.alarmEndsAt() - home.getGameTime()));
        next(26, () -> {
            check(alarm.getType().isAir() && !lit() && drops(alarm) == 0, "Spent alarm extinguishes lamp and drops no items");
            player.setInvulnerable(false);
            check(targetAttempt(), "Native mob targeting permitted without a ward");
            direct.setTarget(player);
            check(player.equals(direct.getTarget()), "Attacker acquired a player before placement, mode=" + player.getGameMode()
                    + ", attacker=" + direct.isValid() + ", world=" + home.getDifficulty());
            place(ward, "ward_ofuda", () -> next(11, this::guarded));
        });
    }

    private boolean targetAttempt() {
        // CraftMob#setTarget uses a null reason and deliberately skips the event fired by an AI goal.
        return new EntityTargetLivingEntityEvent(direct, player, EntityTargetEvent.TargetReason.CLOSEST_PLAYER).callEvent();
    }

    private void guarded() {
        check(direct.getTarget() == null, "Ward removes previously acquired target");
        check(!targetAttempt(), "Ward cancels the hostile AI target event");
        direct.setTarget(player);
        check(player.equals(direct.getTarget()), "Plugin-assigned target bypasses native AI events");
        next(12, this::cleared);
    }

    private void cleared() {
        check(direct.getTarget() == null, "Ward ticker also clears direct plugin assignments nearby");
        direct.remove();
        player.setInvulnerable(true);
        place(marker, "guidance_ofuda", () -> place(farMarker, "guidance_ofuda", () -> {
            check(OfudaController.at(marker).placedAt() < OfudaController.at(farMarker).placedAt(), "Placement order recorded");
            actions.use(held(), 5, () -> {
                check(amount() == 1 && cooling("guidance_ofuda"), "Guidance uses owned route without consuming a marker");
                approachGate();
            });
        }));
    }

    private void place(Block target, String path, Runnable after) {
        actions.click(stack(path), target.getRelative(0, -1, 0), 1, 5, () -> {
            check(amount() == 1, "Consumed one on placement " + path + " held=" + amount() + " block=" + target.getType());
            verifyMarker(target, path);
            after.run();
        });
    }

    private void verifyMarker(Block target, String path) {
        var control = OfudaController.at(target);
        check(control != null && control.active() && path.equals(control.kind())
                && player.getUniqueId().equals(control.owner()) && control.owner().equals(control.channel())
                && control.expiresAt() - control.placedAt() == (path.equals("guidance_ofuda") ? 48000 : 24000),
                (restart ? "Restored " : "Placed ") + path + " with owner, route and duration at " + target.getX());
    }

    private int drops(Block target) {
        return target.getWorld().getNearbyEntitiesByType(Item.class, target.getLocation().add(.5, .5, .5), 2).size();
    }

    private void approachGate() {
        check(!crossed(), "Player has no crossing flag before entering");
        move(frame.getLocation().add(-.5, 0, 2.5));
        next(7, () -> actions.click(stack("boundary_ofuda"), frame.getRelative(0, -1, 2), 1, 6, () -> {
            check(amount() == 2 && rifts(home).isEmpty(), "Boundary ofuda cannot bypass first crossing");
            actions.click(stack("boundary_statue"), statue.getRelative(0, -1, 0), 1, 5, this::incomplete);
        }));
    }

    private void incomplete() {
        check(amount() == 1 && custom(statue, "boundary_statue"), "Statue placed by protocol");
        var state = CraftEngineBlocks.getCustomBlockState(statue);
        check(!state.get(state.<Boolean>getProperty("lit")), "Unlit before offering, behavior=" + state.behavior().getClass().getSimpleName());
        actions.click(new ItemStack(Material.COPPER_INGOT, 2), statue, 3, 5, () -> {
            check(amount() == 2, "An incomplete gate cannot consume copper");
            gate(frame, false);
            var loads = new ArrayList<CompletableFuture<?>>();
            for (int x : new int[]{-7, 0, 7}) for (int z : new int[]{-7, 0, 7})
                loads.add(land.getChunkAtAsync(shrine.getRelative(x, 0, z).getLocation()));
            await(CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new)), 600);
        });
    }

    private void await(CompletableFuture<Void> chunks, int budget) {
        if (budget <= 0) throw new AssertionError("Timed out preparing test shrine");
        if (!chunks.isDone()) { next(4, () -> await(chunks, budget - 4)); return; }
        chunks.join();
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++)
            shrine.getRelative(x, -1, z).setType(Material.STONE, false);
        gate(shrine, true);
        next(5, () -> actions.click(held(), statue, 3, 6, this::offering));
    }

    private static void gate(Block base, boolean shrine) {
        int width = shrine ? 3 : 2;
        for (int x = -width; x <= width; x++) {
            var foot = base.getRelative(x, 0, 0);
            if (Math.abs(x) == width) {
                if (shrine) foot.setType(Material.POLISHED_ANDESITE, false);
                for (int y = shrine ? 1 : 0; y <= 5; y++)
                    foot.getRelative(0, y, 0).setType(Material.STRIPPED_MANGROVE_LOG, false);
            } else foot.getRelative(0, 5, 0).setType(shrine ? Material.MANGROVE_SLAB : Material.STRIPPED_MANGROVE_LOG, false);
        }
    }

    private void offering() {
        check(amount() == 1, "Complete frame accepts one copper ingot, amount=" + amount()
                + ", state=" + CraftEngineBlocks.getCustomBlockState(statue)
                + ", player=" + player.getLocation().toBlockLocation());
        check(statue.getLightFromBlocks() == 6, "Lit statue emits light level six, level=" + statue.getLightFromBlocks());
        actions.click(held(), statue, 3, 5, () -> {
            check(amount() == 1 && !crossed() && player.getWorld() == home, "Reopening is free, right click alone does not move player");
            move(frame.getLocation().add(.5, 0, 1.5));
            next(6, () -> {
                move(frame.getLocation().add(.5, 0, -.5));
                next(12, this::arrived);
            });
        });
    }

    private void arrived() {
        check(crossed() && player.getWorld() == land && player.getLocation().getBlock().equals(shrine.getRelative(0, 0, -2)),
                "Physical crossing records progress and lands in front of Hakurei Shrine, at=" + player.getLocation());
        var exit = shrine.getRelative(-4, 0, -1);
        check(custom(exit, "boundary_statue"), "Return statue installed after first crossing");
        move(shrine.getLocation().add(-1.5, 0, -1.5));
        next(7, () -> actions.click(new ItemStack(Material.AIR), exit, 5, 5, () -> {
            move(shrine.getLocation().add(.5, 0, -.5));
            next(6, () -> {
                move(shrine.getLocation().add(.5, 0, 1.5));
                next(12, this::returned);
            });
        }));
    }

    private void returned() {
        check(player.getWorld() == home && player.getLocation().getBlock().equals(frame.getRelative(0, 0, 2)),
                "Gate returns to original side of home torii");
        var rift = frame.getRelative(0, 0, 5);
        actions.click(stack("boundary_ofuda"), rift.getRelative(0, -1, 0), 1, 5, () -> {
            check(amount() == 1 && rifts(home).size() == 2 && rifts(land).size() == 2,
                    "One boundary ofuda opens two non-persistent double-layer rifts");
            move(rift.getLocation().add(.5, 0, .5));
            next(16, this::throughRift);
        });
    }

    private void throughRift() {
        check(player.getWorld() == land && player.getPortalCooldown() > 0 && player.getPortalCooldown() <= 100,
                "Rift transfers player and applies 100 tick cooldown");
        var target = shrine.getRelative(0, 0, -2);
        var landing = player.getLocation().getBlock();
        check(!landing.equals(target) && landing.getY() == target.getY()
                && landing.getLocation().distanceSquared(target.getLocation()) <= 18
                && landing.getRelative(0, -1, 0).getType() == Material.STONE, "Safe return point lies outside destination rift");
        move(target.getLocation().add(.5, 0, .5));
        next(12, () -> {
            check(player.getWorld() == land, "Portal cooldown suppresses immediate return");
            next(player.getPortalCooldown() + 9, () -> {
                check(player.getWorld() == home && player.getPortalCooldown() > 0, "Paired rift transfers back after cooldown");
                finish();
            });
        });
    }

    private void restored() {
        check(crossed() && custom(statue, "boundary_statue") && statue.getLightFromBlocks() == 6,
                "First crossing and statue charge survive a server restart");
        check(rifts(home).isEmpty() && rifts(land).isEmpty(), "Temporary rifts do not leak through restart");
        verifyMarker(ward, "ward_ofuda");
        verifyMarker(marker, "guidance_ofuda");
        verifyMarker(farMarker, "guidance_ofuda");
        check(OfudaController.at(marker).placedAt() < OfudaController.at(farMarker).placedAt(),
                "Guidance placement order survives CE save and load");
        actions.use(stack("guidance_ofuda"), 5, () -> {
            check(amount() == 2 && cooling("guidance_ofuda"), "Restored route is usable");
            marker.getRelative(0, -1, 0).setType(Material.AIR);
            check(CraftEngineBlocks.remove(ward, null, false, true, false)
                    && CraftEngineBlocks.remove(farMarker, null, false, true, false), "Break restored markers");
            next(5, () -> {
                check(marker.getType().isAir() && drops(marker) == 0 && drops(ward) == 0 && drops(farMarker) == 0,
                        "Detached and broken markers have no drops");
                finish();
            });
        });
    }

    private void finish() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        player.getInventory().setHeldItemSlot(0);
        move(new Location(home, 7.5, 142, 7.5));
        home.setDifficulty(Difficulty.PEACEFUL);
        next(6, () -> new GapSmokeChecks(tests, player, actions, restart, complete).start());
    }

    private boolean crossed() {
        return player.getPersistentDataContainer().getOrDefault(Ids.namespacedKey("torii/crossed"), PersistentDataType.BYTE, (byte) 0) == 1;
    }

    static List<ItemDisplay> rifts(World world) {
        return world.getEntitiesByClass(ItemDisplay.class).stream().filter(e -> !e.isPersistent()
                && !e.getItemStack().isEmpty() && Ids.namespacedKey("gap_portal").equals(e.getItemStack().getItemMeta().getItemModel())).toList();
    }

    private static boolean custom(Block block, String id) {
        var state = CraftEngineBlocks.getCustomBlockState(block);
        return state != null && state.owner().value() == CraftEngineBlocks.byId(Ids.key(id));
    }

    private void move(Location point) {
        if (!player.teleport(point)) throw new AssertionError("Cannot position probe player at " + point);
    }

    private ItemStack stack(String path) { return CraftEngineItems.byId(Ids.key(path)).buildBukkitItem().asQuantity(2); }
    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private int amount() { return held().getAmount(); }
    private boolean cooling(String path) { return player.hasCooldown(stack(path)); }
    private void next(int ticks, Runnable work) { tests.next(ticks, work); }
    private void check(boolean passed, String message) { tests.check(passed, message); }
}
