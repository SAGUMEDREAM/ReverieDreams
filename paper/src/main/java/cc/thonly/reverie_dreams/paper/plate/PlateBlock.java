package cc.thonly.reverie_dreams.paper.plate;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.momirealms.craftengine.bukkit.block.behavior.BukkitBlockBehavior;
import net.momirealms.craftengine.bukkit.util.BlockStateUtils;
import net.momirealms.craftengine.core.block.BlockDefinition;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.block.behavior.BlockBehaviorFactory;
import net.momirealms.craftengine.core.block.behavior.EntityBlock;
import net.momirealms.craftengine.core.block.entity.BlockEntity;
import net.momirealms.craftengine.core.block.entity.BlockEntityController;
import net.momirealms.craftengine.core.block.property.Property;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.util.Direction;
import net.momirealms.craftengine.core.world.context.BlockPlaceContext;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Player;

final class PlateBlock extends BukkitBlockBehavior implements EntityBlock {
    final Property<Direction> facing;
    final Property<String> support;
    final Property<Boolean> hasDrink;
    private int controllerId;

    PlateBlock(BlockDefinition definition) {
        super(definition);
        facing = BlockBehaviorFactory.getProperty("facing", definition, "facing", Direction.class);
        support = BlockBehaviorFactory.getProperty("support", definition, "support", String.class);
        hasDrink = BlockBehaviorFactory.getProperty("has_drink", definition, "has_drink", Boolean.class);
    }

    @Override public void initControllerId(int id) { controllerId = id; }

    @Override public BlockEntityController createBlockEntityController(BlockEntity entity) {
        return new PlateController(entity, this);
    }

    static String support(BlockState below) {
        var custom = BlockStateUtils.getNullableCustomBlockState(below);
        var shape = custom == null ? below : (BlockState) custom.visualBlockState().minecraftState();
        if (!(shape.getBlock() instanceof SlabBlock) || shape.getValue(SlabBlock.TYPE) != SlabType.BOTTOM) return "floor";
        return custom != null && custom.owner().value().id().equals(Ids.key("dirt_path_slab")) ? "path" : "slab";
    }

    @Override public ImmutableBlockState updateStateForPlacement(BlockPlaceContext context, ImmutableBlockState state) {
        var world = ((CraftWorld) context.getLevel().platformWorld()).getHandle();
        var pos = context.getClickedPos();
        var below = world.getBlockState(new BlockPos(pos.x(), pos.y() - 1, pos.z()));
        return state.with(facing, context.getHorizontalDirection().opposite()).with(support, support(below)).with(hasDrink, false);
    }

    @Override public Object updateShape(Object block, Object[] args) {
        if (args[updateShape$direction] != net.minecraft.core.Direction.DOWN) return args[0];
        var state = BlockStateUtils.getNullableCustomBlockState(args[0]);
        if (state == null) return args[0];
        var below = (BlockState) args[updateShape$neighborState];
        var next = support(below);
        if (state.get(support).equals(next)) return args[0];
        // Only a raised plate coming off a lower slab requires a full new support face.
        if (next.equals("floor") && !below.isFaceSturdy((BlockGetter) args[updateShape$level],
                ((BlockPos) args[updateShape$blockPos]).below(), net.minecraft.core.Direction.UP)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state.with(support, next).customBlockState().minecraftState();
    }

    @Override public boolean canUseOnBlockIfSecondaryUseActive(UseOnContext context, ImmutableBlockState state) {
        return true;
    }

    @Override public InteractionResult useOnBlock(UseOnContext context, ImmutableBlockState state) {
        return interact(context, state);
    }

    @Override public InteractionResult useWithoutItem(UseOnContext context, ImmutableBlockState state) {
        return interact(context, state);
    }

    private InteractionResult interact(UseOnContext context, ImmutableBlockState state) {
        if (context.getPlayer() == null || !PlateModule.enabled()) return InteractionResult.PASS;
        var pos = context.getClickedPos();
        var entity = context.getLevel().storageWorld().getBlockEntityAtIfLoaded(pos);
        var plate = entity == null ? null : entity.controller.getAt(PlateController.class, controllerId);
        if (plate == null) return InteractionResult.FAIL;
        var hit = context.getClickLocation();
        var right = state.get(facing).counterClockWise();
        double x = (hit.x() - pos.x() - .5) * right.stepX() + (hit.z() - pos.z() - .5) * right.stepZ();
        return plate.use((Player) context.getPlayer().platformPlayer(), context.getHand(), x);
    }
}
