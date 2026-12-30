package cc.thonly.reverie_dreams.paper.ofuda;

import net.momirealms.craftengine.bukkit.block.behavior.AbstractCanSurviveBlockBehavior;
import net.momirealms.craftengine.bukkit.util.BlockStateUtils;
import net.momirealms.craftengine.bukkit.util.DirectionUtils;
import net.momirealms.craftengine.bukkit.util.LocationUtils;
import net.momirealms.craftengine.core.block.BlockDefinition;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.block.behavior.BlockBehaviorFactory;
import net.momirealms.craftengine.core.block.behavior.EntityBlock;
import net.momirealms.craftengine.core.block.entity.BlockEntity;
import net.momirealms.craftengine.core.block.entity.BlockEntityController;
import net.momirealms.craftengine.core.block.property.Property;
import net.momirealms.craftengine.core.util.Direction;
import net.momirealms.craftengine.core.world.context.BlockPlaceContext;
import net.momirealms.craftengine.proxy.minecraft.core.BlockPosProxy;
import net.momirealms.craftengine.proxy.minecraft.world.level.BlockGetterProxy;
import net.momirealms.craftengine.proxy.minecraft.world.level.block.SupportTypeProxy;
import net.momirealms.craftengine.proxy.minecraft.world.level.block.state.BlockBehaviourProxy;

/** CE 26.8.2 attachment and redstone hooks. Per-placement data lives on the block entity. */
final class OfudaBlock extends AbstractCanSurviveBlockBehavior implements EntityBlock {
    final Ofuda kind;
    final Property<Direction> facing;
    final Property<Boolean> powered;

    OfudaBlock(BlockDefinition definition) {
        super(definition, 0);
        kind = Ofuda.of(definition.id());
        if (!kind.placed()) throw new IllegalArgumentException("Not a placed ofuda");
        facing = BlockBehaviorFactory.getProperty("facing", definition, "facing", Direction.class);
        powered = BlockBehaviorFactory.getProperty("powered", definition, "powered", Boolean.class);
    }

    @Override public BlockEntityController createBlockEntityController(BlockEntity entity) {
        return new OfudaController(entity, this);
    }

    // There is exactly one controller, with no other behaviors reading the controller index.
    @Override public void initControllerId(int id) {}

    @Override public ImmutableBlockState updateStateForPlacement(BlockPlaceContext context, ImmutableBlockState state) {
        return state.with(facing, context.getClickedFace()).with(powered, false);
    }

    @Override protected boolean canSurvive(Object block, Object state, Object level, Object position) {
        var current = BlockStateUtils.getNullableCustomBlockState(state);
        if (current == null) return false;
        var face = current.get(facing);
        var pos = LocationUtils.fromBlockPos(position);
        var support = BlockPosProxy.INSTANCE.newInstance(pos.x() - face.stepX(), pos.y() - face.stepY(), pos.z() - face.stepZ());
        var below = BlockGetterProxy.INSTANCE.getBlockState(level, support);
        return BlockBehaviourProxy.BlockStateBaseProxy.INSTANCE.isFaceSturdy(below, level, support,
                DirectionUtils.toNMSDirection(face), SupportTypeProxy.FULL);
    }

    @Override public boolean isSignalSource(Object block, Object[] args) { return kind == Ofuda.ALARM; }

    @Override public int getSignal(Object block, Object[] args) {
        if (kind != Ofuda.ALARM) return 0;
        var state = BlockStateUtils.getNullableCustomBlockState(args[0]);
        return state != null && state.get(powered) ? 15 : 0;
    }

    @Override public int getDirectSignal(Object block, Object[] args) {
        if (kind != Ofuda.ALARM) return 0;
        var state = BlockStateUtils.getNullableCustomBlockState(args[0]);
        return state != null && state.get(powered) && state.get(facing) == DirectionUtils.fromNMSDirection(args[3]) ? 15 : 0;
    }
}
