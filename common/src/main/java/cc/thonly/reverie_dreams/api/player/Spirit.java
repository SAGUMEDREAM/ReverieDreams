package cc.thonly.reverie_dreams.api.player;

import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Server-thread API. Read-only bonus providers run once per source per evaluation. */
public final class Spirit {
    private Spirit() {}

    public record Bonus(int capacity, int regenPercent) {
        public static final Bonus NONE = new Bonus(0, 0);

        public Bonus {
            if (capacity < 0 || regenPercent < 0) throw new IllegalArgumentException("Negative spirit bonus");
        }
    }

    public record Stats(int current, int maximum, double regenPerSecond) {}

    private static final Map<Identifier, Function<ServerPlayer, Bonus>> SOURCES = new LinkedHashMap<>();

    /** Register during mod initialization. Return Bonus.NONE when inactive. Do not call Spirit inside a provider. */
    public static void register(Identifier source, Function<ServerPlayer, Bonus> provider) {
        if (SOURCES.putIfAbsent(Objects.requireNonNull(source), Objects.requireNonNull(provider)) != null) {
            throw new IllegalArgumentException("Duplicate spirit bonus " + source);
        }
    }

    public static Bonus bonuses(ServerPlayer player) {
        int capacity = 0, regen = 0;
        for (var source : SOURCES.values()) {
            Bonus bonus = source.apply(player);
            capacity = Math.addExact(capacity, bonus.capacity());
            regen = Math.addExact(regen, bonus.regenPercent());
        }
        return new Bonus(capacity, regen);
    }

    public static Stats stats(ServerPlayer player) {
        var balance = SpiritComponent.of(player);
        return new Stats(balance.current(), balance.maximum(), balance.regenPerSecond());
    }

    /** Charge only after other action checks have passed. Failure leaves the balance untouched. */
    public static boolean trySpend(ServerPlayer player, int points) {
        return SpiritComponent.of(player).trySpend(points);
    }

    /** Direct recovery is not amplified by regeneration bonuses. */
    public static void restore(ServerPlayer player, int points) {
        SpiritComponent.of(player).restore(points);
    }
}
