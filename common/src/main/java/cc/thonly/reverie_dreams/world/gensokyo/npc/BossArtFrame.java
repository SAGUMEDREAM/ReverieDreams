package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.networking.payload.DuelDrawing.Kind;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** The state of one technique, including everything that must be withdrawn on cancellation. */
final class BossArtFrame {
    /** In an exhibition the audience sees every cue but is never in the damage list. */
    interface Cast {
        List<? extends LivingEntity> fighters();
        List<ServerPlayer> viewers();
        void fan(Vec3 pos, Vec3 aim, int count, double spacing, double offset, float speed);
        void clearShots();
    }

    static final int ACTIVE = 80;
    static final int REST = 20;
    private static final AttributeModifier QUICK_STEP = new AttributeModifier(ReverieDreams.id("duel_quick_step"),
            .38, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private final BossSkillField field;
    private final Cast attacks;
    private final LivingEntity focus;
    private final BossArt art;
    private final BossCanvas canvas;
    private final Consumer<ServerPlayer> reward;
    private final int initialGrazes, initialDashes;
    private final boolean hidden, easy;
    private final ArenaOpponent[] nodes = new ArenaOpponent[4];
    private final Vec3[] centers = new Vec3[4];
    private final boolean[] destroyed = new boolean[4];
    private final Vec3[] history = new Vec3[61];
    private boolean shield, quick, credited, released;
    private String counter, hint;
    private float pressure;
    private int sparks;
    final Vec3[] points = new Vec3[24];
    final int[] flags = new int[16];
    final int color, side, cycle;
    final boolean hard, lunatic;
    final Vec3 origin, start, right, forward;
    Vec3 target, travel;
    int t, grazes, hits, dashes;

    BossArtFrame(BossSkillField field, Cast attacks, LivingEntity focus, Vec3 motion,
                 SpellScore score, int dashCount, int cycle, @Nullable Consumer<ServerPlayer> reward) {
        this.field = field;
        this.attacks = attacks;
        this.focus = focus;
        this.cycle = cycle;
        this.reward = reward;
        art = BossArt.forRole(field.plan.entry().id());
        canvas = new BossCanvas(field.boss);
        hidden = field.boss.veiled();
        origin = field.origin;
        right = field.right;
        forward = field.forward;
        target = start = focus.getBoundingBox().getCenter();
        travel = motion;
        color = art.role().equals("junko") ? 0xffffff : field.plan.entry().color();
        easy = field.plan.difficulty() == BossPlan.Difficulty.EASY;
        lunatic = field.plan.difficulty() == BossPlan.Difficulty.LUNATIC;
        hard = lunatic || field.plan.difficulty() == BossPlan.Difficulty.HARD;
        double lateral = motion.dot(right);
        side = Math.abs(lateral) > .025 ? (lateral < 0 ? -1 : 1) : (cycle % 2 == 0 ? 1 : -1);
        initialGrazes = score.grazes();
        initialDashes = dashCount;
        field.flight.stop();
        cue(DuelSound.FOCUS);
        hint(art.hint());
    }

    String status() { return released ? "收招" : "「" + art.title() + "」"; }
    int duration() { return ACTIVE + REST + (easy ? 12 : 0); }
    String countered() { return counter; }
    boolean readyToHit() { return !released && t < 18 && !anyNode(); }

    boolean interrupt(float amount) {
        if (!readyToHit()) return false;
        pressure += amount;
        return pressure >= Math.clamp(Math.ceilDiv(field.boss.barMaximum(), 12), 4, 14);
    }

    void tick(int elapsed, Vec3 motion, SpellScore score, int dashCount) {
        if (released) return;
        int delay = easy ? 12 : 0;
        if (elapsed < delay) return;
        t = elapsed - delay;
        if (t >= ACTIVE) {
            close();
            return;
        }
        target = focus.getBoundingBox().getCenter();
        travel = motion;
        history[t % history.length] = target;
        grazes = score.grazes() - initialGrazes;
        dashes = dashCount - initialDashes;
        field.flight.face(target);
        sparks = 0;
        for (int i = 0; i < nodes.length; i++) {
            if (nodes[i] != null && nodes[i].broken()) {
                destroyed[i] = true;
                var breaker = nodes[i].breaker();
                if (!credited && reward != null && breaker != null && attacks.fighters().contains(breaker)) {
                    credited = true;
                    reward.accept(breaker);
                }
                removeNode(i);
            }
        }
        art.timeline().accept(this);
        if (counter == null) {
            for (int i = 0; i < nodes.length; i++) {
                if (nodes[i] == null) continue;
                ring(centers[i], .42 + .07 * Math.sin(t * .36), 0xffdc83);
                dot(centers[i], 0xfff4cf);
                if (t % 5 == 0) field.ring(centers[i], .36, field.tint);
            }
            canvas.flush(attacks.viewers(), t);
        }
    }

    void hint(String text) {
        if (text.equals(hint)) return;
        hint = text;
        for (var player : attacks.viewers()) {
            if (focus instanceof ArenaOpponent) {
                player.sendOverlayMessage(Component.empty().append(field.boss.getName())
                        .append("  「" + art.title() + "」  ➜  ").append(focus.getName()));
                continue;
            }
            var line = Component.literal("「" + art.title() + "」 " + text);
            if (attacks.fighters().size() > 1) line.append(" · ").append(focus.getName());
            player.sendOverlayMessage(line);
        }
    }

    void counter(String reason) {
        if (counter == null) counter = reason;
    }

    // The marked fighter owns movement challenges. Teammates may still destroy nodes or interrupt.
    void recordHit(LivingEntity player) {
        if (focus == player && !released) hits++;
    }

    boolean struck() { return field.wounded(focus); }
    boolean firing() {
        return focus.swinging || focus.isUsingItem() && !focus.isBlocking()
                || focus instanceof ServerPlayer player && player.getCooldowns().isOnCooldown(player.getMainHandItem());
    }

    Vec3 gaze() {
        Vec3 look = focus.getLookAngle().multiply(1, 0, 1);
        return look.lengthSqr() > .0001 ? look.normalize() : forward.scale(-1);
    }

    Vec3 at(Vec3 base, double x, double z) {
        return base.add(right.scale(x)).add(forward.scale(z));
    }

    Vec3 past(int ticksAgo) {
        int age = t - Math.clamp(ticksAgo, 0, history.length - 1);
        Vec3 p = age < 0 ? null : history[age % history.length];
        return p == null ? start : p;
    }

    Vec3 body() { return field.boss.getBoundingBox().getCenter(); }
    Vec3 clip(Vec3 a, Vec3 b) { return field.clip(a, b); }

    void move(Vec3 center) {
        Vec3 foot = center.subtract(body()).add(field.boss.position());
        field.flight.approach(foot, easy ? .43 : .62);
    }

    boolean near(Vec3 center, double radius) {
        return target.subtract(center).horizontalDistanceSqr() <= radius * radius;
    }

    void cue(DuelSound sound) { field.boss.fireSound(sound); }
    void veil(boolean on) { field.boss.setVeiled(on || hidden); }
    void shieldBoss() { shield = true; }
    void shieldTarget() { field.shieldOnce(focus); }

    boolean absorbs() {
        if (!shield || released) return false;
        shield = false;
        cue(DuelSound.BLOCK);
        return true;
    }

    void hasteTarget() {
        var speed = focus.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!quick && speed != null && !speed.hasModifier(QUICK_STEP.id())) {
            speed.addTransientModifier(QUICK_STEP);
            quick = true;
        }
    }

