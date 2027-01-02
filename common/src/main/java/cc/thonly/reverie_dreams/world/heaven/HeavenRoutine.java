package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.block.base.FruitLeavesBlock;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Activity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** One short excursion between two legs of the original walk. No tickets or persistent reservations. */
final class HeavenRoutine {
    private enum Phase { PATROL, OUTBOUND, WAITING, BUSY, RETURNING }

    private final HeavenDweller actor;
    private Phase phase = Phase.PATROL;
    private HeavenOuting outing;
    private BlockPos origin;
    private int deadline;
    private int retryAt;
    private int nextHarvest;
    private int returnAttempts;

    HeavenRoutine(HeavenDweller actor) {
        this.actor = actor;
    }

    boolean depart(ServerLevel level) {
        if (actor.tickCount < retryAt || !actor.getMainHandItem().isEmpty()) return false;
        var preference = HeavenOuting.preference(actor.site(), level.getOverworldClockTime());
        if (preference == Activity.WALK || preference == Activity.PICK && actor.tickCount < nextHarvest) return false;
        retryAt = actor.tickCount + (preference == Activity.PICK ? 1200 : 160);
        int attempts = 0;
        for (var visit : HeavenOuting.choices(level, actor, preference)) {
            if (!visit.available(level) || visit.partner() != null && !(level.getEntity(visit.partner().id) instanceof HeavenDweller))
                continue;
            if (++attempts > 5) break;
            if (!walkTo(level, visit.stand())) continue;
            origin = actor.blockPosition();
            outing = visit;
            phase = Phase.OUTBOUND;
            returnAttempts = 0;
            deadline = actor.tickCount + 660;
            return true;
        }
        return false;
    }

    private boolean walkTo(ServerLevel level, BlockPos goal) {
        if (!HeavenOuting.walkable(level, goal)) return false;
        if (at(goal)) return true;
        var nav = actor.getNavigation();
        var path = nav.createPath(goal, 0);
        return HeavenDweller.complete(path, goal, step -> HeavenOuting.walkable(level, step)) && nav.moveTo(path, .98);
    }

    private boolean at(BlockPos goal) {
        return actor.onGround() && actor.distanceToSqr(goal.getBottomCenter()) < .81;
    }

    boolean tick(ServerLevel level) {
        if (phase == Phase.PATROL) return false;
        if (actor.isInWater() || actor.getY() < HeavenTerrain.SEA || actor.getY() > HeavenTerrain.MEADOW + 10) {
            actor.discard();
            return true;
        }
        if (phase == Phase.RETURNING) {
            returnToPatrol(level);
            return true;
        }
        if (actor.activity() == Activity.EAT) {
            if (!actor.isUsingItem() || actor.activityTicks() > HeavenDweller.EAT_TICKS + 4) leave();
            return true;
        }
        if (HeavenOuting.preference(actor.site(), level.getOverworldClockTime()) != outing.activity()
                || !outing.available(level) || phase != Phase.BUSY && actor.tickCount >= deadline) {
            leave();
            return true;
        }
        if (phase == Phase.OUTBOUND) {
            // Navigation can finish during the last one-block descent. Let gravity finish it.
            if (moving(level) || !actor.onGround()) return true;
            if (!at(outing.stand())) {
                leave();
                return true;
            }
            phase = Phase.WAITING;
            deadline = actor.tickCount + 540;
        }
        if (!at(outing.stand())) {
            leave();
            return true;
        }
        var target = outing.focus().getCenter();
        if (outing.partner() != null) {
            if (!(level.getEntity(outing.partner().id) instanceof HeavenDweller other)
                    || !other.isAlive() || other.isNoAi()) {
                leave();
                return true;
            }
            if (outing.activity() == Activity.CHAT) target = other.getEyePosition();
            if (phase == Phase.WAITING) {
                face(target);
                var peer = other.routine;
                if (peer.phase != Phase.WAITING || peer.outing.partner() != actor.site()
                        || !peer.at(peer.outing.stand()) || !peer.outing.available(level)) return true;
                // Both clients derive the same turn from one shared world tick, including late arrivals.
                peer.begin();
                begin();
            } else if (other.activity() != outing.activity()) {
                leave();
                return true;
            }
        } else if (phase == Phase.WAITING) {
            begin();
        }
        perform(level, target);
        return true;
    }

