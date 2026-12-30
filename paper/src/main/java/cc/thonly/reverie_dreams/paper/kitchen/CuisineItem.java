package cc.thonly.reverie_dreams.paper.kitchen;

import net.momirealms.craftengine.bukkit.item.behavior.BlockItemBehavior;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.util.Key;
import net.momirealms.craftengine.core.world.context.UseOnContext;

/** Ordinary use is the native food component. Only secondary use can place the matching dish. */
final class CuisineItem extends BlockItemBehavior {
    CuisineItem(Key item) { super(item); }

    @Override public InteractionResult useOnBlock(UseOnContext context) {
        if (context.getPlayer() != null && !context.isSecondaryUseActive()) return InteractionResult.PASS;
        var placed = super.useOnBlock(context);
        // Vanilla BlockItem would fall back to eating on failed placement. CuisineBlockItem forbids it.
        return placed == InteractionResult.PASS ? InteractionResult.FAIL : placed;
    }
}