    void spark(Vec3 p, ParticleOptions kind) {
        if (sparks < 6) {
            field.dot(kind, p);
            sparks++;
        }
    }

    void dot(Vec3 p, int rgb) {
        if (field.flight.contains(p)) canvas.dot(p, rgb);
    }

    void ring(Vec3 p, double radius, int rgb) {
        if (radius > 0 && field.flight.contains(p)) canvas.ring(p, radius, rgb);
    }

    void line(Vec3 a, Vec3 b, int rgb) {
        Vec3 from = field.flight.enter(a, b);
        if (from == null) return;
        Vec3 end = field.flight.enter(b, a);
        if (end != null) canvas.line(from, end, rgb);
    }

    void fan(Vec3 source, Vec3 aim, int rows, double step, double speed) {
        if (counter != null || !field.clear(body(), source)) return;
        for (var player : attacks.fighters())
            if (source.distanceToSqr(player.getBoundingBox().getCenter()) < 2.25) return;
        attacks.fan(source, aim, rows, step, 0, (float) speed);
    }

    void beam(Vec3 a, Vec3 b, double halfWidth, int pulse, boolean live) {
        if (counter != null) return;
        Vec3 from = field.flight.enter(a, b);
        if (from == null) return;
        Vec3 end = field.flight.enter(b, a);
        if (end == null || !field.flight.open(from)) return;
        end = clip(from, end);
        if (from.distanceToSqr(end) < .0001) return;
        double width = halfWidth * (easy ? .78 : 1);
        if (canvas.danger(live ? Kind.RAY : Kind.GUIDE, from, end, width, color) && live)
            field.strike(attacks.fighters(), from, end, width, pulse, 3.2f);
    }

