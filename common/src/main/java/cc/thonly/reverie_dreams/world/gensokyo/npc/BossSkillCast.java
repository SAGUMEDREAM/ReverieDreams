package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.BUTTERFLY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.CUT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DARK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DELAY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DRAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ELEMENT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.EMBER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.FLANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.GUARD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.HUSH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ICE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.KNIVES;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LANCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LASER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.MARK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.MIRAGE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ORB;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PORTAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PULSE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.READ;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.RING;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.THREAD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.TRAP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.WIND;

/** One skill from telegraph through recovery. All delayed work lives here, never on the server scheduler. */
final class BossSkillCast {
    private static final String[] ELEMENTS = {"金", "木", "水", "火", "土"};
    private static final int[] COLORS = {0xffda68, 0x94ed72, 0x64baff, 0xff5731, 0xc48d66};
    final BossKit.Skill skill;
    final BossSkillField field;
    private final BossAttacks attacks;
    private final ServerPlayer focus;
    private final Vec3 from, aim, forward, side, end, wing;
    private final List<Vec3> points = new ArrayList<>();
    private final List<ArenaOpponent> nodes = new ArrayList<>();
    private final List<DanmakuEntity> shots = new ArrayList<>();
    private final int tone, grazes;
    private final boolean empowered, assist, meleeRead, rangedRead;
    private final Runnable drain;
    private boolean guarded, blocked, drained, disarmed;
    private float pressure;

    BossSkillCast(BossKit.Skill skill, BossSkillField field, BossAttacks attacks, ServerPlayer focus,
                  Vec3 travel, Collection<Vec3> trail, int tone, boolean empowered, boolean assist,
                  boolean melee, boolean ranged, int grazes, Runnable drain) {
        this.skill = skill;
        this.field = field;
        this.attacks = attacks;
        this.focus = focus;
        this.tone = tone;
        this.empowered = empowered;
        this.assist = assist;
        this.meleeRead = melee;
        this.rangedRead = ranged;
        this.grazes = grazes;
        this.drain = drain;
        from = field.origin;
        forward = field.forward;
        side = field.right;
        Vec3 target = focus.getBoundingBox().getCenter();
        Vec3 lead = travel.scale(8);
        if (lead.lengthSqr() > 5.76) lead = lead.normalize().scale(2.4);
        aim = switch (skill) {
            case TRAP -> target.add(lead);
            case READ -> melee ? from.add(forward.scale(1.5)) : target.add(lead.scale(ranged ? 1 : .5));
            default -> target;
        };
        wing = from.add(side.scale(2.6)).subtract(forward.scale(.8));
        double reach = switch (skill) {
            case DRAIN -> Math.clamp(target.distanceTo(from) + .6, 1, 10);
            case HUSH -> Math.clamp(target.distanceTo(from) - 1.6, 0, 6);
            case CUT -> 6;
            case GUARD -> 4;
            default -> Math.clamp(aim.distanceTo(from) + 3, 5, 16);
        };
        Vec3 axis = aim.subtract(from).normalize();
        end = field.clip(from, from.add(axis.scale(reach)));
        switch (skill) {
            case KNIVES -> {
                for (Vec3 spot : trail) {
                    if (points.isEmpty() || points.getLast().distanceToSqr(spot) > .64) points.add(spot);
                }
                if (points.isEmpty()) points.add(target);
            }
            case MARK -> {
                points.add(aim);
                points.add(aim.add(side.scale(3.6)));
                points.add(aim.subtract(side.scale(3.6)));
            }
            case ORB -> {
                // Bank off the closer edge of the local combat lane or arena wall.
                double across = Math.min(6, from.distanceTo(field.flight.boundary(from, side)));
                Vec3 bank = from.lerp(target, .5).add(side.scale(across));
                if (!field.flight.contains(bank)) bank = field.flight.boundary(from, bank.subtract(from).normalize());
                points.add(field.clip(from, bank));
                points.add(field.clip(points.getFirst(), target.add(target.subtract(points.getFirst()).normalize().scale(2))));
            }
            case PORTAL -> {
                points.add(field.clip(from, from.add(forward.scale(3)).subtract(side.scale(1.4))));
                points.add(field.clip(from, from.add(forward.scale(1.4)).add(side.scale(3.8))));
            }
            default -> {}
        }
    }

    boolean winding(int tick) { return tick < skill.windup; }
    boolean disarmed() { return disarmed; }
    List<ArenaOpponent> nodes() { return List.copyOf(nodes); }
    private boolean interruptible() { return skill != GUARD && skill != THREAD && skill != ICE; }

