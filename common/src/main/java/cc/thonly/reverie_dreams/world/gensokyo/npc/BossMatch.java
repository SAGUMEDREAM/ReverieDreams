package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One private exhibition. Only the paired actors exchange damage, even when the viewer walks between them. */
final class BossMatch {
    static final int SECONDS = 90;
    private static final int COUNTDOWN = 60;
    private static final int ART_INTERVAL = BossArtFrame.ACTIVE + BossArtFrame.REST + 36;
    private final ServerPlayer viewer;
    private final BlockPos viewpoint;
    private final Vec3 center;
    private final BossMatchFighter first, second;
    private final ResidentPrototype.ArenaConnection connection;
    private final int entered;
    private final boolean opensFirst;
    private int age = -COUNTDOWN;
    private int celebration;
    private boolean ready;

    BossMatch(ServerPlayer viewer, ArenaPool.Lease lease, ArenaRequest.Match request, BlockPos viewpoint) {
        this.viewer = viewer;
        this.viewpoint = viewpoint;
        var level = viewer.level();
        entered = level.getServer().getTickCount();
        connection = (ResidentPrototype.ArenaConnection) viewer.connection;
        var a = create(level, lease.target());
        var b = create(level, lease.spawn());
        center = a.getBoundingBox().getCenter().lerp(b.getBoundingBox().getCenter(), .5);
        first = new BossMatchFighter(viewer, lease.bounds(), a, b, request.first(), BossEvent.BossBarColor.RED);
        second = new BossMatchFighter(viewer, lease.bounds(), b, a, request.second(), BossEvent.BossBarColor.BLUE);
        opensFirst = level.getRandom().nextBoolean();
    }

    private static ArenaOpponent create(ServerLevel level, BlockPos pos) {
        var actor = RDEntityTypes.NPC_PROTOTYPE_TARGET.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (actor == null) throw new IllegalStateException("Could not create arena opponent in " + level.dimension());
        actor.setNoGravity(true);
        actor.setPos(Vec3.atBottomCenterOf(pos));
        return actor;
    }

    Vec3 center() { return center; }
    BlockPos viewpoint() { return viewpoint; }

    // Look across the duel axis. A template may have a narrow balcony on only one side.
    static BlockPos viewpoint(ServerLevel level, ArenaPool.Lease lease, ServerPlayer player) {
        var a = Vec3.atBottomCenterOf(lease.target()).add(0, 1, 0);
        var b = Vec3.atBottomCenterOf(lease.spawn()).add(0, 1, 0);
        var middle = a.lerp(b, .5);
        var axis = b.subtract(a).multiply(1, 0, 1).normalize();
        if (axis.lengthSqr() < .01 || !visible(level, player, a, b)) return null;
        var side = new Vec3(axis.z, 0, -axis.x);
        int radius = Math.clamp((int) Math.ceil(a.distanceTo(b) * .9), 6, 12);
        for (int distance = radius; distance >= 2; distance--) {
            for (int sign : new int[]{1, -1}) {
                var edge = middle.add(side.scale(sign * distance));
                for (int along : new int[]{0, 2, -2, 4, -4}) {
                    var base = BlockPos.containing(edge.add(axis.scale(along)));
                    for (int dy : new int[]{0, -1, 1, -2}) {
                        var pos = base.offset(0, dy, 0);
                        var feet = Vec3.atBottomCenterOf(pos);
                        var eyes = feet.add(0, player.getEyeHeight(), 0);
                        if (!lease.bounds().contains(feet) || !lease.bounds().contains(eyes)
                                || !level.hasChunkAt(pos) || !BossStageCopy.safe(level, pos)
                                || !level.getFluidState(pos.below()).isEmpty()) continue;
                        if (visible(level, player, eyes, a) && visible(level, player, eyes, b)) return pos;
                    }
                }
            }
        }
        return null;
    }

    private static boolean visible(ServerLevel level, ServerPlayer player, Vec3 a, Vec3 b) {
        return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    boolean open() {
        boolean opened = false;
        try {
            if (!first.spawn() || !second.spawn()) return false;
            connection.reverie_dreams$awaitArenaLoad();
            opened = true;
            return true;
        } finally {
            if (!opened) close();
        }
    }

    boolean owns(Entity entity) { return entity == first.actor || entity == second.actor; }

    boolean tick() {
        if (celebration > 0) return --celebration > 0;
        if (!first.actor.isAlive() || !second.actor.isAlive()) {
            viewer.sendSystemMessage(Component.literal("选手离场，本场对战中止。"));
            return false;
        }
        if (!ready) {
            if (!connection.reverie_dreams$arenaReady()) {
                if (viewer.level().getServer().getTickCount() - entered < SpellChallenge.LOAD_TIMEOUT) return true;
                viewer.sendSystemMessage(Component.literal("观战加载超时，已取消对战。"));
                return false;
            }
            first.start();
            second.start();
            ready = true;
        }
        if (age < 0) {
            if (age % 20 == 0) viewer.sendOverlayMessage(Component.literal("开战倒计时  " + (-age / 20)));
        } else if (!finished()) {
            if (age % 20 == 0) viewer.sendOverlayMessage(Component.literal(
                    age == 0 ? "开战！" : "斗蛐蛐  ·  剩余 " + (SECONDS - age / 20) + " 秒"));
            // The client has one drawing layer. Alternate solos while the other side continues attacking.
            if (age >= 48 && (age - 48) % ART_INTERVAL == 0) {
                boolean even = ((age - 48) / ART_INTERVAL & 1) == 0;
                (even == opensFirst ? first : second).perform();
            }
            first.tick();
            if (!first.actor.broken() && !second.actor.broken()) second.tick();
            first.updateBar();
            second.updateBar();
        }
        if (finished()) {
            var result = Component.literal(age >= SECONDS * 20 ? "时间到  ·  " : "决胜  ·  ")
                    .withStyle(ChatFormatting.GOLD);
            int comparison = Float.compare(first.remaining(), second.remaining());
            if (comparison == 0) result.append("平局");
            else result.append((comparison > 0 ? first : second).name()).append(" 获胜！");
            first.finish(comparison > 0);
            second.finish(comparison < 0);
            viewer.sendSystemMessage(result.append("  ").append(first.summary()).append("  /  ").append(second.summary()));
            celebration = 40;
            return true;
        }
        age++;
        return true;
    }

    private boolean finished() {
        return age >= SECONDS * 20 || first.actor.broken() || second.actor.broken();
    }

    void close() {
        first.close();
        second.close();
    }
}
