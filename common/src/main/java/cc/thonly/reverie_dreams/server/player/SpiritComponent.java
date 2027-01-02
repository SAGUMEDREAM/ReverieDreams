package cc.thonly.reverie_dreams.server.player;

import cc.thonly.reverie_dreams.api.player.PlayerComponent;
import cc.thonly.reverie_dreams.api.player.PlayerComponentInitializer;
import cc.thonly.reverie_dreams.api.player.PlayerComponentManager;
import cc.thonly.reverie_dreams.api.player.Spirit;
import cc.thonly.reverie_dreams.networking.payload.SpiritSnapshot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.networking.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.function.BiConsumer;

/** Persistent balance only. Gear, flight time, and replication state never enter the save. */
public final class SpiritComponent implements PlayerComponent<SpiritComponent> {
    public static final int BASE_MAX = 100;
    /** Server-side presentation for connections without the optional spirit channel. */
    public static final Event<BiConsumer<ServerPlayer, SpiritSnapshot>> FALLBACK = EventFactory.of(
            listeners -> (owner, snapshot) -> {
                for (var listener : listeners) listener.accept(owner, snapshot);
            });
    // 20 ticks per second times 100 percentage points keeps even a 1% modifier exact.
    private static final long UNIT = 2000;
    public static final Codec<SpiritComponent> CODEC = Codec.LONG.validate(value ->
                    value >= 0 && value <= Integer.MAX_VALUE * UNIT ? DataResult.success(value)
                            : DataResult.error(() -> "Invalid spirit units: " + value))
            .fieldOf("units").xmap(SpiritComponent::new, value -> value.units).codec();
    public static final PlayerComponentInitializer<SpiritComponent> INITIALIZER = new PlayerComponentInitializer<>() {
        public SpiritComponent create() { return new SpiritComponent(); }
        public Codec<SpiritComponent> getCodec() { return CODEC; }
    };

    private Player player;
    private long units;
    private int maximum = BASE_MAX;
    private long regen = 300;
    private boolean flew, refill, reveal;
    private int lastValue = -1, lastMax = -1, lastSync;
    private ResourceKey<Level> lastDimension;

    public SpiritComponent() { this(BASE_MAX * UNIT); }

    private SpiritComponent(long units) { this.units = units; }

    public static SpiritComponent of(ServerPlayer player) {
        var component = PlayerComponentManager.serverAccess()
                .getOrCreatePlayerComponent(player, SpiritComponent.class).get();
        component.apply(Spirit.bonuses(player));
        return component;
    }

    public void apply(Spirit.Bonus bonus) {
        maximum = Math.addExact(BASE_MAX, bonus.capacity());
        regen = 3L * (100L + bonus.regenPercent());
        units = Math.min(units, maximum * UNIT);
    }

    public int current() { return (int) (units / UNIT); }
    public int maximum() { return maximum; }
    public double regenPerSecond() { return regen * 20.0 / UNIT; }

    public boolean trySpend(int points) {
        if (points <= 0) throw new IllegalArgumentException("Expected positive spirit cost");
        reveal = true;
        if (units < points * UNIT) return false;
        units -= points * UNIT;
        return true;
    }

    /** Includes fractional regeneration units so the next refill starts at exactly zero. */
    public boolean spendAll() {
        if (current() == 0) return false;
        units = 0;
        return true;
    }

    public void restore(int points) {
        if (points < 0) throw new IllegalArgumentException("Expected nonnegative spirit recovery");
        units = Math.min(maximum * UNIT, units + points * UNIT);
    }

    public boolean payFlightTick() {
        if (units < 15 * UNIT / 20) return false;
        units -= 15 * UNIT / 20;
        flew = true;
        return true;
    }

    public void finishTick() {
        if (refill) units = maximum * UNIT;
        else if (!flew) units = Math.min(maximum * UNIT, units + regen);
        refill = flew = false;
    }

    public void afterDeath() { refill = true; }

    /** Run after combat has decided whether this tick was spent flying. */
    public static void tickPlayers(MinecraftServer server) {
        for (var player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) continue;
            var balance = of(player);
            balance.finishTick();
            balance.sync(player, server.getTickCount());
        }
    }

    private void sync(ServerPlayer owner, int tick) {
        int value = current();
        boolean resized = lastMax != maximum;
        boolean threshold = (lastValue >= 20) != (value >= 20);
        if (lastDimension == owner.level().dimension() && !reveal && !resized && !threshold
                && (value == lastValue || tick - lastSync < 4)) return;
        var snapshot = new SpiritSnapshot(value, maximum, reveal || resized && lastMax >= 0);
        if (NetworkManager.canPlayerReceive(owner, SpiritSnapshot.TYPE)) {
            NetworkManager.sendToPlayer(owner, snapshot);
        } else {
            FALLBACK.invoker().accept(owner, snapshot);
        }
        lastMax = maximum;
        lastDimension = owner.level().dimension();
        lastValue = value;
        lastSync = tick;
        reveal = false;
    }

    @Override public void onLoad() {
        lastValue = lastMax = -1;
        reveal = flew = false;
    }
    @Override public Player getPlayer() { return player; }
    @Override public void setPlayer(Player player) { this.player = player; }
    @Override public Codec<SpiritComponent> getCodec() { return CODEC; }
}