    boolean takeHit(ServerPlayer player, boolean melee, float amount) {
        if (skill == GUARD && melee && player.position().subtract(from).dot(forward) > 0) guarded = true;
        if (!interruptible()) return false;
        pressure += amount;
        return pressure >= interruptDamage();
    }

    private int interruptDamage() {
        return Math.clamp(Math.ceilDiv(field.boss.barMaximum(), 20), 3, 12);
    }

    String status(int tick) {
        if (tick >= skill.windup + skill.active) return "收招";
        String title = (empowered ? "强·" : "") + skill.name + (skill == ELEMENT ? "·" + ELEMENTS[tone] : "");
        if (!winding(tick)) return title;
        return title + (interruptible() ? " 打断 " + (int) Math.ceil(interruptDamage() - pressure) : "");
    }

    void tick(int tick, SpellScore score) {
        int t = tick - skill.windup;
        if (tick == 0) {
            field.flight.face(aim);
            DuelSound.FOCUS.play(field.boss);
            String hint = skill.hint;
            if (skill == READ) hint = meleeRead ? "已识破近战 · 退出红圈" : rangedRead ? "已识破远攻 · 横移" : "避开落点";
            for (var player : attacks.fighters()) player.sendOverlayMessage(Component.literal(status(0) + " · " + hint));
            if (skill == ICE || skill == THREAD) placeNodes();
            if (skill == HUSH) field.boss.setShiftKeyDown(true);
        }
        if (t >= skill.active) {
            if (t == skill.active) {
                close();
                DuelSound.GLINT.play(field.boss);
            }
            return;
        }
        // Graze events are real-time counters, independent of the particle refresh rate.
        if (skill == BUTTERFLY && score.grazes() > grazes) {
            shots.forEach(Entity::discard);
            disarmed = true;
            return;
        }
        if (t == 0) {
            var sound = switch (skill) {
                case LASER -> DuelSound.BEAM;
                case DRAIN, HUSH -> DuelSound.DASH;
                case CUT, GUARD -> DuelSound.SLASH;
                case MARK, PULSE, EMBER -> DuelSound.IMPACT;
                default -> DuelSound.FAN;
            };
            sound.play(field.boss);
        }
        if ((assist || empowered) && skill != GUARD && skill != HUSH) {
            Vec3 source = assist ? wing : from;
            if (t < 0 && tick % 5 == 0) field.line(source, source.lerp(aim, .3), ParticleTypes.END_ROD);
            if (t == Math.min(8, skill.active - 1))
                attacks.fan(source, aim, empowered ? 5 : 3, 17, 0, .21f);
        }
        boolean cue = t < 0 && (tick % 4 == 0 || t == -2);
        if (t < 0 && !cue && skill != ICE && skill != THREAD) return;
        switch (skill) {
            case ORB -> orb(t);
            case LASER -> sweep(t);
            case CUT -> slash(t);
            case KNIVES -> knives(t);
            case ICE, THREAD -> constructs(t, cue);
            case DARK, MARK, PULSE, PIN, READ -> zones(t);
            case GUARD -> guard(t);
            case ELEMENT -> elements(t);
            case DRAIN, HUSH -> rush(t);
            case BUTTERFLY -> butterflies(t);
            case PORTAL -> portal(t);
            case WIND -> wind(t);
            case MIRAGE -> mirage(t);
            case EMBER -> embers(t);
            case LANCE, FLANK, TRAP, DELAY, RING -> volley(t);
        }
    }

    private void orb(int t) {
        Vec3 bank = points.getFirst(), exit = points.getLast();
        if (t < 0) {
            field.line(from, bank, field.tint);
            field.line(bank, exit, field.tint);
            field.ring(bank, .45, ParticleTypes.END_ROD);
            return;
        }
        int half = skill.active / 2;
        Vec3 a = t < half ? from : bank, b = t < half ? bank : exit;
        Vec3 before = a.lerp(b, (t % half) / (double) half);
        Vec3 after = a.lerp(b, (t % half + 1.0) / half);
        if (t == half) DuelSound.ORB.play(field.boss);
        if (!field.clear(before, after)) blocked = true;
        if (blocked) return;
        field.ring(after, .38, field.tint);
        field.dot(ParticleTypes.END_ROD, after);
        field.strike(attacks.fighters(), before, after, .4, t / half, 2.6f);
    }

    private Vec3 beamEnd(double fraction) {
        Vec3 axis = aim.subtract(from).normalize().yRot((float) (.72 - fraction * 1.44));
        return field.clip(from, from.add(axis.scale(16)));
    }

