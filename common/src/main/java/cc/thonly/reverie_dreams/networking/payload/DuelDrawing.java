package cc.thonly.reverie_dreams.networking.payload;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** An absolute snapshot. Losing an older drawing cannot move or extend a later telegraph. */
public record DuelDrawing(int boss, Vec3 origin, List<Stroke> strokes) implements CustomPacketPayload {
    public enum Kind { POINT, LINE, RING, GUIDE, RAY, WARNING, BURST }
    public record Stroke(Kind kind, Vec3 a, Vec3 b, double radius, int color) {
        public Stroke {
            if (!(radius >= 0 && radius <= 64) || !Double.isFinite(a.lengthSqr()) || !Double.isFinite(b.lengthSqr()))
                throw new IllegalArgumentException("Invalid boss stroke " + kind + " at " + a + " / " + b);
        }
    }

    public static final int LIMIT = 256;
    public static final Type<DuelDrawing> TYPE = new Type<>(ReverieDreams.id("duel_drawing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DuelDrawing> CODEC =
            StreamCodec.of((out, frame) -> frame.write(out), DuelDrawing::read);

    public DuelDrawing {
        if (strokes.size() > LIMIT) throw new IllegalArgumentException("Too many boss strokes " + strokes.size());
        strokes = List.copyOf(strokes);
    }

    @Override public Type<DuelDrawing> type() { return TYPE; }

    private void write(RegistryFriendlyByteBuf out) {
        out.writeVarInt(boss);
        Vec3.STREAM_CODEC.encode(out, origin);
        out.writeVarInt(strokes.size());
        for (Stroke s : strokes) {
            out.writeEnum(s.kind);
            writePoint(out, s.a);
            if (segment(s.kind)) writePoint(out, s.b);
            out.writeFloat((float) s.radius);
            out.writeMedium(s.color);
        }
    }

    private void writePoint(RegistryFriendlyByteBuf buf, Vec3 p) {
        buf.writeFloat((float) (p.x - origin.x));
        buf.writeFloat((float) (p.y - origin.y));
        buf.writeFloat((float) (p.z - origin.z));
    }

    private static Vec3 point(RegistryFriendlyByteBuf buf, Vec3 origin) {
        return origin.add(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    private static boolean segment(Kind k) { return k == Kind.LINE || k == Kind.GUIDE || k == Kind.RAY; }

    private static DuelDrawing read(RegistryFriendlyByteBuf in) {
        int id = in.readVarInt();
        Vec3 origin = Vec3.STREAM_CODEC.decode(in);
        int size = in.readVarInt();
        if (size < 0 || size > LIMIT) throw new IllegalArgumentException("Invalid stroke count " + size);
        var strokes = new ArrayList<Stroke>(size);
        for (int i = 0; i < size; i++) {
            Kind kind = in.readEnum(Kind.class);
            Vec3 a = point(in, origin);
            Vec3 b = segment(kind) ? point(in, origin) : a;
            strokes.add(new Stroke(kind, a, b, in.readFloat(), in.readUnsignedMedium()));
        }
        return new DuelDrawing(id, origin, strokes);
    }
}