    void disk(Vec3 center, double radius, int pulse, boolean live) {
        if (counter != null || radius <= 0 || !field.flight.open(center)) return;
        double width = radius * (easy ? .84 : 1);
        if (canvas.danger(live ? Kind.BURST : Kind.WARNING, center, center, width, color) && live)
            field.disk(attacks.fighters(), center, width, pulse, 3.2f, false);
    }

    private boolean anyNode() {
        for (var node : nodes) if (node != null) return true;
        return false;
    }

    void node(int slot, Vec3 center, String name) {
        removeNode(slot);
        centers[slot] = null;
        destroyed[slot] = false;
        var entity = RDEntityTypes.NPC_PROTOTYPE_TARGET.get().create(field.level, EntitySpawnReason.MOB_SUMMONED);
        if (entity == null) throw new IllegalStateException("Missing target for " + art.role() + " / " + name);
        entity.summon(field.boss, field.plan.entry(), slot);
        entity.setCustomName(Component.literal(name + " · 击破"));
        // A living entity can reset vanilla invisibility on its next effects tick.
        entity.setVeiled(true);
        entity.setGlowingTag(false);
        for (int attempt = 0; attempt < 7; attempt++) {
            Vec3 point = switch (attempt) {
                case 0 -> center;
                case 1, 2 -> center.add(right.scale(attempt == 1 ? .85 : -.85));
                case 3 -> center.add(0, .65, 0);
                default -> at(start, (attempt == 4 ? 1 : attempt == 5 ? -1 : 0) * 1.55, -1.65);
            };
            // A duel target is taller than a standing player. Keep its feet out of the floor.
            double minY = start.y + (entity.getBbHeight() - focus.getBbHeight()) * .5;
            if (point.y < minY) point = point.add(0, minY - point.y, 0);
            entity.setPos(point.add(0, -entity.getBbHeight() * .5, 0));
            var box = entity.getBoundingBox();
            if (!field.flight.contains(box.getMinPosition()) || !field.flight.contains(box.getMaxPosition())
                    || !field.clear(start, point) || !field.level.noCollision(entity, box)
                    || field.boss.getBoundingBox().intersects(box)
                    || attacks.fighters().stream().anyMatch(p -> p.getBoundingBox().intersects(box))) continue;
            if (field.level.addFreshEntity(entity)) {
                nodes[slot] = entity;
                centers[slot] = point;
            }
            return;
        }
        // In a blocked corner omit the optional object. Terrain is never moved to fit a prop.
    }

    Vec3 nodeAt(int slot) { return centers[slot]; }
    boolean broken(int slot) { return destroyed[slot]; }

    void removeNode(int slot) {
        if (nodes[slot] != null) nodes[slot].discard();
        nodes[slot] = null;
    }

    void close() {
        if (released) return;
        released = true;
        for (int i = 0; i < nodes.length; i++) removeNode(i);
        if (quick) {
            var speed = focus.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(QUICK_STEP.id());
        }
        veil(false);
        field.flight.stop();
        attacks.clearShots();
        canvas.clear(attacks.viewers());
    }
}
