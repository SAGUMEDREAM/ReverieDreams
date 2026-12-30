package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.block.behavior.BukkitBlockBehavior;
import net.momirealms.craftengine.bukkit.util.DirectionUtils;
import net.momirealms.craftengine.core.block.BlockDefinition;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.block.behavior.BlockBehaviorFactory;
import net.momirealms.craftengine.core.block.property.Property;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.util.Direction;
import net.momirealms.craftengine.core.world.context.BlockPlaceContext;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

final class BoundaryStatue extends BukkitBlockBehavior {
    private final Property<Direction> facing;
    private final Property<Boolean> lit;

    BoundaryStatue(BlockDefinition block) {
        super(block);
        facing = BlockBehaviorFactory.getProperty("facing", block, "facing", Direction.class);
        lit = BlockBehaviorFactory.getProperty("lit", block, "lit", Boolean.class);
    }

    @Override public ImmutableBlockState updateStateForPlacement(BlockPlaceContext context, ImmutableBlockState state) {
        return state.with(facing, context.getHorizontalDirection().opposite()).with(lit, false);
    }

    @Override public InteractionResult useOnBlock(UseOnContext context, ImmutableBlockState state) {
        return activate(context);
    }

    @Override public InteractionResult useWithoutItem(UseOnContext context, ImmutableBlockState state) {
        return activate(context);
    }

    private InteractionResult activate(UseOnContext context) {
        if (!OfudaModule.enabled() || context.getPlayer() == null || context.getHand() != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        var player = (Player) context.getPlayer().platformPlayer();
        var pos = context.getClickedPos();
        var block = player.getWorld().getBlockAt(pos.x(), pos.y(), pos.z());
        return OfudaModule.instance().travel.activate(player, block, true)
                ? InteractionResult.SUCCESS_AND_CANCEL : InteractionResult.PASS;
    }

    // CE may compose this with built-in behaviors. The owner and its properties identify the block.
    private static ImmutableBlockState state(Block block) {
        var state = CraftEngineBlocks.getCustomBlockState(block);
        return state != null && state.owner().value() == CraftEngineBlocks.byId(Ids.key("boundary_statue")) ? state : null;
    }

    static boolean present(Block block, boolean requireLit) {
        var state = state(block);
        return state != null && (!requireLit || state.get(state.<Boolean>getProperty("lit")));
    }

    static boolean light(Block block) {
        var state = state(block);
        if (state == null) return false;
        var next = state.with(state.<Boolean>getProperty("lit"), true);
        block.setBlockData(CraftEngineBlocks.getBukkitBlockData(next), true);
        return present(block, true);
    }

    static boolean install(Block block, BlockFace facing) {
        var definition = CraftEngineBlocks.byId(Ids.key("boundary_statue"));
        if (definition == null) return false;
        var state = definition.defaultState();
        var next = state.with(state.<Direction>getProperty("facing"), DirectionUtils.toDirection(facing))
                .with(state.<Boolean>getProperty("lit"), true);
        return CraftEngineBlocks.place(block.getLocation(), next, true) && present(block, true);
    }
}
