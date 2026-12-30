package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Kind;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.joml.Vector3f;

import java.util.Set;

/** Sample the Mod's wing particle paths at a bounded rate using vanilla dust instead of client quads. */
final class WingEffects {
    private static final float PI = WearablePose.PI;
    private static final int[] PRISM = {0xff466c, 0xff862f, 0xffd83c, 0x5ae29a, 0x35d8ff, 0x768aff, 0xd977ff};
    private static final float[] DROPS = {5, 1.5f, 4.5f, 1, 5.5f, 1.5f, 4};
    record Spark(float x, float y, float z, int rgb) {}

    static void emit(Piece piece, WearablePose.Frame frame, WearablePose pose, Location origin, Set<Player> viewers) {
        int tick = (int) frame.age();
        if (viewers != null && (tick & 2) != 0) return;
        for (int n = 0; n < piece.bones().size(); n++) {
            var bone = piece.bones().get(n);
            if (bone.parent() >= 0) continue;
            int sign = bone.name().startsWith("left_") ? 1 : -1;
            int count = viewers == null ? 4 : frame.spread() > .05f ? 2 : 1;
            for (int j = 0; j < count; j++) {
                var spark = point(piece.kind(), tick + sign * 3, Math.max(0, frame.spread()), sign, (tick / 4 + j) % 4);
                var offset = pose.bone(n).transformPosition(new Vector3f(sign * spark.x / 16, spark.y / 16, spark.z / 16));
                var at = origin.clone().add(offset.x, offset.y, offset.z);
                var dust = new Particle.DustOptions(Color.fromRGB(spark.rgb), .55f);
                if (viewers == null) at.getWorld().spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
                else for (var viewer : viewers) {
                    if (viewer.getWorld() == at.getWorld() && viewer.getLocation().distanceSquared(at) < 32 * 32)
                        viewer.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
                }
            }
        }
    }

    private static float sin(float value) { return (float) Math.sin(value); }
    private static float cos(float value) { return (float) Math.cos(value); }

    static Spark point(Kind wing, float time, float spread, int sign, int i) {
        float period = switch (wing) {
            case FLANDRE -> 28;
            case REMILIA -> 34;
            case NUE -> 22;
            case CROW_TENGU -> 17;
            case CIRNO -> 43;
            case DAIYOUSEI -> 53;
            case LILY_WHITE -> 48;
            case MYSTIA -> 38;
            case UTSUHO -> 32;
            case CLOWNPIECE -> 19;
            case HATATE -> 30;
            case LARVA -> 46;
            default -> throw new IllegalArgumentException("Not a wing");
        };
        float age = time / period + i * .618034f;
        int cycle = (int) Math.floor(age);
        float t = age - cycle;
        float drift = sin(5 * t + i * 2.4f + sign);
        float z = 3.1f + t * 2 + drift * .65f;
        return switch (wing) {
            case FLANDRE -> {
                int gem = Math.floorMod(i * 3 + cycle, PRISM.length);
                float x = 2.35f + gem * 2.26f + t * (3 + spread * 5);
                float y = DROPS[gem] + 1 + 8 * t * t + drift;
                yield new Spark(x, y, z, PRISM[gem]);
            }
            case REMILIA -> {
                float x = 9 + (i + cycle) % 4 * 2 + (6 + spread * 6) * t + drift * 1.5f;
                float y = 8 - (11 + spread * 4) * t + 2 * cos(8 * t + i);
                yield new Spark(x, y, z, 0xff395a);
            }
            case NUE -> {
                int arm = (cycle + i) % 3;
                float x = (arm == 2 ? 9 : 14) + (6 + 5 * spread) * t;
                float y = (arm * 7 - 4) + (arm - 1) * t * 3 + drift;
                yield new Spark(x, y, z, sign > 0 ? 0xff3153 : 0x457bff);
            }
            case CROW_TENGU -> {
                float x = 7 + t * (13 + spread * 7);
                float y = 3 + ((i + cycle) % 4) * 3 - 3 * t + drift;
                yield new Spark(x, y, z, 0x86dfff);
            }
            case CIRNO -> {
                int shard = Math.floorMod(i + cycle, 3);
                float x = (shard == 0 ? 13 : shard == 1 ? 15 : 9) + 2 + drift * 2 + 4 * t * spread;
                float y = (shard == 0 ? -6 : shard == 1 ? 2 : 9) + 7 * t;
                yield new Spark(x, y, z, 0x48ceff);
            }
            case DAIYOUSEI -> {
                float a = 2 * PI * t + i;
                float x = 12 + (5 + 4 * spread) * cos(a) + 3 * t;
                float y = 9 - 11 * t + 2 * sin(a * 2);
                yield new Spark(x, y, z, 0xdaff81);
            }
            case LILY_WHITE -> {
                float x = 9 + (i + cycle) % 4 * 2 + (4 + spread * 5) * t + drift * 3;
                float y = -2 + t * 16 + 2 * sin(10 * t + i);
                yield new Spark(x, y, z, 0xffa5c4);
            }
            case MYSTIA -> {
                float x = 6 + (i + cycle) % 4 * 2 + (4 + 6 * spread) * t + drift * 2;
                float y = 8 - (13 + 4 * spread) * t + drift;
                yield new Spark(x, y, z, (i + cycle) % 2 == 0 ? 0xff83bc : 0xffc674);
            }
            case UTSUHO -> {
                float a = t * PI;
                float x = 8 + (7 + spread * 5) * sin(a) + (i % 2) * 4;
                float y = 4 + 9 * cos(a);
                yield new Spark(x, y, z, 0xff7309);
            }
            case CLOWNPIECE -> {
                float x = 7 + Math.floorMod(i * 7 + cycle * 3, 11) + 4 * t + drift;
                float y = 6 - t * (13 + 5 * spread) + (i % 3) * 2;
                yield new Spark(x, y, z, 0xff9025);
            }
            case HATATE -> {
                float x = 11 + (cycle + i) % 3 * 3 + t * (3 + 4 * spread);
                float y = ((cycle + i * 3) % 4) * 3 - t * 3;
                yield new Spark(x, y, z, 0xffbfeb);
            }
            case LARVA -> {
                float x = 12 + (7 + 4 * spread) * t + 3 * sin(t * 9 + i);
                float y = 10 - (14 + 3 * spread) * t + 2 * drift;
                yield new Spark(x, y, z, 0xb3ef57);
            }
            default -> throw new IllegalArgumentException("Not a wing");
        };
    }
}
