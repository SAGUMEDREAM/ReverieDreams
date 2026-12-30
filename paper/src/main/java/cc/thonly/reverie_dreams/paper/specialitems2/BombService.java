package cc.thonly.reverie_dreams.paper.specialitems2;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuTargets;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Server-side BombItem, with the same ownership rules as the flash and a single capped point drop. */
public final class BombService implements Listener {
    private static final int MAX_FRAGMENTS = 48;
    private static final int MAX_POINTS = 24;
    private static final String BOMB = Ids.MOD_ID + ":bomb";
    private final Set<UUID> inFlight = new HashSet<>();
    private final BombWaves waves = new BombWaves();

    public record Result(int cancelledBullets, int pointItems) {}

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onUse(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick() || event.getHand() == null || !event.hasItem()
                || event.useItemInHand() == Event.Result.DENY || !isBomb(event.getItem())) return;
        var player = event.getPlayer();
        var block = event.getClickedBlock();
        if (block != null && block.getType().isInteractable() && !player.isSneaking()
                && event.useInteractedBlock() != Event.Result.DENY) return;
        event.setCancelled(true);
        if (event.getItem().equals(player.getInventory().getItem(event.getHand()))) use(player, event.getHand());
    }

    public Result use(Player player, EquipmentSlot hand) {
        SpecialItemsExpansion.thread();
        if (hand != EquipmentSlot.HAND && hand != EquipmentSlot.OFF_HAND) return null;
        return consume(player, hand == EquipmentSlot.OFF_HAND ? 40 : player.getInventory().getHeldItemSlot());
    }

    /** Common quickRelease checks offhand before all 36 non-equipment slots. */
    public boolean quickRelease(Player player) {
        SpecialItemsExpansion.thread();
        if (consume(player, 40) != null) return true;
        for (int slot = 0; slot < 36; slot++) if (consume(player, slot) != null) return true;
        return false;
    }

    private static boolean isBomb(ItemStack stack) {
        return stack != null && !stack.isEmpty() && BOMB.equals(SpecialItemsExpansion.id(stack));
    }

    private Result consume(Player player, int slot) {
        var inventory = player.getInventory();
        var stack = inventory.getItem(slot);
        if (!player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR
                || !isBomb(stack) || player.hasCooldown(stack) || !inFlight.add(player.getUniqueId())) return null;
        try {
            player.setCooldown(stack, 40);
            if (player.getGameMode() != GameMode.CREATIVE)
                inventory.setItem(slot, stack.getAmount() == 1 ? null : stack.asQuantity(stack.getAmount() - 1));
            return release(player);
        } finally {
            inFlight.remove(player.getUniqueId());
        }
    }

    public List<DanmakuService.BulletSnapshot> targets(Entity actor) {
        SpecialItemsExpansion.thread();
        return DanmakuModule.service().nearby(actor.getWorld(), actor.getBoundingBox().expand(20)).stream()
                .filter(shot -> DanmakuTargets.hostile(actor, shot.owner())).toList();
    }

    public Result apply(Entity actor) {
        SpecialItemsExpansion.thread();
        if (!inFlight.add(actor.getUniqueId())) return new Result(0, 0);
        try {
            return release(actor);
        } finally {
            inFlight.remove(actor.getUniqueId());
        }
    }

    private Result release(Entity actor) {
        if (actor instanceof Player player) DanmakuModule.service().combat().usedBomb(player);
        var center = actor.getLocation();
        var world = center.getWorld();
        world.playSound(center.clone().add(0, actor instanceof Player p ? p.getEyeHeight() : 0, 0),
                Ids.MOD_ID + ":spell_card", SoundCategory.PLAYERS, 1, 1);
        var shots = DanmakuModule.service();
        var removed = new ArrayList<Location>();
        for (var target : targets(actor)) {
            if (shots.dispel(target.id(), actor.getUniqueId(), ignored -> true)) removed.add(target.position());
        }
        int count = Math.min(removed.size(), MAX_FRAGMENTS);
        var fragments = new ArrayList<Location>(count);
        for (int i = 0; i < count; i++) fragments.add(removed.get(i * removed.size() / count));
        waves.show(center, fragments);
        int reward = Math.min(MAX_POINTS, removed.size());
        if (reward > 0) {
            var point = Objects.requireNonNull(CraftEngineItems.byId(Ids.MOD_ID + ":point"), "Missing point item");
            var stack = point.buildBukkitItem().asQuantity(reward);
            world.dropItem(center, stack);
        }
        return new Result(removed.size(), reward);
    }

    void tick() { waves.tick(); }
    void clear() { waves.clear(); inFlight.clear(); }
}
