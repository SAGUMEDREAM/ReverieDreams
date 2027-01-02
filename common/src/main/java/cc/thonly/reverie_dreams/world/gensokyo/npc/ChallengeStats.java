package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import cc.thonly.reverie_dreams.item.weapon.LunarBulletDamageSource;
import cc.thonly.reverie_dreams.registry.content.RDDamageTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Per-round counters. Only the summary enters the existing challenge receipt. */
public final class ChallengeStats {
    public enum Action {
        DASH("dashes"), PRECISE("precise_dashes"), GRAZE("grazes"), BOMB("bombs");

        final String key;
        Action(String key) { this.key = key; }
    }

    enum Family {
        BULLET("bullet"), PIERCING("piercing"), LUNAR("lunar"),
        LASER("laser"), MELEE("melee"), OTHER("other");

        final String key;

        Family(String key) {
            this.key = key;
        }

        static Family of(DamageSource source) {
            if (source instanceof LunarBulletDamageSource) return LUNAR;
            if (source.getDirectEntity() instanceof DanmakuLaserEntity) return LASER;
            if (source.is(RDDamageTypes.DANMAKU_REAL)) return PIERCING;
            if (source.is(RDDamageTypes.DANMAKU_GENERIC)) return BULLET;
            if (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                    || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) return MELEE;
            return OTHER;
        }
    }

    private static final class Damage {
        int hits;
        double health, absorbed;
        final EnumMap<Family, Double> sources = new EnumMap<>(Family.class);

        void add(Family family, float hp, float shield) {
            hits++;
            health += hp;
            absorbed += shield;
            sources.merge(family, (double) hp + shield, Double::sum);
        }

        void write(Map<Identifier, Double> out, String prefix) {
            put(out, prefix, health + absorbed);
            put(out, prefix + "_health", health);
            put(out, prefix + "_absorbed", absorbed);
            put(out, prefix + "_hits", hits);
            sources.forEach((source, value) -> put(out, prefix + "/" + source.key, value));
        }
    }

    private static final class Interval {
        final long start;
        final Damage dealt = new Damage(), taken = new Damage();
        final int[] actions = new int[Action.values().length];

        Interval(long start) { this.start = start; }

        long end = Long.MAX_VALUE;
        int limit;
        double targetHealth;
        boolean spell, cleared, captured;
        int spawned, peak;
        Identifier card;

        long elapsed(long now) {
            return Math.max(0, Math.min(now, end) - start);
        }

        void write(Map<Identifier, Double> out, String prefix, long ticks) {
            if (limit > 0) {
                put(out, prefix + "limit_ticks", limit);
                put(out, prefix + "target_health", targetHealth);
                put(out, prefix + "spell", spell ? 1 : 0);
                put(out, prefix + "cleared", cleared ? 1 : 0);
                put(out, prefix + "required_dps", targetHealth * 20 / limit);
                put(out, prefix + "peak_projectiles", peak);
                put(out, prefix + "projectiles", spawned);
                put(out, prefix + "shots_per_second", spawned * 20.0 / Math.max(1, ticks));
                if (card != null) {
                    put(out, prefix + "card/" + card.getNamespace() + "/" + card.getPath(), 1);
                    put(out, prefix + "captured", captured ? 1 : 0);
                }
            }
            put(out, prefix + "combat_ticks", ticks);
            dealt.write(out, prefix + "damage_dealt");
            taken.write(out, prefix + "damage_taken");
            put(out, prefix + "dps", (dealt.health + dealt.absorbed) * 20 / Math.max(1, ticks));
            for (Action action : Action.values()) put(out, prefix + action.key, actions[action.ordinal()]);
        }
    }

    private final double maxHealth, armor, toughness, experience;
    private final List<Interval> phases = new ArrayList<>();
    private Interval fight;
    private final List<String> loadout = new ArrayList<>();
    private int duelTicks;
    private long duelNanos, peakNanos, serverNanos;
    private int samples, counters;
    void countered() { counters++; }

    void profile(long elapsed, long serverAverage) {
        duelTicks++;
        duelNanos += elapsed;
        peakNanos = Math.max(peakNanos, elapsed);
        if (serverAverage > 0) {
            serverNanos += serverAverage;
            samples++;
        }
    }

    private boolean woreArmor;
    private int initialLives;
    private boolean usedLife;

    private static int livesUsed(ServerPlayer player) {
        return player.getStats().getValue(Stats.ITEM_USED.get(
                RDItems.UPGRADED_HEALTH.asItem()));
    }

