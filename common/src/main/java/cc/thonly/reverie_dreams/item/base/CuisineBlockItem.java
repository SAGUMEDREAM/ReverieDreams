package cc.thonly.reverie_dreams.item.base;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public final class CuisineBlockItem extends BlockItem {
    public CuisineBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player != null && !context.isSecondaryUseActive()) {
            return use(context.getLevel(), player, context.getHand());
        }
        // BlockItem.useOn falls back to eating when placement fails.
        return place(new BlockPlaceContext(context));
    }
}
