package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Bone;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Kind;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Pose equations from WingModel and AdornmentModel. ModelPart space uses +Y down, +Z back. */
final class WearablePose {
    static final float PI = (float) Math.PI;
    static final float DEG = PI / 180f;

    record Frame(float age, float stride, float speed, float turn, float crouch, float air,
                 float swim, float riding, float folded, float treat, float landing, float hand, float spread) {
        static Frame ritual(float age, float spread) {
            return new Frame(age, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, -1, spread);
        }
    }
    private record Tail(float pitch, float sweep, float roll, float curl, float flick, float end, float endYaw) {}

    private final Piece piece;
    private final Matrix4f[] matrices;
    private final Tail[] tails;

    WearablePose(Piece piece) {
        this.piece = piece;
        matrices = new Matrix4f[piece.bones().size()];
        for (int i = 0; i < matrices.length; i++) matrices[i] = new Matrix4f();
        tails = new Tail[switch (piece.kind()) { case CAT -> 2; case NINE -> 9; default -> 1; }];
    }

    Matrix4fc bone(int index) { return matrices[index]; }

    void sample(Matrix4fc body, Frame f) {
        float step = f.speed() * sin(f.stride() * .66f);
        for (int i = 0; i < matrices.length; i++) {
            Bone b = piece.bones().get(i);
            var parent = b.parent() < 0 ? body : matrices[b.parent()];
            var m = matrices[i].set(parent).translate(b.x(), b.y(), b.z());
            switch (piece.slot()) {
                case WINGS -> wing(m, b, f);
                case HORNS -> {
                    if (b.name().equals("tie")) m.rotateZ((3 * sin(f.age() * .14f) + 8 * step + 19 * f.turn()) * DEG)
                            .rotateX((5 * step - 11 * f.air()) * DEG);
                }
                case TAILS -> {
                    int index = b.index();
                    if (b.parent() < 0) {
                        var t = tail(piece.kind(), f, index, tails.length, step);
                        tails[index] = t;
                        m.rotateZYX(t.roll * DEG, t.sweep * DEG, t.pitch * DEG);
                    } else {
                        var t = tails[index];
                        if (b.name().startsWith("tip_")) m.rotateY(t.flick * DEG).rotateX(t.curl * DEG);
                        else m.rotateY(t.endYaw * DEG).rotateX(t.end * DEG);
                    }
                }
            }
        }
    }

    private void wing(Matrix4f m, Bone bone, Frame f) {
        var type = piece.kind();
        int sign = bone.name().startsWith("left_") ? 1 : -1;
        float spread = f.spread();
        float phase = f.age() * switch (type) {
            case DAIYOUSEI -> .63f;
            case CIRNO, FLANDRE -> .13f;
            case MYSTIA, CLOWNPIECE -> .34f;
            case NUE -> .105f;
            default -> .19f;
        };
        if (type == Kind.NUE && sign < 0) phase += 1.4f;
        float beat = sin(phase), step = f.speed() * sin(f.stride() * .65f);
        float rest = switch (type) {
            case FLANDRE, CIRNO, NUE -> 25;
            case CROW_TENGU, HATATE, UTSUHO -> 44;
            case LARVA -> 34 + beat * 10;
            default -> 36;
        };
        float fold = spread < 0 ? lerp(-spread, rest, 55) : lerp(spread, rest, 9);
        float lift = lerp((spread + 1) * .5f, -10, 6);
        if (type == Kind.FLANDRE) {
            float stride = f.speed();
            if (bone.parent() < 0) m.translate(0, 0, Math.min(1.2f, 1.5f * stride) / 16).rotateX(.38f * stride);
            fold = Math.max(fold, Math.min(110 * stride, 25 + 35 * stride));
            lift += 6 * stride;
        }
        float amplitude = switch (type) { case CIRNO, FLANDRE -> 1; case DAIYOUSEI -> 3; default -> 2; };
        float flap = lift + beat * (amplitude + Math.max(0, spread) * 3) + 1.6f * step;
        if (bone.parent() < 0) {
            m.rotateY(-sign * fold * DEG).rotateZ(-sign * flap * DEG);
        } else {
            int i = bone.index() - 1;
            float wave = sin(phase - i * .38f);
            float angle = switch (type) {
                case FLANDRE -> flap + wave * 2 + step * 2;
                case NUE -> wave * 2.5f;
                case CIRNO -> spread * (i - 1);
                default -> wave + spread * 1.5f;
            };
            m.rotateZ(sign * angle * DEG);
        }
    }

