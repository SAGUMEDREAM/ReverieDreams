package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.SpellTiming;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Compiled once per attempt. The inspector and the combat loop consume the same immutable bars. */
record BossPlan(BossRoster.Entry entry, Difficulty difficulty, BossSignature signature, List<Bar> bars, boolean stage) {
    static final double HEALTH_SCALE = 1.35;
    static final int MIN_NORMAL_TICKS = 32 * 20;

    enum Difficulty {
        EASY("easy", .78, 1.25, .82, .82, 32, 1080, -1),
        NORMAL("normal", 1, 1, 1, 1, 24, 900, 0),
        HARD("hard", 1.18, .90, 1.08, 1.10, 20, 840, 1),
        LUNATIC("lunatic", 1.38, .80, 1.17, 1.22, 16, 780, 2);

        final String id;
        final double health, period, speed, movement;
        final int pause, normalTicks, spread;

        Difficulty(String id, double health, double period, double speed, double movement, int pause, int normalTicks, int spread) {
            this.id = id;
            this.health = health;
            this.period = period;
            this.speed = speed;
            this.movement = movement;
            this.pause = pause;
            this.normalTicks = normalTicks;
            this.spread = spread;
        }

        static Difficulty fromWorld(net.minecraft.world.Difficulty world) {
            return switch (world) {
                case PEACEFUL -> EASY;
                case EASY -> NORMAL;
                case NORMAL -> HARD;
                case HARD -> LUNATIC;
            };
        }

        static Optional<Difficulty> parse(String id) {
            return Arrays.stream(values()).filter(d -> d.id.equals(id)).findFirst();
        }
    }

    record Bar(boolean spell, TouhouSpell card, int ticks, int hp, int cadence, boolean enhanced) {
        Bar {
            if (ticks < 1 || hp < 1 || hp > 1024 || cadence < 26) throw new IllegalArgumentException("Invalid bar");
            Objects.requireNonNull(card);
        }
        int openingTicks() { return Math.min(ticks / 3, spell ? 48 : 32); }
        double requiredDps() { return hp * 20.0 / ticks; }
        int killTicks(double dps) {
            if (!Double.isFinite(dps) || dps <= 0) throw new IllegalArgumentException("Expected positive finite DPS");
            return Math.max(openingTicks(), (int) Math.ceil(hp * 20.0 / dps));
        }
    }

    BossPlan {
        bars = List.copyOf(bars);
        if (bars.isEmpty()) throw new IllegalArgumentException("Invalid phase count");
    }

    static BossPlan build(BossRoster.Entry entry, Difficulty difficulty) {
        var signature = entry.signature();
        var cards = entry.deck().forDifficulty(difficulty);
        var bars = new ArrayList<Bar>();
        double health = difficulty.health * HEALTH_SCALE;
        for (int stage = 0; stage < cards.size(); stage++) {
            var card = cards.get(stage);
            // The extra dodge time belongs to the duel. Keep HP tied to the authored duration.
            int nativeTicks = SpellTiming.framesToTicks(card.originalFrames());
            int spellTicks = Math.max(40 * 20, nativeTicks + Math.min(nativeTicks / 2, 30 * 20));
            int cadence = Math.max(26, (int) Math.round((entry.cadence() - Math.min(10, stage * 3)) * difficulty.period));
            // Scale with progress, not the absolute number of catalog entries.
            double progress = stage / (double) Math.max(1, cards.size() - 1);
            double budget = signature.vitality() * health * (1 + progress * .32);
            int normal = (int) Math.round(budget * .70);
            double spellSeconds = nativeTicks / 20.0;
            int spell = (int) Math.round(Math.min(budget * (.65 + Math.min(spellSeconds, 90) / 80),
                    spellSeconds * (2.1 + signature.vitality() / 50.0) * health));
            bars.add(new Bar(false, card, difficulty.normalTicks, Math.max(8, normal), cadence, stage > 0));
            bars.add(new Bar(true, card, spellTicks, Math.max(1, spell), cadence, stage > 0));
        }
        // Rebirth is a visible, finite final bar. It never silently refills a bar mid-hit.
        if (signature.technique() == BossSignature.Technique.PHOENIX) {
            bars.add(new Bar(false, cards.getLast(), MIN_NORMAL_TICKS, (int) Math.round(signature.vitality() * .40 * health),
                    Math.max(26, (int) (entry.cadence() * difficulty.period) - 6), true));
        }
        return new BossPlan(entry, difficulty, signature, bars, false);
    }

    int totalHp() { return bars.stream().mapToInt(Bar::hp).sum(); }
    double requiredDps() { return bars.stream().mapToDouble(Bar::requiredDps).max().orElseThrow(); }
    int simulatedTicks(double dps) {
        return bars.stream().mapToInt(bar -> Math.min(bar.ticks(), bar.killTicks(dps))).sum()
                + (bars.size() - 1) * difficulty.pause;
    }

    ResidentDefinition.Trial trial(Optional<Identifier> arena) {
        // Trial is the legacy recovery descriptor (20..1200 ticks). The duel uses Bar.ticks
        // for every real deadline, including field exchanges longer than the legacy cap.
        return new ResidentDefinition.Trial(bars.getFirst().card().id(), difficulty.normalTicks, entry.trial().challenge(),
                difficulty.id, true, arena, bars.getFirst().hp());
    }
}