    private boolean moving(ServerLevel level) {
        var nav = actor.getNavigation();
        if (nav.isDone()) return false;
        if (HeavenOuting.walkable(level, nav.getPath().getNextNodePos())) return true;
        nav.stop();
        return false;
    }

    private void begin() {
        phase = Phase.BUSY;
        actor.beginActivity(outing.activity(), outing.focus());
        if (outing.activity() == Activity.FISH) {
            actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
            actor.playSound(SoundEvents.FISHING_BOBBER_THROW, .35F, 1F);
        }
    }

    private void face(Vec3 target) {
        actor.getLookControl().setLookAt(target.x, target.y, target.z, 15F, 50F);
    }

    private void perform(ServerLevel level, Vec3 target) {
        int age = actor.activityTicks();
        face(target);
        switch (actor.activity()) {
            case GO -> {
                HeavenGo.play(level, actor, outing.focus(), age);
                if (age >= 520) leave();
            }
            case CHAT -> {
                // Take turns gesturing. Neither resident opens a dialogue or blocks the passage.
                if (actor.chatGestureOffset() == 0) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, actor.getX(), actor.getEyeY() + .46,
                            actor.getZ(), 2, .18, .04, .18, .01);
                }
                if (age >= 400) leave();
            }
            case FLOWERS -> {
                if (age == 34) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.x, target.y + .36, target.z,
                        3, .14, .08, .14, .01);
                if (age >= actor.site().pause + 80) leave();
            }
            case FISH -> {
                int cycle = age % HeavenDweller.FISH_PERIOD;
                if (cycle == HeavenDweller.FISH_PERIOD - HeavenDweller.FISH_LIFT) {
                    level.playSound(null, outing.focus(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, .4F, 1F);
                    level.sendParticles(ParticleTypes.SPLASH, target.x, target.y + .47, target.z, 12, .12, .04, .12, .08);
                } else if (cycle % 12 == 0) {
                    level.sendParticles(ParticleTypes.FISHING, target.x, target.y + .42, target.z, 2, .06, 0, .06, .01);
                }
                if (age >= 4 * HeavenDweller.FISH_PERIOD) {
                    actor.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, .3F, 1F);
                    leave();
                }
            }
            case PICK -> {
                if (age >= HeavenDweller.PICK_TICKS) harvest(level);
            }
            default -> leave();
        }
    }

    private void harvest(ServerLevel level) {
        var leaf = outing.focus();
        // available() just rechecked the loaded, ripe, non-persistent leaf and mobGriefing.
        var picked = level.getBlockState(leaf).setValue(FruitLeavesBlock.AGE_PROPERTY, 1);
        if (!level.setBlock(leaf, picked, Block.UPDATE_CLIENTS)) {
            leave();
            return;
        }
        nextHarvest = actor.tickCount + 24000;
        level.playSound(null, leaf, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, .55F, 1F);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, leaf.getX() + .5, leaf.getY() - .1, leaf.getZ() + .5,
                6, .2, .12, .2, .02);
        actor.beginActivity(Activity.EAT, leaf);
        actor.setItemInHand(InteractionHand.MAIN_HAND, RDItems.CELESTIAL_PEACH.toStack());
        actor.startUsingItem(InteractionHand.MAIN_HAND);
    }

    private void leave() {
        actor.getNavigation().stop();
        if (actor.activity() == Activity.EAT) actor.stopUsingItem();
        if (actor.activity() == Activity.FISH || actor.activity() == Activity.EAT)
            actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        actor.beginActivity(Activity.WALK, BlockPos.ZERO);
        phase = Phase.RETURNING;
        deadline = actor.tickCount + 640;
        retryAt = actor.tickCount;
    }

    private void returnToPatrol(ServerLevel level) {
        if (actor.tickCount > deadline) {
            actor.discard();
            return;
        }
        if (moving(level) || !actor.onGround() || actor.tickCount < retryAt) return;
        if (at(origin) && actor.site().chunk.contains(actor.blockPosition())) {
            phase = Phase.PATROL;
            retryAt = actor.tickCount + 180 + actor.getRandom().nextInt(101);
            return;
        }
        // Never teleport through a wall or force-load the previous stop.
        if (++returnAttempts > 3) {
            actor.discard();
            return;
        }
        if (!walkTo(level, origin)) retryAt = actor.tickCount + 20;
    }
}
