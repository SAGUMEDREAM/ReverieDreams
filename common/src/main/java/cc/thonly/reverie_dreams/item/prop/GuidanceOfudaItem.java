package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.block.entity.PlacedOfudaBlockEntity;
import cc.thonly.reverie_dreams.block.props.PlacedOfudaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** A route is shared by binding a stack to an existing paper; no global waypoint registry. */
public final class GuidanceOfudaItem extends BlockItem {
    private static final String CHANNEL = "reverie_dreams:ofuda_route";
    public static final int SEARCH_RADIUS = 48;
    public GuidanceOfudaItem(Block block, Properties properties) { super(block, properties); }
    public static UUID channel(ItemStack stack, UUID fallback) {
        UUID parsed = PlacedOfudaBlockEntity.uuid(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(CHANNEL, ""));
        return parsed == null ? fallback : parsed;
    }
    public static void bind(ItemStack stack, UUID channel) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(CHANNEL, channel.toString()));
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()
                && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof PlacedOfudaBlockEntity marker
                && marker.kind() == PlacedOfudaBlock.Kind.GUIDANCE) {
            if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
            if (!marker.active() || marker.channel() == null) return InteractionResult.FAIL;
            bind(context.getItemInHand(), marker.channel());
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.ofuda.bound"));
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.useOn(context);
    }
    public static List<PlacedOfudaBlockEntity> markers(ServerLevel level, BlockPos center, UUID channel) {
        List<PlacedOfudaBlockEntity> result = new ArrayList<>();
        for (int x = (center.getX() - SEARCH_RADIUS) >> 4; x <= (center.getX() + SEARCH_RADIUS) >> 4; x++)
            for (int z = (center.getZ() - SEARCH_RADIUS) >> 4; z <= (center.getZ() + SEARCH_RADIUS) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values())
                    if (entity instanceof PlacedOfudaBlockEntity marker && marker.kind() == PlacedOfudaBlock.Kind.GUIDANCE
                            && marker.active() && channel.equals(marker.channel())
                            && marker.getBlockPos().distSqr(center) <= SEARCH_RADIUS * SEARCH_RADIUS) result.add(marker);
            }
        result.sort(Comparator.comparingLong(PlacedOfudaBlockEntity::placedAt).thenComparingLong(marker -> marker.getBlockPos().asLong()));
        return result;
    }
    public static PlacedOfudaBlockEntity destination(List<PlacedOfudaBlockEntity> markers, Vec3 origin, boolean reverse) {
        if (markers.isEmpty()) return null;
        var closest = Collections.min(markers, Comparator.comparingDouble(marker -> Vec3.atCenterOf(marker.getBlockPos()).distanceToSqr(origin)));
        int index = markers.indexOf(closest);
        if (Vec3.atCenterOf(closest.getBlockPos()).distanceToSqr(origin) < 9) {
            int next = index + (reverse ? -1 : 1);
            return next >= 0 && next < markers.size() ? markers.get(next) : null;
        }
        return closest;
    }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        var target = destination(markers(server, player.blockPosition(), channel(stack, player.getUUID())), player.position(), player.isShiftKeyDown());
        if (target == null) {
            player.sendOverlayMessage(Component.translatable("message.reverie_dreams.ofuda.no_route"));
            return InteractionResult.FAIL;
        }
        Vec3 start = player.getEyePosition();
        Vec3 end = Vec3.atCenterOf(target.getBlockPos());
        Vec3 delta = end.subtract(start);
        Vec3 step = delta.normalize().scale(0.5);
        for (int i = 1; i <= Math.min(32, (int) (delta.length() * 2)); i++) {
            Vec3 point = start.add(step.scale(i));
            // Only this player sees their guidance trail.
            if (player instanceof ServerPlayer viewer)
                server.sendParticles(viewer, ParticleTypes.END_ROD, false, false, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        player.sendOverlayMessage(Component.translatable("message.reverie_dreams.ofuda.route", Math.round(delta.length())));
        player.getCooldowns().addCooldown(stack, 20);
        return InteractionResult.SUCCESS_SERVER;
    }
}