    private void sweep(int t) {
        if (t < 0) {
            field.line(from, beamEnd(0), ParticleTypes.END_ROD);
            field.line(from, beamEnd(1), field.tint);
            field.dot(ParticleTypes.END_ROD, beamEnd((t + skill.windup) / (double) skill.windup));
            return;
        }
        for (int i = 0; i < 2; i++) {
            Vec3 tip = beamEnd((t + .5 * i) / skill.active);
            if (i == 0) field.line(from, tip, ParticleTypes.END_ROD);
            field.strike(attacks.fighters(), from, tip, .46, 0, 3.6f);
        }
    }

    private void slash(int t) {
        Vec3 ghost = from.add(side.scale(1.8));
        Vec3 echo = end.subtract(side.scale(1.8));
        if (t < 0) field.line(from, end, field.tint);
        if (t < 14 && t % 3 == 0) {
            field.dot(ParticleTypes.SOUL, ghost);
            field.line(ghost, echo, ParticleTypes.SOUL);
        }
        if (t == 0 || t == 14) {
            Vec3 a = t == 0 ? from : ghost, b = t == 0 ? end : echo;
            field.line(a, field.clip(a, b), ParticleTypes.SWEEP_ATTACK);
            field.strike(attacks.fighters(), a, b, .54, t, 2.5f);
        }
    }

    private void knives(int t) {
        for (int i = 0; i < points.size(); i++) {
            Vec3 spot = points.get(i), knife = spot.add(0, 3.6, 0);
            if (t < 0) {
                field.ring(spot.add(0, -.65, 0), .65, field.tint);
                field.line(knife, knife.add(0, -.55, 0), ParticleTypes.END_ROD);
            } else if (t == i * 3) attacks.fan(knife, spot, 1, 0, 0, .36f);
        }
    }

    private void placeNodes() {
        for (int sign : new int[]{-1, 1}) {
            var center = aim.add(side.scale(sign * 2.45));
            if (!field.flight.open(center) || !field.clear(aim, center)) continue;
            var node = RDEntityTypes.NPC_PROTOTYPE_TARGET.get().create(field.level, EntitySpawnReason.MOB_SUMMONED);
            if (node == null) continue;
            node.setPos(center.add(0, -.85, 0));
            node.summon(field.boss, field.plan.entry(), nodes.size());
            node.setCustomName(Component.literal(skill == ICE ? "冰晶 · 击破" : "人偶 · 击破"));
            if (skill == ICE) node.setInvisible(true);
            if (attacks.fighters().stream().anyMatch(p -> p.getBoundingBox().intersects(node.getBoundingBox()))
                    || !field.level.noCollision(node, node.getBoundingBox())) continue;
            if (field.level.addFreshEntity(node)) nodes.add(node);
        }
        if (nodes.size() < (skill == ICE ? 1 : 2)) disarmed = true;
    }

    private void constructs(int t, boolean cue) {
        if (skill == ICE && t > 0) return;
        nodes.removeIf(node -> {
            if (node.summonedBy(field.boss)) return false;
            node.discard();
            return true;
        });
        if (nodes.size() < (skill == ICE ? 1 : 2)) {
            disarmed = true;
            return;
        }
        if (skill == THREAD) {
            Vec3 a = nodes.getFirst().getBoundingBox().getCenter(), b = nodes.getLast().getBoundingBox().getCenter();
            if (cue || t >= 0 && t % 2 == 0) field.line(a, field.clip(a, b), t < 0 ? field.tint : ParticleTypes.END_ROD);
            if (t >= 0) field.strike(attacks.fighters(), a, b, .18, 0, 2.8f);
        } else for (var node : nodes) {
            Vec3 p = node.getBoundingBox().getCenter();
            if (cue) {
                field.line(p.add(0, -.65, 0), p.add(0, .65, 0), ParticleTypes.SNOWFLAKE);
                field.ring(p, .4, field.tint);
            }
            if (t == 0) {
                // The exploding node must not immediately intercept its own ring.
                node.discard();
                field.ring(p, 1.25, ParticleTypes.SNOWFLAKE);
                field.disk(attacks.fighters(), p, 1.25, 0, 2.4f, false);
                attacks.fan(p, aim, 9, 40, 0, .24f);
            }
        }
    }

