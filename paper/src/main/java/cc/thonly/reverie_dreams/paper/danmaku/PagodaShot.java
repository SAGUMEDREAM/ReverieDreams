package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.GameRules;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/** All five direct shots, or all seven pulses of a field, share one chance per victim. */
final class PagodaShot implements ShotEffect {
    private final UUID cast;
    private final boolean direct;
    private final Set<UUID> rolled = new HashSet<>();

    PagodaShot(boolean direct) { this(UUID.randomUUID(), direct); }

    private PagodaShot(UUID cast, boolean direct) {
        this.cast = cast;
        this.direct = direct;
    }

    @Override public void hit(LivingEntity target) {
        target.setFireTicks(Math.max(target.getFireTicks(), direct ? 80 : 60));
        var world = target.getWorld();
        if (!roll(target.getUniqueId(), target instanceof Enemy,
                Boolean.TRUE.equals(world.getGameRuleValue(GameRules.MOB_DROPS)), ThreadLocalRandom.current())) return;
        var coin = Objects.requireNonNull(CraftEngineItems.byId(Ids.MOD_ID + ":copper_coin")).buildBukkitItem();
        world.dropItem(target.getLocation().add(0, target.getHeight() * .5, 0), coin, item -> item.setPickupDelay(10));
    }

    boolean roll(UUID victim, boolean enemy, boolean drops, RandomGenerator random) {
        return rolled.add(victim) && enemy && drops && random.nextFloat() < (direct ? .15f : .06f);
    }

    @Override public void save(JsonObject state) {
        state.addProperty("pagoda_cast", cast.toString());
        state.addProperty("direct", direct);
        var ids = new JsonArray();
        rolled.stream().sorted().forEach(id -> ids.add(id.toString()));
        state.add("rolled", ids);
    }

    static PagodaShot restore(JsonObject state, Collection<DanmakuService.Bullet> active) {
        var id = UUID.fromString(state.get("pagoda_cast").getAsString());
        var group = new PagodaShot(id, state.get("direct").getAsBoolean());
        var ids = state.getAsJsonArray("rolled");
        int limit = group.direct ? 5 : 21;
        if (ids.size() > limit) throw new IllegalArgumentException("Invalid pagoda hit count");
        for (var victim : ids) group.rolled.add(UUID.fromString(victim.getAsString()));
        for (var bullet : active) {
            if (bullet.effect instanceof PagodaShot other && id.equals(other.cast)) {
                group.rolled.addAll(other.rolled);
                if (group.direct != other.direct || group.rolled.size() > limit)
                    throw new IllegalArgumentException("Inconsistent pagoda group");
                other.rolled.addAll(group.rolled);
                return other;
            }
        }
        return group;
    }
}
