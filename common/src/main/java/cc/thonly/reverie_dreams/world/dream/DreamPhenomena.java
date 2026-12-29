package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;

/** Local phenomena share a clock, but leave no player-built terrain or mobs to clean up. */
public final class DreamPhenomena {
    private static final Map<ServerPlayer, Trail> TRAILS = new WeakHashMap<>();
    private static final int MINUTE = 1200;
    private static final String KEY = "message.reverie_dreams.dream.";

    private static final class Trail {
        final ArrayDeque<Vec3> steps = new ArrayDeque<>();
        long lastSeen;
        Vec3 light;
        int hovering;
    }

    private DreamPhenomena() {}

    public static void initialize() {
        TickEvent.SERVER_POST.register(DreamPhenomena::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0) return;
        ServerLevel level = server.getLevel(RDBuiltinLevels.DREAM_WORLD);
        if (level == null) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            DreamRuinEvents.tick(player);
            if (player.level() != level) continue;
            visit(level, player, level.getGameTime());
        }
    }

    static void visit(ServerLevel level, ServerPlayer player, long time) {
        var trail = TRAILS.computeIfAbsent(player, p -> new Trail());
        var pos = player.position();
        if (time - trail.lastSeen > 10 || !trail.steps.isEmpty() && trail.steps.getLast().distanceToSqr(pos) > 256) {
            trail.steps.clear();
            trail.light = null;
            trail.hovering = 0;
        }
        trail.lastSeen = time;
        trail.steps.addLast(pos);
        var echo = trail.steps.size() > 12 ? trail.steps.removeFirst() : null;
        var feet = player.blockPosition();
        int phase = Math.floorMod(time + Math.floorMod(level.getSeed(), MINUTE * 4), MINUTE * 4) / MINUTE;
        if (DreamNightmareRegions.at(level.getSeed(), feet.getX(), feet.getZ())) {
            // An old footprint remains visible even after its owner has stepped behind cover.
            if (echo != null && echo.distanceToSqr(pos) > 1)
                level.sendParticles(player, ParticleTypes.SOUL, false, false,
                        echo.x, echo.y + .2, echo.z, 2, .1, .2, .1, .015);
            return;
        }
        if (phase == 0) {
            var random = level.getRandom();
            for (int i = 0; i < 5; i++) {
                var drop = pos.add(random.nextDouble()*16-8,random.nextDouble()*3-1,random.nextDouble()*16-8);
                level.sendParticles(player, ParticleTypes.END_ROD, false, false, drop.x, drop.y, drop.z, 0,0,1,0,.16);
            }
        } else if (phase == 1 && feet.getY() >= 62 && feet.getY() <= 76) {
            // The blue plane is a predictable place to catch an updraft. Crouch to bypass it.
            if (!player.isShiftKeyDown() && !player.isPassenger() && !player.isFallFlying()
                    && DreamGridLayout.isGridPosition(level.getSeed(), new BlockPos(feet.getX(),64,feet.getZ()))) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0, true, false));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 45, 2, true, false));
                level.sendParticles(player,ParticleTypes.CLOUD,false,false,pos.x,pos.y,pos.z,2,.5,.15,.5,.03);
            }
        } else if (phase == 2 && echo != null && echo.distanceToSqr(pos) > 2) {
            level.sendParticles(player, ParticleTypes.CHERRY_LEAVES, false, false, echo.x,echo.y+1.2,echo.z,4,.18,.5,.18,0);
        }
        // The star insect imitates the visitor first, then approaches a held fragment.
        if (phase != 3 || !player.getMainHandItem().is(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem())) {
            trail.light = null;
            trail.hovering = 0;
            return;
        }
        if (player.getCooldowns().isOnCooldown(player.getMainHandItem())) return;
        if (trail.light == null) {
            trail.light = pos.add(player.getLookAngle().scale(4)).add(0,1.5,0);
            player.sendOverlayMessage(Component.translatable(KEY+"lure"));
        }
        var target = (player.isShiftKeyDown() ? pos : echo == null ? pos : echo).add(0,1.15,0);
        double angle = time * .065, radius = player.isShiftKeyDown() ? .36 : 2.6;
        target = target.add(Math.cos(angle)*radius, .25*Math.sin(angle*2),Math.sin(angle)*radius);
        trail.light = trail.light.lerp(target, .3);
        Vec3 p = trail.light;
        level.sendParticles(player, ParticleTypes.GLOW, false, false, p.x,p.y,p.z,5,.13,.07,.13,.01);
        if (player.isShiftKeyDown() && player.onGround() && pos.add(0,1,0).distanceToSqr(p)<1) {
            if (++trail.hovering == 10) {
                var seeds = new ItemStack(Items.TORCHFLOWER_SEEDS);
                if (!player.addItem(seeds)) player.drop(seeds,false);
                player.getCooldowns().addCooldown(player.getMainHandItem(), 4 * MINUTE);
                level.playSound(null,feet,SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT,.65F,1.6F);
                trail.light = null;
                trail.hovering = 0;
            }
        } else trail.hovering = 0;
    }
}
