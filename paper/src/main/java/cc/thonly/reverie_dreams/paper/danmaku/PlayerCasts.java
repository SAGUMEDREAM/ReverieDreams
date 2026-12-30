package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectory.Shot;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectory.Volley;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A caster owns at most one pending burst and one armed seed. All callbacks run in the service tick. */
final class PlayerCasts {
    private final DanmakuService service;
    private final Map<UUID, Pending> pending = new HashMap<>();
    private final Map<UUID, UUID> seeds = new HashMap<>();

    PlayerCasts(DanmakuService service) { this.service = service; }

    private static final class Pending {
        final World world;
        final EquipmentSlot hand;
        final ItemStack ammo;
        final Volley volley;
        final PlayerTrajectoryType type;
        final long start;
        ItemStack expected;
        int next = 1;

        Pending(World world, EquipmentSlot hand, ItemStack ammo, Volley volley, PlayerTrajectoryType type) {
            this.world = world;
            this.hand = hand;
            this.ammo = ammo.asOne();
            this.volley = volley;
            this.type = type;
            this.start = world.getGameTime();
        }
    }

    List<UUID> launch(LivingEntity owner, EquipmentSlot hand, ItemStack ammo, Location source, float pitch, float yaw,
                      PlayerTrajectoryType type, DanmakuRules.Properties properties, int cooldown) {
        var ranks = service.rules().upgrades(ammo);
        Volley volley = PlayerTrajectory.plan(type, pitch, yaw, properties.actualSpeed(), properties.damage(),
                properties.count(), ranks, cooldown);
        var ids = round(owner, source, ammo, type, volley.rounds().getFirst());
        if (owner != null && volley.rounds().size() > 1) {
            pending.put(owner.getUniqueId(), new Pending(source.getWorld(), hand, ammo, volley, type));
        }
        if (owner != null && type == PlayerTrajectoryType.PROXIMITY_SEED && !ids.isEmpty()) {
            UUID old = seeds.put(owner.getUniqueId(), ids.getFirst());
            if (old != null) service.cancel(old);
        }
        return ids;
    }

    private List<UUID> round(LivingEntity owner, Location source, ItemStack ammo, PlayerTrajectoryType type,
                             List<Shot> shots) {
        List<UUID> ids = new ArrayList<>();
        var properties = service.rules().properties(ammo);
        try {
            for (var shot : shots) {
                V offset = shot.offset();
                Location start = source.clone().add(offset.x(), offset.y(), offset.z());
                if (!TrajectoryAim.clear(source, start.toVector())) continue;
                var flight = new PlayerFlight(type, shot.frame(), false);
                if (type == PlayerTrajectoryType.SHORT_GUIDANCE) flight.acquire(service, owner, start);
                UUID id = service.spawnPlayerShot(owner, ammo, start, properties.withDamage(shot.damage()), shot.velocity(), flight);
                if (id != null) ids.add(id);
            }
        } catch (RuntimeException failure) {
            ids.forEach(service::cancel);
            throw failure;
        }
        return List.copyOf(ids);
    }

    /** Paper replaces the stack during wear. Compare against the exact post-wear hand, never just the material. */
    void afterWear(Player player, EquipmentSlot hand) {
        var cast = pending.get(player.getUniqueId());
        if (cast != null && cast.hand == hand && cast.start == cast.world.getGameTime())
            cast.expected = player.getInventory().getItem(hand).clone();
    }

    void tick() {
        for (var id : List.copyOf(pending.keySet())) {
            var cast = pending.get(id);
            if (cast == null) continue;
            if (!(Bukkit.getEntity(id) instanceof LivingEntity owner) || owner.isDead() || !owner.isValid()
                    || owner.getWorld() != cast.world || (cast.hand != null && (!(owner instanceof Player player)
                    || cast.expected == null || cast.expected.isEmpty()
                    || !cast.expected.equals(player.getInventory().getItem(cast.hand))))) {
                pending.remove(id);
                continue;
            }
            if (cast.world.getGameTime() - cast.start < (long) cast.next * cast.volley.interval()) continue;
            var shots = cast.volley.rounds().get(cast.next++);
            if (cast.next == cast.volley.rounds().size()) pending.remove(id);
            round(owner, TrajectoryAim.body(owner), cast.ammo, cast.type, shots);
        }
    }

    void forget(UUID owner, UUID shot) { if (owner != null) seeds.remove(owner, shot); }
    void cancel(UUID owner) { pending.remove(owner); }
    void clear() { pending.clear(); seeds.clear(); }
}
