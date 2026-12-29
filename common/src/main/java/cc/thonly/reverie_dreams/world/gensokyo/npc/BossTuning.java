package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.SpellTiming;

import java.util.ArrayList;

/** Field challenges allocate health by encounter length and share the practice duel's spell deadlines. */
record BossTuning(double sustainedDps, int minimumSeconds, int rangeSeconds,
                  double normalSpeed, float normalDamage, float damageCeiling, int reactionTicks) {
    static int partyHealth(int solo, int fighters) {
        if (fighters < 1) throw new IllegalArgumentException("Empty party");
        return Math.round(solo * Math.min(3f, 1f + .8f * (fighters - 1)));
    }

    static BossTuning forTier(BossPlan.Difficulty tier) {
        return switch (tier) {
            case EASY -> new BossTuning(2.5, 52, 28, .88, .68f, 2.5f, 7);
            case NORMAL -> new BossTuning(3.5, 94, 44, 1, .90f, 3.5f, 6);
            case HARD -> new BossTuning(4.5, 129, 58, 1.03, 1f, 4.5f, 5);
            case LUNATIC -> new BossTuning(5.5, 184, 77, 1.06, 1.12f, 5.5f, 4);
        };
    }

    int targetSeconds(BossSignature signature) {
        double rank = Math.clamp((signature.vitality() - 26) / 54.0, 0, 1);
        return minimumSeconds + (int) Math.round(rangeSeconds * rank);
    }

    static BossPlan field(BossRoster.Entry entry, BossPlan.Difficulty difficulty) {
        var base = BossPlan.build(entry, difficulty);
        var rules = forTier(difficulty);
        var signature = base.signature();
        int n = base.bars().size();
        double active = Math.max(n * (5.0 + difficulty.ordinal()),
                rules.targetSeconds(signature) - (n - 1) * difficulty.pause / 20.0);
        // Heavier volleys already constrain movement. Leave extra time to dodge on those stages.
        double breathing = Math.clamp((signature.lanes() - 4) * .02 + (40 - entry.cadence()) * .004, 0, .16);
        double[] seconds = new double[n];
        double remaining = active;
        int weight = 0;
        for (int i = 0; i < n; i++) {
            var bar = base.bars().get(i);
            if (bar.spell()) {
                // Extending a spell deadline must not take health from the preceding normal.
                double nativeSeconds = SpellTiming.framesToTicks(bar.card().originalFrames()) / 20.0;
                seconds[i] = Math.min(nativeSeconds * (.74 - breathing * .5),
                        active * (bar.enhanced() ? 1.2 : 1.08) / n);
                remaining -= seconds[i];
            } else weight += bar.hp();
        }
        var bars = new ArrayList<BossPlan.Bar>();
        for (int i = 0; i < n; i++) {
            var bar = base.bars().get(i);
            if (!bar.spell()) seconds[i] = remaining * bar.hp() / weight;
            // Long decks used to divide the opener down to a few seconds of sustained fire.
            double minimum = 7 + difficulty.ordinal() + (bar.spell() ? 2 : 0) + (bar.enhanced() ? 1 : 0);
            double window = Math.max(minimum, Math.min(seconds[i], 48 + 14 * difficulty.ordinal()) * BossPlan.HEALTH_SCALE);
            int health = Math.clamp((int) Math.round(window * rules.sustainedDps), 1, 1024);
            int ticks = bar.spell() ? bar.ticks() : Math.max(BossPlan.MIN_NORMAL_TICKS,
                    (int) Math.ceil(window * (1.75 + breathing) * 20));
            int cadence = Math.max(27, (int) Math.round(bar.cadence() * (1 + breathing)));
            bars.add(new BossPlan.Bar(bar.spell(), bar.card(), ticks, health, cadence, bar.enhanced()));
        }
        return new BossPlan(entry, difficulty, signature, bars, true);
    }

    float damage(float original) {
        return Math.min(damageCeiling, original * normalDamage);
    }

    // Project a repeating firing window, not an all-hits DPS check. The countdown continues
    // during evasive movement. Each phase begins with a fresh firing window after the pause.
    record Loadout(String name, double dps, int firing, int evading, double accuracy) {
        Loadout {
            if (!Double.isFinite(dps) || dps <= 0 || firing <= 0 || evading < 0 ||
                    !Double.isFinite(accuracy) || accuracy <= 0 || accuracy > 1) throw new IllegalArgumentException();
        }
        int ticks(BossPlan.Bar phase) {
            int aim = phase.killTicks(dps * accuracy);
            return aim + (aim - 1) / firing * evading;
        }
    }

    record Projection(int ticks, int timeoutBar, int closestMargin) {}

    static Projection project(BossPlan plan, Loadout gear) {
        int elapsed = 0, margin = Integer.MAX_VALUE, firstTimeout = 0;
        for (int i = 0; i < plan.bars().size(); i++) {
            if (i > 0) elapsed += plan.difficulty().pause;
            var phase = plan.bars().get(i);
            int ticks = gear.ticks(phase);
            elapsed += Math.min(ticks, phase.ticks());
            margin = Math.min(margin, phase.ticks() - ticks);
            if (ticks > phase.ticks() && firstTimeout == 0) firstTimeout = i + 1;
        }
        return new Projection(elapsed, firstTimeout, margin);
    }
}
