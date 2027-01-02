package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.networking.payload.DuelDrawing;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Kind;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Stroke;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossArtTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void exactlyOneNamedArtPerDuel() {
        assertEquals(BossRoster.entries().keySet(), BossArt.entries().keySet());
        var names = new HashSet<String>();
        for (var entry : BossRoster.entries().values()) {
            var art = BossArt.forRole(entry.id());
            assertTrue(names.add(art.title()), entry.id());
            assertTrue(!art.title().equals(entry.signature().name()), entry.id());
            assertTrue(art.hint().length() <= 36, entry.id());
        }
        assertThrows(IllegalArgumentException.class, () -> BossArt.forRole("missing"));
    }

    @Test void strokesRetainLocalPrecisionAtWorldEdge() {
        var origin = new Vec3(-28000000.5, 140, 27000000.25);
        var lines = new ArrayList<Stroke>();
        for (var kind : Kind.values()) {
            Vec3 a = origin.add(.125, 1, 2);
            Vec3 b = switch (kind) {
                case GUIDE, LINE, RAY -> a.add(8, .625, .5);
                default -> a;
            };
            lines.add(new Stroke(kind, a, b, .375, 0xf3e7be));
        }
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            var frame = new DuelDrawing(7, origin, lines);
            lines.clear();
            assertEquals(Kind.values().length, frame.strokes().size());
            for (var msg : List.of(frame, new DuelDrawing(7, origin, List.of()))) {
                DuelDrawing.CODEC.encode(buf, msg);
                assertEquals(msg, DuelDrawing.CODEC.decode(buf));
                assertEquals(0, buf.readableBytes());
            }
            assertThrows(IllegalArgumentException.class, () -> new DuelDrawing(0, origin,
                    Collections.nCopies(DuelDrawing.LIMIT + 1, frame.strokes().getFirst())));
            buf.writeVarInt(7);
            Vec3.STREAM_CODEC.encode(buf, origin);
            buf.writeVarInt(DuelDrawing.LIMIT + 1);
            assertThrows(IllegalArgumentException.class, () -> DuelDrawing.CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }
}
