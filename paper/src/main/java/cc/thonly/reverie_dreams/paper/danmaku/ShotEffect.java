package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.ofuda.OfudaModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonObject;
import org.bukkit.Tag;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-projectile effects can share hit accounting across one cast. */
public sealed interface ShotEffect permits ShotEffect.Basic, ShotEffect.Volley, PagodaShot {
    enum Basic implements ShotEffect { ORDINARY, FOCUSED, IGNITE }

    static ShotEffect pagoda(boolean direct) { return new PagodaShot(direct); }
    static ShotEffect knives() { return new Volley(UUID.randomUUID(), true); }
    static ShotEffect sunflower() { return new Volley(UUID.randomUUID(), false); }

    default boolean accepts(LivingEntity target) { return true; }

    default float damage(float base, LivingEntity target, boolean playerShot, String visual) {
        if (this == Basic.FOCUSED && OfudaModule.isBoss(target)) return base * 1.15f;
        if (playerShot && target instanceof Player && visual.equals(Ids.MOD_ID + ":lunar_bullet_sniper"))
            return base * .65f;
        return base;
    }

    /** The common hit callback only runs on a positive health or absorption loss. */
    default void hit(LivingEntity target) {
        if (this == Basic.IGNITE) target.setFireTicks(Math.max(target.getFireTicks(), 60));
    }

    default void save(JsonObject state) {
        if (this instanceof Basic basic && basic != Basic.ORDINARY) state.addProperty("effect", basic.name());
    }

    final class Volley implements ShotEffect {
        private final UUID volley;
        private final boolean knives;
        private final int limit;
        private final Map<UUID, Integer> hits = new HashMap<>();

        private Volley(UUID volley, boolean knives) {
            this.volley = volley;
            this.knives = knives;
            this.limit = knives ? 2 : 3;
        }

        @Override public boolean accepts(LivingEntity target) {
            return hits.getOrDefault(target.getUniqueId(), 0) < limit;
        }

        @Override public void hit(LivingEntity target) {
            hits.merge(target.getUniqueId(), 1, Integer::sum);
            if (!knives || target.isDead() || !Tag.ENTITY_TYPES_UNDEAD.isTagged(target.getType())) return;
            // EntityHelper.hurt applies a separate magic hit without consuming the ordinary immunity window.
            int ticks = target.getNoDamageTicks();
            double previous = target.getLastDamage();
            try {
                target.setNoDamageTicks(0);
                target.damage(2, DamageSource.builder(DamageType.MAGIC).build());
            } finally {
                target.setLastDamage(previous);
                target.setNoDamageTicks(ticks);
            }
        }

        @Override public void save(JsonObject state) {
            state.addProperty(knives ? "knife_volley" : "sunflower_volley", volley.toString());
            if (hits.isEmpty()) return;
            var counts = new JsonObject();
            hits.forEach((target, count) -> counts.addProperty(target.toString(), count));
            state.add(knives ? "knife_hits" : "sunflower_hits", counts);
        }
    }

    static ShotEffect restore(JsonObject state, Collection<DanmakuService.Bullet> active) {
        if (state.has("pagoda_cast")) return PagodaShot.restore(state, active);
        boolean knives = state.has("knife_volley");
        if (!knives && !state.has("sunflower_volley"))
            return state.has("effect") ? Basic.valueOf(state.get("effect").getAsString()) : Basic.ORDINARY;
        var id = UUID.fromString(state.get(knives ? "knife_volley" : "sunflower_volley").getAsString());
        var group = new Volley(id, knives);
        String key = knives ? "knife_hits" : "sunflower_hits";
        if (state.has(key)) {
            var counts = state.getAsJsonObject(key);
            if (counts.size() > 5) throw new IllegalArgumentException("Invalid volley size");
            for (var entry : counts.entrySet()) {
                int count = entry.getValue().getAsInt();
                if (count < 1 || count > group.limit) throw new IllegalArgumentException("Invalid volley hit count");
                group.hits.put(UUID.fromString(entry.getKey()), count);
            }
        }
        // Merge reloaded siblings without a global registry retaining finished casts or entity references.
        for (var bullet : active) {
            if (bullet.effect instanceof Volley other && knives == other.knives && id.equals(other.volley)) {
                group.hits.forEach((target, count) -> other.hits.merge(target, count, Math::max));
                return other;
            }
        }
        return group;
    }
}
