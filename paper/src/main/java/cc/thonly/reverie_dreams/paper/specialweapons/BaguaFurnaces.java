package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.Status;
import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.UseResult;

/** Normal use fires once. Sneak is sampled at the start, not at the end of the 40-tick charge. */
final class BaguaFurnaces implements Listener {
    static final String ID = Ids.MOD_ID + ":bagua_furnace";
    private static final UseResult REFUSED = new UseResult(Status.REFUSED, 0, true);
    private final Map<UUID, DeployedFurnace> active = new HashMap<>();
    private final Map<UUID, EquipmentSlot> charging = new HashMap<>();

    private static boolean usable(Player player, ItemStack stack) {
        return player.isOnline() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR
                && ID.equals(SpecialWeaponsModule.id(stack)) && !WeaponMaintenance.disabled(stack);
    }

    UseResult use(Player player, EquipmentSlot hand) {
        var held = player.getInventory().getItem(hand);
        if (player.hasCooldown(held)) return new UseResult(Status.COOLDOWN, 0, true);
        if (player.hasActiveItem() || !usable(player, held)) return REFUSED;
        if (player.isSneaking()) {
            player.startUsingItem(hand);
            if (!player.hasActiveItem() || player.getActiveItemHand() != hand) return REFUSED;
            charging.put(player.getUniqueId(), hand);
            return new UseResult(Status.CAST, 0, false);
        }
        var owner = ((CraftPlayer) player).getHandle();
        var shot = new PaperBaguaFireball(owner.level(), owner);
        shot.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0, 1.5f, 1);
        if (!owner.level().addFreshEntity(shot)) return REFUSED;
        cast(player, hand, held, false);
        return new UseResult(Status.CAST, 1, false);
    }

    private static void cast(Player player, EquipmentSlot hand, ItemStack held, boolean deploy) {
        var world = player.getWorld();
        double spread = deploy ? .35 : .12;
        world.spawnParticle(Particle.FLAME, player.getEyeLocation(), deploy ? 20 : 8,
                spread, spread, spread, deploy ? .03 : .02);
        world.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, deploy ? .8f : .6f, 1);
        player.setCooldown(held, deploy ? 800 : 20);
        WeaponMaintenance.hurt(player, hand, deploy ? 10 : 1);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void finish(PlayerItemConsumeEvent event) {
        if (!ID.equals(SpecialWeaponsModule.id(event.getItem()))) return;
        event.setCancelled(true);
        var player = event.getPlayer();
        var hand = event.getHand();
        var held = player.getInventory().getItem(hand);
        if (charging.remove(player.getUniqueId()) != hand || !usable(player, held)
                || !held.equals(event.getItem()) || player.hasCooldown(held)) return;
        var owner = ((CraftPlayer) player).getHandle();
        var model = SpecialWeaponsModule.service().create(ID);
        if (model == null) return;
        var display = DeployedFurnace.place(owner.level(), owner, model);
        if (!display.isValid()) return;
        track(display);
        cast(player, hand, held, true);
    }

    @EventHandler
    public void tick(ServerTickEndEvent event) {
        // A consumable carrier can also start through vanilla item use, without a CE callback.
        charging.entrySet().removeIf(entry -> {
            var player = Bukkit.getPlayer(entry.getKey());
            return player == null || !player.hasActiveItem() || player.getActiveItemHand() != entry.getValue()
                    || !usable(player, player.getActiveItem());
        });
        for (var player : Bukkit.getOnlinePlayers()) {
            if (!player.hasActiveItem() || charging.containsKey(player.getUniqueId())) continue;
            var held = player.getActiveItem();
            if (!ID.equals(SpecialWeaponsModule.id(held))) continue;
            if (player.getActiveItemUsedTime() <= 1 && player.isSneaking() && usable(player, held)
                    && !player.hasCooldown(held)) charging.put(player.getUniqueId(), player.getActiveItemHand());
            else player.clearActiveItem();
        }
        // Damage and display callbacks can unload entities while this iteration is in progress.
        if (active.isEmpty()) return;
        for (var entry : List.copyOf(active.entrySet())) {
            if (!entry.getValue().tick() && active.remove(entry.getKey(), entry.getValue())) entry.getValue().clear();
        }
    }

    void restore() {
        for (var world : Bukkit.getWorlds()) world.getEntitiesByClass(ItemDisplay.class).forEach(this::track);
    }

    private void track(ItemDisplay display) {
        active.computeIfAbsent(display.getUniqueId(), ignored -> DeployedFurnace.restore(display));
    }

    @EventHandler
    public void load(EntitiesLoadEvent event) {
        for (var entity : event.getEntities()) if (entity instanceof ItemDisplay display) track(display);
    }

    @EventHandler
    public void unload(EntitiesUnloadEvent event) {
        for (var entity : event.getEntities()) {
            if (!(entity instanceof ItemDisplay)) continue;
            var furnace = active.remove(entity.getUniqueId());
            if (furnace != null) furnace.clear();
        }
    }

    void disable() {
        active.values().forEach(DeployedFurnace::clear);
        active.clear();
        charging.clear();
    }
}
