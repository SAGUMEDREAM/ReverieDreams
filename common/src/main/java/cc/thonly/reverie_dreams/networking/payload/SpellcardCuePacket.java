package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Snapshot at cast time, including observers who aren't tracking the caster yet. */
public record SpellcardCuePacket(Identifier dimension, Component caster, Component title, int entityId,
                                 Vec3 origin, int castId, int duration, int phase) implements CustomPacketPayload {
    private static final int RADIUS = 32;
    private static final AtomicInteger NEXT = new AtomicInteger();
    public static final Type<SpellcardCuePacket> TYPE = new Type<>(ReverieDreams.id("spellcard_cue_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellcardCuePacket> CODEC = StreamCodec.of(
            (buf, p) -> {
                Identifier.STREAM_CODEC.encode(buf, p.dimension);
                ComponentSerialization.STREAM_CODEC.encode(buf, p.caster);
                ComponentSerialization.STREAM_CODEC.encode(buf, p.title);
                buf.writeVarInt(p.entityId);
                Vec3.STREAM_CODEC.encode(buf, p.origin);
                buf.writeVarInt(p.castId).writeVarInt(p.duration).writeVarInt(p.phase);
            },
            buf -> new SpellcardCuePacket(Identifier.STREAM_CODEC.decode(buf),
                    ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
                    buf.readVarInt(), Vec3.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    public static Runnable broadcast(ServerLevel level, Entity source, Component title, int duration, int phase) {
        if (source.level() != level) return () -> {};
        int id = NEXT.incrementAndGet();
        var cue = new SpellcardCuePacket(level.dimension().identifier(), source.getName(), title, source.getId(),
                source.position(), id, Math.max(0, duration), phase);
        var viewers = new ArrayList<UUID>();
        for (var viewer : level.players()) {
            if (viewer.distanceToSqr(source) <= RADIUS * RADIUS && NetworkManager.canPlayerReceive(viewer, TYPE)) {
                NetworkManager.sendToPlayer(viewer, cue);
                viewers.add(viewer.getUUID());
            }
        }
        return () -> {
            var end = new SpellcardCuePacket(cue.dimension, Component.empty(), Component.empty(), cue.entityId,
                    cue.origin, id, -1, phase);
            for (UUID uuid : viewers) {
                var viewer = level.getServer().getPlayerList().getPlayer(uuid);
                if (viewer != null && viewer.level() == level) CombatVisuals.send(viewer, end);
            }
        };
    }

    @Override
    public Type<SpellcardCuePacket> type() {
        return TYPE;
    }
}
