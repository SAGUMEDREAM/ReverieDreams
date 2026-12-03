package cc.thonly.reverie_dreams.world.time;

import cc.thonly.reverie_dreams.networking.payload.TimeFieldPacket;
import dev.architectury.networking.NetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public final class TimeFields {
    public static final int RADIUS = 64;
    public static final int DURATION = 100;
    public static final int COOLDOWN = 600;

    public interface TickQueue {
        void reverie_dreams$bindTimeFieldLevel(ServerLevel level);
    }

    public interface Access {
        List<Field> reverie_dreams$timeFields();
    }

    public record Field(BlockPos center, UUID owner, long start, long end) {
        public boolean contains(double x, double y, double z) {
            return Math.abs(x - (center.getX() + 0.5)) <= RADIUS
                    && Math.abs(y - (center.getY() + 0.5)) <= RADIUS
                    && Math.abs(z - (center.getZ() + 0.5)) <= RADIUS;
        }
    }

    public static List<Field> fields(Level level) {
        return ((Access) level).reverie_dreams$timeFields();
    }

    public static long remaining(Level level, BlockPos pos) {
        return remaining(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public static long remaining(Level level, double x, double y, double z) {
        for (Field field : fields(level)) {
            if (field.end > level.getGameTime() && field.contains(x, y, z)) return field.end - level.getGameTime();
        }
        return 0;
    }

    public static boolean cast(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos center = player.blockPosition();
        long now = level.getGameTime();
        for (Field field : fields(level)) {
            if (now < field.start + COOLDOWN && field.center.distChessboard(center) <= 2 * RADIUS) return false;
        }
        Field field = new Field(center, player.getUUID(), now, now + DURATION);
        fields(level).add(field);
        send(level, field);
        return true;
    }

    private static void send(ServerLevel level, Field field) {
        var packet = new TimeFieldPacket(level.dimension().identifier(), field.center, field.start, field.end);
        for (ServerPlayer viewer : level.players()) {
            if (NetworkManager.canPlayerReceive(viewer, TimeFieldPacket.TYPE))
                NetworkManager.sendToPlayer(viewer, packet);
        }
    }

    public static void tick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            List<Field> fields = fields(level);
            if (fields.isEmpty()) continue;
            long now = level.getGameTime();
            fields.removeIf(f -> now >= f.start + COOLDOWN);
            for (int i = 0; i < fields.size(); i++) {
                Field f = fields.get(i);
                if (f.end <= now) continue;
                ServerPlayer owner = server.getPlayerList().getPlayer(f.owner);
                if (owner == null || owner.level() != level || !owner.isAlive()) {
                    f = new Field(f.center, f.owner, f.start, now);
                    fields.set(i, f);
                    send(level, f);
                } else if ((now - f.start) % 10 == 0) {
                    send(level, f); // Also reaches players arriving while the field is active.
                }
            }
        }
    }

    private TimeFields() {}
}
