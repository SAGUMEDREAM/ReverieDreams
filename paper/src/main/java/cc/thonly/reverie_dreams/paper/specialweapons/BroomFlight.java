package cc.thonly.reverie_dreams.paper.specialweapons;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative movement for an unsaddled carrier. Keep vanilla collision resolution. */
final class BroomFlight {
    private static final DustColorTransitionOptions MAGIC_TRAIL =
            new DustColorTransitionOptions(0x8A2BE2, 0x55FFFF, 1.1f);
    private static final DustColorTransitionOptions SPRINT_TRAIL =
            new DustColorTransitionOptions(0xFFB84D, 0x55FFFF, 1.25f);
    private Vec3 velocity = Vec3.ZERO;
    private Vec3 lastTrailPosition;

    void ride(Pig broom, ServerPlayer rider) {
        var input = rider.getLastClientInput();
        int strafe = (input.left() ? 1 : 0) - (input.right() ? 1 : 0);
        int forward = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        double lift = input.jump() ? 1 : -Math.max(0, forward) * Math.clamp(rider.getXRot() / 90f, -1f, 1f);
        boolean sprint = rider.isSprinting() || input.sprint();
        float speed = (float) broom.getAttributeValue(Attributes.FLYING_SPEED) * (sprint ? 1.8f : 1);
        broom.setRot(rider.getYRot(), rider.getXRot() * .5f);
        broom.setYHeadRot(broom.getYRot());
        broom.setYBodyRot(broom.getYRot());

        // The server's pig travel runs independently. Apply motion once and retain just the post-collision vector.
        var drag = velocity.scale(.8);
        broom.setDeltaMovement(drag.lengthSqr() < 1e-6 ? Vec3.ZERO : drag);
        broom.moveRelative(speed, new Vec3(strafe * .5, lift, forward < 0 ? forward * .25 : forward));
        broom.move(MoverType.SELF, broom.getDeltaMovement());
        velocity = broom.getDeltaMovement();
        broom.setDeltaMovement(Vec3.ZERO);
        if (rider.getVehicle() == broom) {
            broom.positionRider(rider);
            trail(rider.level(), broom, sprint);
        }
    }

    void dismount(Pig broom) {
        broom.setDeltaMovement(velocity);
        velocity = Vec3.ZERO;
        lastTrailPosition = null;
    }

    private void trail(ServerLevel server, Pig broom, boolean sprint) {
        Vec3 here = broom.position();
        int tickCount = broom.tickCount;
        Vec3 velocity = lastTrailPosition == null ? Vec3.ZERO : here.subtract(lastTrailPosition);
        lastTrailPosition = here;
        if (velocity.lengthSqr() < 0.0025) {
            if (tickCount % 5 == 0) {
                server.sendParticles(MAGIC_TRAIL, here.x, here.y + 0.4, here.z, 2, 0.28, 0.05, 0.28, 0);
            }
            return;
        }
        if (tickCount % 2 != 0) return;
        Vec3 direction = velocity.normalize();
        Vec3 tail = here.add(0, 0.38, 0).subtract(direction.scale(0.9));
        double phase = tickCount * (sprint ? 0.7 : 0.55);
        Vec3 right = new Vec3(-direction.z, 0, direction.x).normalize();
        Vec3 point = tail.add(right.scale(Math.cos(phase) * 0.3)).add(0, Math.sin(phase) * 0.14, 0);
        server.sendParticles(sprint ? SPRINT_TRAIL : MAGIC_TRAIL, point.x, point.y, point.z,
                sprint ? 5 : 3, 0.1, 0.05, 0.1, 0);
        if (tickCount % (sprint ? 4 : 8) == 0) {
            Vec3 streak = tail.subtract(direction.scale(sprint ? 1.35 : 0.6));
            server.sendParticles(ParticleTypes.END_ROD, streak.x, streak.y, streak.z, 2, 0.08, 0.06, 0.08, 0.01);
        }
    }
}
