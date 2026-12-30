package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

/** The drum faces south across the clearing. Its red boss and the fire match the template's function points. */
public final class TanukiFeast {
    private static final BlockPos DRUM = new BlockPos(8812, 674, 3678);
    private static final BlockPos FIRE = new BlockPos(8812, 672, 3685);

    private TanukiFeast() {}

    private static boolean active(ServerLevel level) {
        if (!GensokyoWorlds.isGensokyo(level)
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                || !generator.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP)
                || !level.hasChunkAt(FIRE) || !level.hasChunkAt(DRUM)) return false;
        var fire = level.getBlockState(FIRE);
        return fire.is(Blocks.CAMPFIRE) && fire.getValue(CampfireBlock.LIT)
                && level.getBlockState(DRUM).is(Blocks.RED_TERRACOTTA)
                && level.getBlockState(DRUM.below()).is(Blocks.SMOOTH_SANDSTONE);
    }

    private static boolean fullMoon(ServerLevel level) {
        return level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, FIRE) == MoonPhase.FULL_MOON
                && level.canSeeSky(FIRE.above());
    }

    // A single procession per loaded clearing, even when several players are watching.
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 4 != 0 || !GensokyoFeature.isEnabled()) return;
        var level = GensokyoWorlds.getLevel(server);
        if (level == null || !level.isDarkOutside() || !active(level)) return;

        int phase = Math.floorMod(server.getTickCount(), 160);
        boolean audience = false;
        for (var player : level.players()) {
            if (player.blockPosition().distSqr(FIRE) >= 32 * 32) continue;
            audience = true;
            procession(level, player, phase);
        }
        if (audience && (phase == 0 || phase == 12) && fullMoon(level)) {
            level.playSound(null, DRUM, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.AMBIENT,
                    .8F, phase == 0 ? .7F : .93F);
        }
    }

    private static void procession(ServerLevel level, ServerPlayer player, int phase) {
        // Keep the lights along the east verge and out of the viewer's face on the way in.
        for (int i = 0; i < 5; i++) {
            double offset = 14 - (phase + 32 * i) % 160 / 12.0;
            double x = FIRE.getX() + .5 + Math.min(5.65, offset * .65) + .3 * Math.sin(offset * .7);
            double y = FIRE.getY() + .15 + .18 * Math.sin(phase * .12 + i);
            double z = FIRE.getZ() + .5 + offset;
            if (player.getEyePosition().distanceToSqr(x, y, z) < 4) continue;
            level.sendParticles(player, ParticleTypes.FLAME, false, false, x, y, z, 2, .055, .07, .055, .002);
        }
    }

    public static InteractionResult strike(Player player, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || face != Direction.SOUTH || pos.getZ() != DRUM.getZ()
                || Math.abs(pos.getX() - DRUM.getX()) > 1 || Math.abs(pos.getY() - DRUM.getY()) > 1
                || !(player instanceof ServerPlayer visitor) || visitor.isSpectator() || !visitor.isAlive()
                || !visitor.getMainHandItem().isEmpty() || visitor.isShiftKeyDown()) return InteractionResult.PASS;
        var level = visitor.level();
        if (!active(level) || !pos.equals(DRUM) && !level.getBlockState(pos).is(Blocks.SMOOTH_SANDSTONE))
            return InteractionResult.PASS;

        level.playSound(null, DRUM, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 1.2F, .8F);
        if (level.isDarkOutside()) {
            boolean full = fullMoon(level);
            visitor.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60));
            if (full) visitor.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 60));
            level.sendParticles(full ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.FLAME,
                    FIRE.getX() + .5, FIRE.getY() + .8, FIRE.getZ() + .5, 28, .65, .35, .65, .08);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