    private void zones(int t) {
        if (skill == READ && rangedRead) {
            if (t < 0) field.line(from, end, field.tint);
            if (t == 0) {
                field.line(from, end, ParticleTypes.END_ROD);
                field.strike(attacks.fighters(), from, end, .52, 0, 2.8f);
            }
            return;
        }
        if (skill == DARK) {
            double radius = t < 0 ? 3.8 : .5 + 3.3 * t / (skill.active - 1);
            if (t < 0 || t % 2 == 0) {
                field.ring(aim.add(0, -.62, 0), radius, field.tint);
                if (t >= 0) field.ring(aim, radius * .8, ParticleTypes.SQUID_INK);
            }
            if (t >= 0) field.disk(attacks.fighters(), aim, radius, 0, 2.4f, false);
            return;
        }
        if (skill == MARK) {
            for (int i = 0; i < points.size(); i++) burst(points.get(i), 1.48, t, 6 * i);
        } else {
            boolean close = skill == PULSE || meleeRead && skill == READ;
            burst(skill == PULSE ? from : aim, close ? 3.25 : 1.65, t, 0);
        }
    }

    private void burst(Vec3 point, double radius, int t, int at) {
        if (t < 0) field.ring(point.add(0, -.65, 0), radius, field.tint);
        if (t == at) {
            field.ring(point, radius, ParticleTypes.CRIT);
            field.disk(attacks.fighters(), point, radius, 0, 3f, skill == PULSE);
        }
    }

    private void guard(int t) {
        if (t < 0) {
            field.line(from.add(side), from.subtract(side), ParticleTypes.CRIT);
            field.line(from, end, field.tint);
        }
        if (t == 0 && guarded) {
            field.line(from, end, ParticleTypes.SWEEP_ATTACK);
            field.strike(attacks.fighters(), from, end, .86, 0, 3.4f);
        }
    }

    private void elements(int t) {
        if (t < 0) {
            field.ring(from, 1.25, new DustParticleOptions(COLORS[tone], .9f));
            return;
        }
        int color = COLORS[tone];
        switch (tone) {
            case 0 -> { if (t % 6 == 0) attacks.fan(from, aim, 3, 9, 0, .43f, color); }
            case 1 -> { if (t == 0 || t == 12) attacks.fan(from.add(side.scale(t == 0 ? 2 : -2)), aim, 6, 16, 0, .27f, color); }
            case 2 -> { if (t % 4 == 0) attacks.fan(from, aim, 4, 22, 28 * Math.sin(t * .26), .23f, color); }
            case 3 -> { if (t == 0 || t == 10) attacks.fan(from, aim, 11, 360.0 / 11, t * 1.6, .29f, color); }
            case 4 -> { if (t % 6 == 0) attacks.fan(aim.add(side.scale(t / 3.0 - 3)).add(0, 4, 0), aim, 3, 20, 0, .26f, color); }
        }
    }

    private void rush(int t) {
        boolean quiet = skill == HUSH;
        if (t < 0) {
            if (quiet) {
                field.boss.playSound(SoundEvents.WOOL_STEP, .8f, 1.1f);
                field.ring(end.add(0, -.6, 0), 2.2, field.tint);
            } else field.line(from, end, field.tint);
            return;
        }
        int moving = quiet ? 16 : skill.active;
        if (!blocked && t < moving) {
            Vec3 before = field.boss.getBoundingBox().getCenter();
            Vec3 next = from.lerp(end, (t + 1.0) / moving);
            Vec3 offset = next.subtract(before);
            if (!quiet || next.distanceToSqr(focus.getBoundingBox().getCenter()) > 1.4 * 1.4)
                blocked = !field.flight.chargeTo(field.boss.position().add(offset));
            else blocked = true;
            Vec3 actual = field.boss.getBoundingBox().getCenter();
            field.dot(field.tint, actual);
            if (!quiet && field.strike(attacks.fighters(), before, actual, .58, 0, 2.8f) && !drained) {
                drained = true;
                drain.run();
            }
        }
        if (quiet && t == moving + 3 && !blocked) burst(end, 2.2, 0, 0);
    }

    private void butterflies(int t) {
        if (t < 0) {
            field.ring(aim, .75, ParticleTypes.CHERRY_LEAVES);
            return;
        }
        if (t % 12 == 0)
            attacks.markFan(shots, from.add(side.scale(2 * (t / 12 - 1))), aim, 3, 25, .18f);
        if (t % 5 == 0) {
            Vec3 target = focus.getBoundingBox().getCenter();
            for (var shot : shots) {
                if (shot.isRemoved() || target.distanceToSqr(shot.position()) < 9) continue;
                Vec3 axis = shot.getDeltaMovement().normalize().lerp(target.subtract(shot.position()).normalize(), .25);
                attacks.turn(shot, shot.position().add(axis), .20f);
            }
        }
    }

