package cc.thonly.reverie_dreams.polymer;

import cc.thonly.reverie_dreams.networking.payload.SpiritSnapshot;
import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/** Mirrors the short owner-only HUD without replacing other action bar messages. */
final class SpiritBar {
    private static final Map<ServerPlayer, SpiritBar> ACTIVE = new IdentityHashMap<>();
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    private int shownAt;

    static void register() {
        SpiritComponent.FALLBACK.register(SpiritBar::update);
        ServerTickEvents.END_SERVER_TICK.register(SpiritBar::expire);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var active = ACTIVE.remove(handler.player);
            if (active != null) active.bar.removeAllPlayers();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (var active : ACTIVE.values()) active.bar.removeAllPlayers();
            ACTIVE.clear();
        });
    }

    private static void update(ServerPlayer owner, SpiritSnapshot snapshot) {
        var active = ACTIVE.get(owner);
        if (snapshot.reveal()) {
            if (active == null) {
                active = new SpiritBar();
                ACTIVE.put(owner, active);
            }
            active.shownAt = owner.level().getServer().getTickCount();
        }
        if (active == null) return;
        active.bar.setName(Component.translatableWithFallback("hud.reverie_dreams.spirit", "Spirit")
                .append(" " + snapshot.current() + "/" + snapshot.maximum()));
        active.bar.setProgress((float) snapshot.current() / snapshot.maximum());
        active.bar.addPlayer(owner);
    }

    private static void expire(MinecraftServer server) {
        ACTIVE.entrySet().removeIf(entry -> {
            var owner = entry.getKey();
            var active = entry.getValue();
            if (owner.isAlive() && !owner.isRemoved() && server.getTickCount() - active.shownAt < 60) return false;
            active.bar.removeAllPlayers();
            return true;
        });
    }
}
