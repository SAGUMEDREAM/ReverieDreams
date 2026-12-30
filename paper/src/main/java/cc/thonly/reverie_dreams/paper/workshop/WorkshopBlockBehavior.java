package cc.thonly.reverie_dreams.paper.workshop;

import net.momirealms.craftengine.bukkit.block.behavior.BukkitBlockBehavior;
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
import org.bukkit.entity.Player;
import java.util.Locale;

/** Definition-only behavior. No inventory, clock, or output is shared between placed blocks. */
final class WorkshopBlockBehavior extends BukkitBlockBehavior implements EntityBlock {
    static final BlockBehaviorFactory<WorkshopBlockBehavior> FACTORY = (block, section) ->
            new WorkshopBlockBehavior(block, WorkshopKind.valueOf(
                    section.getNonEmptyString("station").toUpperCase(Locale.ROOT)));

    private final WorkshopKind kind;
    private final Property<Direction> facing;
    private int controllerId;

    private WorkshopBlockBehavior(BlockDefinition block, WorkshopKind kind) {
        super(block);
        this.kind = kind;
        this.facing = BlockBehaviorFactory.getProperty("facing", block, "facing", Direction.class);
    }

    @Override
    public BlockEntityController createBlockEntityController(BlockEntity entity) {
        return new WorkshopController(entity, kind);
    }

    @Override
    public void initControllerId(int id) { controllerId = id; }

    @Override
    public ImmutableBlockState updateStateForPlacement(BlockPlaceContext context, ImmutableBlockState state) {
        return state.with(facing, context.getHorizontalDirection().opposite());
    }

    @Override
    public InteractionResult useOnBlock(UseOnContext context, ImmutableBlockState state) {
        return interact(context);
    }

    @Override
    public InteractionResult useWithoutItem(UseOnContext context, ImmutableBlockState state) {
        return interact(context);
    }

    private InteractionResult interact(UseOnContext context) {
        if (context.getPlayer() == null || !WorkshopModule.enabled()) return InteractionResult.PASS;
        BlockEntity entity = context.getLevel().storageWorld().getBlockEntityAtIfLoaded(context.getClickedPos());
        if (entity == null) return InteractionResult.FAIL;
        WorkshopController controller = entity.controller.getAt(WorkshopController.class, controllerId);
        if (controller == null) return InteractionResult.FAIL;
        Player player = (Player) context.getPlayer().platformPlayer();
        return WorkshopModule.interact(player, context.getHand(), controller);
    }
}