    private static float sin(float t) { return (float) Math.sin(t); }
    static float lerp(float alpha, float from, float to) { return from + alpha * (to - from); }

    private static Tail tail(Kind piece, Frame f, int index, int tailCount, float step) {
        float t = f.age();
        float wave = sin(t * .105f + index * 1.4f);
        float food = sin(f.treat() * PI);
        float doubleBeat = food * sin(f.treat() * 4 * PI);
        float bounce = sin(f.landing() * 2 * PI) * (1 - f.landing());
        float sweep = 5 * wave + 8 * step - 12 * f.turn();
        float pitch = -14, curl = 18, roll = 0, end = 0;
        float flick = 6 * sin(t * .12f - 1.2f + index) - 9 * f.turn();
        switch (piece) {
            case WOLF -> {
                pitch = 16 - 26 * f.speed() + 12 * food;
                curl = 38 - 14 * f.speed();
                sweep += 10 + 22 * doubleBeat;
                flick += 7 * doubleBeat;
            }
            case FOX -> {
                pitch = -17 + 10 * f.speed() + 13 * food;
                curl = 32 + 10 * wave + 19 * food;
                sweep += 19 * (1 - f.speed()) + 14 * food * f.hand();
                flick += 15 * (1 - f.speed()) - 7 * f.turn();
            }
            case CAT -> {
                int sign = index == 0 ? -1 : 1;
                float perk = sin(Math.clamp((f.treat() - index * .16f) / .84f, 0, 1) * PI);
                pitch = 4 + 10 * sign + 23 * perk;
                sweep = sign * (29 + 10 * f.air() - 9 * perk) + sweep * .5f;
                curl = 48 + 9 * wave + 10 * perk;
                flick = -sign * (14 + 18 * food) + 11 * sin(t * .19f + index * PI);
                end = 22 + 8 * wave;
            }
            case TANUKI -> {
                pitch = -29 + 15 * food + 10 * f.speed();
                curl = 15 + 5 * wave + 9 * food;
                sweep = sweep * .48f + 12 + 15 * f.crouch();
                flick *= .35f;
            }
            case RABBIT -> {
                pitch = 2 + 14 * doubleBeat + 17 * bounce;
                curl = 3 + 6 * wave;
                sweep *= .32f;
                flick *= .25f;
            }
            case HORSE -> {
                pitch = -38 + 29 * f.speed();
                curl = -22 + 16 * f.speed() + 6 * wave;
                end = 11 + 8 * sin(t * .1f - 2) + 12 * f.speed();
                flick += 14 * step - 6 * f.turn();
            }
            case DRAGON -> {
                pitch = -23 + 12 * f.speed();
                curl = 8 + 5 * wave;
                end = 28 + 8 * sin(t * .12f);
                sweep += 13 * sin(t * .17f);
                flick += 16 * sin(t * .17f - 1.2f);
            }
            case NINE -> {
                // Rotate the nine spokes around the depth axis. A second arc keeps the tips clear of wings.
                float lane = index - 4;
                float pack = Math.max(f.folded(), Math.max(f.speed() * .76f, f.crouch()));
                float layer = Math.abs(lane) % 3;
                pitch = 61 - layer * 8 - pack * 29 + 3 * wave + food * 5;
                roll = lane * (24 + 3 * pack) + 1.7f * wave;
                sweep = sweep * .25f + lane * 3.2f * pack;
                curl = 9 + 4 * sin(t * .09f - index * .7f);
                flick *= .27f;
            }
            default -> throw new IllegalStateException("No tail motion for " + piece);
        }
        pitch += 2 * wave + 9 * f.air() - 6 * bounce - (piece == Kind.HORSE ? 0 : 10) * f.folded();
        // Counteract the crouching body's tilt before lowering the tail. Long locks must clear the floor.
        pitch += (piece == Kind.HORSE ? 41 : 18) * f.crouch();
        pitch = lerp(f.riding(), pitch, 14);
        curl *= 1 - .7f * f.riding();
        float water = f.swim();
        pitch = lerp(water, pitch, -54);
        curl = lerp(water, curl, -12);
        sweep = lerp(water, sweep, 13 * sin(t * .24f) + (index - (tailCount - 1) * .5f) * 5);
        flick = lerp(water, flick, 18 * sin(t * .24f - 1.3f));
        return new Tail(pitch, sweep, roll, curl, flick, lerp(water, end, -9),
                flick * .45f + water * 20 * sin(t * .24f - 2.7f));
    }
}
