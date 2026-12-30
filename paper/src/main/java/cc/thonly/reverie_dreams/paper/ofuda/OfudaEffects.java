package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.Tag;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class OfudaEffects {
    private static final NamespacedKey SEALED = Ids.namespacedKey("sealed_until");
    private static final NamespacedKey RESISTANCE = Ids.namespacedKey("seal_resistance_until");
    private static final NamespacedKey DISORDER = Ids.namespacedKey("mental_disorder_until");
    private static final NamespacedKey TYPE = Ids.namespacedKey("entity_type");
    private static final NamespacedKey BOSSES = new NamespacedKey("c", "bosses");
    private static final List<PotionEffectType> PURIFIABLE = List.of(PotionEffectType.POISON,
            PotionEffectType.WITHER, PotionEffectType.SLOWNESS, PotionEffectType.WEAKNESS,
            PotionEffectType.BLINDNESS, PotionEffectType.DARKNESS, PotionEffectType.NAUSEA);
    private static final Set<String> SPIRITS = spirits();

    private static Set<String> spirits() {
        var result = new HashSet<String>();
        for (String tag : List.of("yokai", "yousei")) {
            var stream = OfudaEffects.class.getResourceAsStream("/migration/data/reverie_dreams/tags/entity_type/" + tag + ".json");
            if (stream == null) throw new IllegalStateException("Missing entity tag " + tag);
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                for (var entry : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values")) {
                    String id = entry.isJsonPrimitive() ? entry.getAsString() : entry.getAsJsonObject().get("id").getAsString();
                    if ("#reverie_dreams:yousei".equals(id)) continue;
                    if (NamespacedKey.fromString(id) == null) throw new IllegalStateException("Unknown ofuda entity reference " + id);
                    result.add(id);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return Set.copyOf(result);
    }

    static boolean boss(LivingEntity entity) {
        if (entity.getType() == EntityType.WITHER || entity.getType() == EntityType.ENDER_DRAGON) return true;
        var bosses = Bukkit.getTag(Tag.REGISTRY_ENTITY_TYPES, BOSSES, EntityType.class);
        return bosses != null && bosses.isTagged(entity.getType());
    }

    static boolean allied(LivingEntity first, LivingEntity second) {
        if (first == null || second == null) return false;
        if (first == second) return true;
        var teams = Bukkit.getScoreboardManager().getMainScoreboard();
        var team = teams.getEntityTeam(first);
        return team != null && team.equals(teams.getEntityTeam(second));
    }

    static boolean canPurify(Player player, LivingEntity target) {
        return allied(player, target) || target instanceof Tameable pet && player.equals(pet.getOwner())
                || target instanceof Player && !player.getWorld().getPVP();
    }

    static boolean supernatural(LivingEntity entity) {
        if (Tag.ENTITY_TYPES_UNDEAD.isTagged(entity.getType())) return true;
        var type = entity.getPersistentDataContainer().get(TYPE, PersistentDataType.STRING);
        return type != null && SPIRITS.contains(type);
    }

    private static boolean eligible(LivingEntity target) {
        return target != null && target.isValid() && !target.isDead() && !target.isInvulnerable()
                && !(target instanceof Player) && !(target instanceof Tameable tame && tame.isTamed())
                && !ReverieDreamsPlugin.getMod().getNPC().service().isNPC(target);
    }

    static boolean hostile(LivingEntity target, LivingEntity source) {
        return eligible(target) && (target instanceof Enemy || supernatural(target)) && !allied(target, source);
    }

    static boolean purify(LivingEntity target) {
        boolean changed = false;
        for (var type : PURIFIABLE) {
            if (!target.hasPotionEffect(type)) continue;
            target.removePotionEffect(type);
            changed |= !target.hasPotionEffect(type);
        }
        if (active(target, DISORDER)) {
            target.getPersistentDataContainer().remove(DISORDER);
            changed = true;
        }
        return changed;
    }

    static boolean add(LivingEntity target, PotionEffectType type, int duration, int level) {
        var old = target.getPotionEffect(type);
        if (old != null && (old.getAmplifier() > level || old.getAmplifier() == level
                && (old.isInfinite() || old.getDuration() >= duration))) return false;
        return target.addPotionEffect(new PotionEffect(type, duration, level));
    }

    private static boolean active(LivingEntity target, NamespacedKey key) {
        var data = target.getPersistentDataContainer();
        var until = data.get(key, PersistentDataType.LONG);
        if (until == null) return false;
        if (until > target.getWorld().getGameTime()) return true;
        data.remove(key);
        return false;
    }

    static boolean sealed(LivingEntity target) { return active(target, SEALED); }
    static void release(LivingEntity target) { target.getPersistentDataContainer().remove(SEALED); }

    static boolean seal(LivingEntity target, LivingEntity owner) {
        if (!hostile(target, owner) || active(target, RESISTANCE)) return false;
        var data = target.getPersistentDataContainer();
        long time = target.getWorld().getGameTime();
        if (boss(target)) {
            if (!add(target, PotionEffectType.SLOWNESS, 20, 0)) return false;
        } else {
            data.set(SEALED, PersistentDataType.LONG, time + 60);
            if (target instanceof Mob mob) mob.getPathfinder().stopPathfinding();
            target.setVelocity(new Vector());
        }
        data.set(RESISTANCE, PersistentDataType.LONG, time + 200);
        target.getWorld().spawnParticle(Particle.ENCHANT, target.getLocation().add(0, target.getHeight() / 2, 0),
                16, .3, .5, .3, .02);
        return true;
    }

    static boolean exorcise(LivingEntity target, LivingEntity owner, boolean direct) {
        if (!eligible(target) || !supernatural(target)) return false;
        var source = owner == null ? DamageSource.builder(DamageType.MAGIC)
                : DamageSource.builder(DamageType.INDIRECT_MAGIC).withCausingEntity(owner).withDirectEntity(owner);
        target.damage(direct ? 11 : 7.5, source.build());
        if (target.isDead()) return true;
        if (!boss(target)) {
            add(target, PotionEffectType.WEAKNESS, direct ? 160 : 80, 1);
            add(target, PotionEffectType.SLOWNESS, direct ? 160 : 80, 1);
        }
        add(target, PotionEffectType.GLOWING, direct ? 300 : 120, 0);
        var middle = target.getLocation().add(0, target.getHeight() / 2, 0);
        var world = target.getWorld();
        world.spawnParticle(Particle.ENCHANT, middle, 24, .45, .55, .45, .05);
        world.spawnParticle(Particle.ELECTRIC_SPARK, middle, 8, .3, .35, .3, .02);
        world.playSound(target.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, .9f, 1.45f);
        return true;
    }

    private OfudaEffects() {}
}
