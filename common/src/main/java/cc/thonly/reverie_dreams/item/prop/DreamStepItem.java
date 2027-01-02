package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.world.dream.DreamStepState;
import cc.thonly.reverie_dreams.world.dream.DreamRewards;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

public class DreamStepItem extends Item {
    // Only a live jump can be retraced. Never persist a destination on a tradable item.
    private record Echo(ItemStack source, ResourceKey<Level> level, Vec3 origin, long expires) {}
    private static final Map<ServerPlayer, Echo> ECHOES = new WeakHashMap<>();
    private final boolean directed;
    public DreamStepItem(Properties properties) {
        this(properties, false);
    }
    public DreamStepItem(Properties properties, boolean directed) {
        super(properties);
        this.directed = directed;
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player) || !(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        DreamStepState state = (DreamStepState) player;
        if (state.reverie_dreams$hasUsedDreamStep()) {
            if (player.isShiftKeyDown() && !player.onGround() && !restricted(player) && DreamRewards.enhanced(stack)) {
                return retrace(server, player, stack);
            }
            player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream_step.used"), true);
            return InteractionResult.FAIL;
        }
        if (player.onGround() || restricted(player)) {
            player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream_step.air_only"), true);
            return InteractionResult.FAIL;
        }
        Vec3 velocity = player.getDeltaMovement();
        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(velocity.x, 0, velocity.z)
                .add(new Vec3(look.x, 0, look.z).normalize().scale(0.25));
        if (directed) {
            Vec3 direction = new Vec3(look.x, 0, look.z);
            if (direction.lengthSqr() > 1.0E-6)
                horizontal = direction.normalize().scale(Math.min(0.7, Math.hypot(velocity.x, velocity.z) + 0.25));
        }
        if (horizontal.lengthSqr() > 0.7 * 0.7) {
            horizontal = horizontal.normalize().scale(0.7);
        }
        player.setDeltaMovement(horizontal.x, Math.min(0.6, Math.max(0, velocity.y) + 0.42), horizontal.z);
        player.hurtMarked = true;
        state.reverie_dreams$setUsedDreamStep(true);
        if (DreamRewards.enhanced(stack)) {
            ECHOES.put(player, new Echo(stack, server.dimension(), player.position(), server.getGameTime() + 30));
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.echo_ready"));
        }
        player.getCooldowns().addCooldown(stack, ECHOES.containsKey(player) ? 4 : 20);
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.35F);
        server.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 8, 0.2, 0.03, 0.2, 0.01);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        return player == null ? InteractionResult.PASS : use(context.getLevel(), player, context.getHand());
    }

    public static void recoverOnLanding(ServerPlayer player) {
        Echo echo = ECHOES.get(player);
        if (echo != null && (player.onGround() || restricted(player) || !player.level().dimension().equals(echo.level())
                || player.level().getGameTime() > echo.expires())) ECHOES.remove(player);
        DreamStepState state = (DreamStepState) player;
        if (state.reverie_dreams$hasUsedDreamStep() && player.onGround() && !restricted(player)
                && !player.level().noBlockCollision(player, player.getBoundingBox().move(0, -0.05, 0))) {
            state.reverie_dreams$setUsedDreamStep(false);
        }
    }

    private static InteractionResult retrace(ServerLevel level, ServerPlayer player, ItemStack stack) {
        Echo echo = ECHOES.get(player);
        if (echo == null || echo.source() != stack || !echo.level().equals(level.dimension())
                || level.getGameTime() > echo.expires() || echo.origin().distanceToSqr(player.position()) > 16 * 16) {
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.echo_lost"));
            return InteractionResult.FAIL;
        }
        Vec3 origin = echo.origin();
        Vec3 path = origin.subtract(player.position());
        var landing = player.getBoundingBox().move(path);
        if (!level.getWorldBorder().isWithinBounds(landing)
                || !level.isLoaded(BlockPos.containing(origin))
                || !level.noBlockCollision(player, player.getBoundingBox().expandTowards(path))
                || level.containsAnyLiquid(landing)) {
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.echo_blocked"));
            return InteractionResult.FAIL;
        }
        double fall = player.fallDistance;
        Vec3 velocity = player.getDeltaMovement();
        if (!player.teleportTo(level, origin.x, origin.y, origin.z, EnumSet.noneOf(Relative.class),
                player.getYRot(), player.getXRot(), true)) return InteractionResult.FAIL;
        ECHOES.remove(player);
        player.fallDistance = fall;
        player.setDeltaMovement(0, Math.min(0, velocity.y), 0);
        player.hurtMarked = true;
        player.getCooldowns().addCooldown(stack, 20);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, .6f, .9f);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean restricted(ServerPlayer player) {
        return !player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.noPhysics
                || player.isPassenger() || player.isFallFlying() || player.isInWater() || player.isInLava()
                || player.onClimbable() || player.isSleeping();
    }
}
