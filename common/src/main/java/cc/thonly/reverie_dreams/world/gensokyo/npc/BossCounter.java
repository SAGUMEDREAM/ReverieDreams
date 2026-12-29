package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** One optional counterplay window per signature cycle. No global AI state and no spell overrides. */
final class BossCounter {
    enum Rule {
        BREAK(message("counter.break")), CROSS(message("counter.cross")), FLEE(message("counter.flee")),
        FOCUS(message("counter.focus")), REST(message("counter.rest")), TURN(message("counter.turn")),
        APPROACH(message("counter.approach")), ESCAPE(message("counter.escape")), SHIFT(message("counter.shift")),
        CENTER(message("counter.center")), DODGE(message("counter.dodge")), HIT(message("counter.hit")), HOLD(message("counter.hold"));

        final Component hint;
        Rule(Component hint) { this.hint = hint; }
    }

    static Rule rule(BossSignature.Technique type, int cycle) {
        return switch (type) {
            case QUAD, DOLL, TURRET -> Rule.BREAK;
            case GAP, CROSS, MIRAGE -> Rule.CROSS;
            case FREEZE, MINE, PILLAR, RAIN -> Rule.FLEE;
            case BLIND, PURE, FIREFLY -> Rule.FOCUS;
            case ECLIPSE, SEAL -> Rule.REST;
            case ECHO, PREDICT, MIND, REVERSE -> Rule.TURN;
            case BLOOM, SUN -> Rule.APPROACH;
            case BAT, CUT, PALM -> Rule.ESCAPE;
            case COMET, WIND, STOP -> Rule.SHIFT;
            case ORBIT -> Rule.CENTER;
            case PULSE -> Rule.DODGE;
            case PHOENIX -> Rule.HIT;
            case CHORD -> Rule.HOLD;
            case QUEST -> switch (cycle % 5) {
                case 0 -> Rule.CENTER;
                case 1 -> Rule.REST;
                case 2 -> Rule.FLEE;
                case 3 -> Rule.CROSS;
                default -> Rule.APPROACH;
            };
            case WORLDS -> switch (cycle % 3) {
                case 0 -> Rule.FOCUS;
                case 1 -> Rule.CROSS;
                default -> Rule.SHIFT;
            };
        };
    }

    private Rule rule;
    private Vec3 start;
    private int direction, quiet, grazes, dashes, window;
    private double extreme, initialLane, focusDistance;
    private int priorHits;
    private Vec3 previous;
    private ArenaOpponent decoy;
    private boolean success;

    void begin(BossPlan plan, int cycle, ArenaOpponent boss, ServerPlayer player, BossFlight flight,
               int grazeCount, int dashCount) {
        close();
        rule = rule(plan.signature().technique(), cycle);
        window = 38 - 3 * plan.difficulty().ordinal();
        previous = start = player.position();
        initialLane = start.subtract(flight.home).dot(flight.right);
        direction = initialLane > 0 ? -1 : 1;
        quiet = 0;
        extreme = focusDistance = 0;
        priorHits = boss.damagingHits();
        grazes = grazeCount;
        dashes = dashCount;
        success = false;
        if (rule == Rule.BREAK) {
            var level = player.level();
            // Intercept shots aimed at the real boss. Avoid spawning inside the player.
            var pos = boss.position().lerp(start, .36);
            var clone = RDEntityTypes.NPC_PROTOTYPE_TARGET.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (clone != null && pos.distanceToSqr(start) > 4 && flight.open(pos.add(0, 1, 0))) {
                clone.setPos(pos);
                clone.summon(boss, plan.entry(), cycle + 1);
                if (level.noCollision(clone, clone.getBoundingBox()) && level.addFreshEntity(clone)) decoy = clone;
            }
            if (decoy == null) rule = Rule.HIT;
        }
        Component hint = rule == Rule.CROSS
                ? (direction > 0 ? message("counter.right") : message("counter.left")) : rule.hint;
        player.sendOverlayMessage(Component.literal(plan.signature().name() + "  ·  ").append(hint));
    }

    boolean test(int t, ArenaOpponent boss, ServerPlayer player, BossFlight flight, int grazeCount, int dashCount) {
        if (t > window || success) return false;
        Vec3 current = player.position();
        Vec3 delta = current.subtract(start);
        double across = delta.dot(flight.right);
        double lane = initialLane + across;
        double distance = current.distanceToSqr(boss.position());
        var main = player.getMainHandItem();
        var off = player.getOffhandItem();
        boolean resting = !player.isUsingItem() && (main.isEmpty() || !player.getCooldowns().isOnCooldown(main))
                && (off.isEmpty() || !player.getCooldowns().isOnCooldown(off)) && boss.damagingHits() == priorHits;
        if (rule == Rule.REST) priorHits = boss.damagingHits();
        boolean steady = rule == Rule.HOLD ? delta.horizontalDistanceSqr() < .16 : resting;
        quiet = steady ? quiet + 1 : 0;
        if (player.isShiftKeyDown()) focusDistance += Math.min(.25, previous.subtract(current).horizontalDistance());
        previous = current;
        if (Math.abs(across) > Math.abs(extreme)) extreme = across;
        success = switch (rule) {
            case BREAK -> decoy.broken();
            case FLEE -> delta.horizontalDistanceSqr() >= 4;
            case CROSS -> lane * direction > .65;
            case CENTER -> t >= 12 && Math.abs(lane) < 1.25;
            case FOCUS -> focusDistance >= 1;
            case REST, HOLD -> quiet >= 11;
            case TURN -> Math.abs(extreme) >= .8 && (extreme - across) * Math.signum(extreme) >= .65;
            case APPROACH -> t >= 8 && distance <= 16;
            case ESCAPE -> t >= 8 && distance >= 25;
            case SHIFT -> Math.abs(across) >= 2;
            case DODGE -> grazeCount > grazes || dashCount > dashes;
            case HIT -> boss.damagingHits() != priorHits;
        };
        if (success || t == window) close();
        if (success) {
            player.sendOverlayMessage(message("counter.success"));
            player.level().sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getEyeY(), boss.getZ(),
                    10, .32, .3, .32, .06);
        }
        return success;
    }

    Vec3 emitter(Vec3 fallback) {
        return decoy == null || decoy.isRemoved() ? fallback : decoy.getEyePosition();
    }

    void close() {
        if (decoy != null) decoy.discard();
        decoy = null;
    }
}