    void observeEquipment(ServerPlayer player) {
        if (!woreArmor) for (var slot : EquipmentSlot.values()) {
            if (slot.isArmor() && !player.getItemBySlot(slot).isEmpty()) woreArmor = true;
        }
        usedLife |= livesUsed(player) > initialLives;
    }

    ChallengeStats(ServerPlayer player) {
        this(player.getMaxHealth(), player.getArmorValue(), player.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
                player.experienceLevel);
        initialLives = livesUsed(player);
        observeEquipment(player);
        for (var slot : EquipmentSlot.values()) {
            var stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            loadout.add("gear/" + slot.getName() + "/" + id.getNamespace() + "/" + id.getPath());
        }
    }

    ChallengeStats(double maxHealth, double armor, double toughness, double experience) {
        this.maxHealth = maxHealth;
        this.armor = armor;
        this.toughness = toughness;
        this.experience = experience;
    }

    void startPhase(long now) {
        startPhase(now, 0, 0, false);
    }

    void startPhase(long now, int limit, double targetHealth, boolean spell) {
        if (fight == null) fight = new Interval(now);
        endPhase(now, false);
        var phase = new Interval(now);
        phase.limit = limit;
        phase.targetHealth = targetHealth;
        phase.spell = spell;
        phases.add(phase);
    }

    void reducePhaseTarget(float removed) {
        if (active()) phases.getLast().targetHealth -= removed;
    }

    void combatSample(Identifier card, int spawned, int peak) {
        if (!active()) return;
        var phase = phases.getLast();
        phase.card = card;
        phase.spawned = spawned;
        phase.peak = Math.max(phase.peak, peak);
    }

    void endPhase(long now, boolean cleared) {
        if (!active()) return;
        var current = phases.getLast();
        current.end = now;
        current.cleared = cleared;
        current.captured = cleared && current.spell && current.taken.hits == 0
                && current.actions[Action.BOMB.ordinal()] == 0;
    }

    private boolean active() {
        return !phases.isEmpty() && phases.getLast().end == Long.MAX_VALUE;
    }

    void damage(boolean outgoing, Family family, float health, float absorbed) {
        if (!active() || !Float.isFinite(health) || !Float.isFinite(absorbed)) return;
        health = Math.max(0, health);
        absorbed = Math.max(0, absorbed);
        if (health == 0 && absorbed == 0) return;
        var phase = phases.getLast();
        (outgoing ? fight.dealt : fight.taken).add(family, health, absorbed);
        (outgoing ? phase.dealt : phase.taken).add(family, health, absorbed);
    }

    int dashes() { return fight.actions[Action.DASH.ordinal()]; }

    void action(Action action) {
        if (!active()) return;
        fight.actions[action.ordinal()]++;
        phases.getLast().actions[action.ordinal()]++;
    }

    void write(Map<Identifier, Double> out, long now) {
        put(out, "start_max_health", maxHealth);
        for (var slot : loadout) put(out, slot, 1);
        if (duelTicks > 0) {
            put(out, "duel_avg_us", duelNanos / 1000.0 / duelTicks);
            put(out, "duel_peak_us", peakNanos / 1000.0);
        }
        if (samples > 0) put(out, "server_mspt", serverNanos / 1_000_000.0 / samples);
        put(out, "wore_armor", woreArmor ? 1 : 0);
        put(out, "used_life", usedLife ? 1 : 0);
        put(out, "start_armor", armor);
        put(out, "start_toughness", toughness);
        put(out, "start_experience_level", experience);
        if (counters > 0) put(out, "counters", counters);
        put(out, "phases_started", phases.size());
        long combatTicks = 0;
        int total = 0, peak = 0;
        for (int i = 0; i < phases.size(); i++) {
            var phase = phases.get(i);
            long ticks = phase.elapsed(now);
            phase.write(out, "phase/" + (i + 1) + "/", ticks);
            combatTicks += ticks;
            total += phase.spawned;
            peak = Math.max(peak, phase.peak);
        }
        (fight == null ? new Interval(now) : fight).write(out, "", combatTicks);
        put(out, "projectiles", total);
        put(out, "peak_projectiles", peak);
        put(out, "shots_per_second", total * 20.0 / Math.max(1, combatTicks));
        put(out, "transition_ticks", fight == null ? 0 : Math.max(0, now - fight.start - combatTicks));
    }

    private static void put(Map<Identifier, Double> out, String name, double value) {
        out.put(ReverieDreams.id(name), value);
    }
}
