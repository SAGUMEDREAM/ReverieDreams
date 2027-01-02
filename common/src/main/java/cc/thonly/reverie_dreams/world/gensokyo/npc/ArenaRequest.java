package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** A warmup can prepare a lease. Only visits may move players, and only battles open sessions. */
sealed interface ArenaRequest {
    default BossSite site() { return null; }
    ChallengeArenaMap map();
    default Map<UUID, GlobalPos> allies() { return Map.of(); }

    record Warmup(BossSite site) implements ArenaRequest {
        public Warmup { Objects.requireNonNull(site); }
        @Override public ChallengeArenaMap map() { return site.map(); }
    }

    sealed interface Visit extends ArenaRequest {}

    // A spectator needs a return ticket, but never a challenge session or its rewards.
    record Match(BossRoster.Entry first, BossRoster.Entry second, BossSite site,
                 Optional<Identifier> arena, ChallengeArenaMap map) implements Visit {
        public Match {
            if (Objects.requireNonNull(first) == Objects.requireNonNull(second))
                throw new IllegalArgumentException("Expected two different opponents");
            if (site == null) requireReleased(arena, map);
            else if (arena.isPresent() || !site.map().equals(map) || BossRoster.require(site.role()).site() != site)
                throw new IllegalArgumentException("Mismatched match site");
        }

        String title() {
            return site != null ? site.title() : arena.map(Identifier::toString).orElse("训练台");
        }
    }

    record Preview(ChallengeArenaMap map, BossSite site) implements Visit {
        Preview(ChallengeArenaMap map) { this(map, null); }
        Preview(BossSite site) { this(site.map(), site); }

        public Preview {
            Objects.requireNonNull(map);
            if (site != null && !map.equals(site.map())) throw new IllegalArgumentException("Mismatched preview site");
        }
    }

    sealed interface Battle extends Visit {
        ResidentDefinition.Trial trial();
        default BossPlan duel() { return null; }
    }

    record Practice(ResidentDefinition.Trial trial, ChallengeArenaMap map) implements Battle {
        public Practice {
            requireReleased(trial.arena(), map);
            if (BossRoster.byChallenge(trial.challenge()) != null)
                throw new IllegalArgumentException("Boss challenge requires a plan");
        }
    }

    record Duel(BossPlan duel, Optional<Identifier> arena, ChallengeArenaMap map) implements Battle {
        public Duel {
            if (duel.stage()) throw new IllegalArgumentException("Field plan requires a field");
            requireReleased(arena, map);
        }

        @Override public ResidentDefinition.Trial trial() { return duel.trial(arena); }
    }

    record Field(BossPlan duel, Map<UUID, GlobalPos> allies) implements Battle {
        public Field {
            if (!duel.stage()) throw new IllegalArgumentException("Expected a field plan");
            if (allies.size() >= BossParty.LIMIT
                    || allies.entrySet().stream().anyMatch(e -> e.getKey() == null || e.getValue() == null))
                throw new IllegalArgumentException("Invalid field party");
            allies = Collections.unmodifiableMap(new LinkedHashMap<>(allies));
        }

        @Override public BossSite site() { return duel.entry().site(); }
        @Override public ChallengeArenaMap map() { return site().map(); }
        @Override public ResidentDefinition.Trial trial() { return duel.trial(Optional.empty()); }
    }

    private static void requireReleased(Optional<Identifier> arena, ChallengeArenaMap map) {
        if (arena.isPresent() != (map != null) || map != null && (map.access() != ChallengeArenaMap.Access.RELEASED
                || ResidentDefinition.arenas().get(arena.orElseThrow()) != map))
            throw new IllegalArgumentException("Expected a released arena for " + arena);
    }
}