    private void portal(int t) {
        Vec3 a = points.getFirst(), b = points.getLast();
        if (t < 0 || t % 3 == 0) {
            field.ring(a, .55, ParticleTypes.REVERSE_PORTAL);
            field.ring(b, .65, ParticleTypes.PORTAL);
            field.line(b, b.lerp(aim, .45), field.tint);
        }
        if (t < 0) return;
        if (t < 10) field.dot(ParticleTypes.END_ROD, from.lerp(a, (t + 1) / 10.0));
        if (t == 10 || t == 20) attacks.fan(b, aim, 6, 12, t == 10 ? 0 : 6, .29f);
    }

    private void wind(int t) {
        if (t < 0 || t % 4 == 0) {
            for (int sign : new int[]{-1, 1}) {
                Vec3 offset = side.scale(sign * 1.75);
                field.line(from.add(offset), end.add(offset), t < 0 ? field.tint : ParticleTypes.SMALL_GUST);
            }
        }
        if (t < 0 || from.distanceToSqr(end) < .01) return;
        var lane = BossSkillField.volume(from, end, 1.75);
        if (t % 9 == 0) attacks.markFan(shots, from, aim, 5, 12, .25f);
        if (t % 3 != 0) return;
        for (var p : attacks.fighters()) {
            if (!field.eligible(p) || !lane.intersects(p.getBoundingBox()) || !field.clear(from, p.getBoundingBox().getCenter())) continue;
            p.push(side.x * .075, 0, side.z * .075);
            p.hurtMarked = true;
        }
        for (var shot : shots) if (!shot.isRemoved() && lane.intersects(shot.getBoundingBox()))
            shot.redirect(shot.getDanmakuMotion().velocity().add(side.scale(.019)));
    }

    private void mirage(int t) {
        if (t < 0) {
            field.line(from, aim, field.tint);
            return;
        }
        if (t == 0 || t == 12) attacks.fan(from, aim, 5, 20, 0, .30f);
        if (t % 2 == 0) for (int i = -3; i <= 3; i += 2) {
            Vec3 fake = from.add(aim.subtract(from).normalize().yRot((float) Math.toRadians(i * 10)).scale(t * .30));
            field.ring(fake, .22, ParticleTypes.PORTAL);
        }
    }

    private void embers(int t) {
        if (t < 0) field.line(from, end, field.tint);
        else {
            Vec3 tip = from.lerp(end, Math.min(1, (t + 1) / 12.0));
            if (t % 2 == 0) field.line(from, tip, ParticleTypes.FLAME);
            field.strike(attacks.fighters(), from, tip, .47, t / 22, 1.8f);
        }
    }

    private void volley(int t) {
        Vec3 other = from.subtract(side.scale(2.6));
        if (t < 0) {
            if (skill == FLANK) {
                field.line(wing, wing.lerp(aim, .5), field.tint);
                field.line(other, other.lerp(aim, .5), field.tint);
            } else if (skill == RING) field.ring(from, 1, field.tint);
            else if (skill == TRAP) field.line(aim.subtract(side.scale(2)), aim.add(side.scale(2)), field.tint);
            else field.line(from, end, field.tint);
            return;
        }
        switch (skill) {
            case LANCE -> {
                if (t == 0 || t == 7) attacks.fan(from, aim, 3, 7, 0, .44f);
            }
            case FLANK -> {
                if (t == 0 || t == 10) attacks.fan(t == 0 ? wing : other, aim, 5, 14, 0, .27f);
            }
            case TRAP -> {
                if (t == 0) for (int i = -2; i <= 2; i++) {
                    var spot = aim.add(side.scale(i * 1.35));
                    attacks.fan(spot.add(0, 3.3, 0), spot, 1, 0, 0, .32f);
                }
            }
            case DELAY -> {
                if (t == 0) {
                    attacks.warn(aim);
                    DuelSound.PIN.play(field.boss);
                }
                if (t == 12) attacks.fan(from, aim, 7, 13, 0, .32f);
            }
            case RING -> {
                if (t == 0 || t == 10) attacks.fan(from, aim, 12, 30, t == 0 ? 15 : 0, .23f);
            }
            default -> throw new IllegalStateException("Unknown volley: " + skill);
        }
    }

    void close() {
        nodes.forEach(Entity::discard);
        nodes.clear();
        if (skill == HUSH) field.boss.setShiftKeyDown(false);
    }
}
