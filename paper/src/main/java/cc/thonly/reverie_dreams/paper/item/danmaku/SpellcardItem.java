package cc.thonly.reverie_dreams.paper.item.danmaku;

import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.core.entity.player.Player;
import net.momirealms.craftengine.core.item.behavior.ItemBehavior;
import net.momirealms.craftengine.core.item.behavior.ItemBehaviorFactory;
import net.momirealms.craftengine.core.world.World;
import net.momirealms.craftengine.core.world.context.InteractEntityContext;
import net.momirealms.craftengine.core.world.context.UseOnContext;
import org.bukkit.craftbukkit.entity.CraftPlayer;

/** Air, block and living entity use all share the server's current stack and cooldown. */
public final class SpellcardItem extends ItemBehavior {
    public static final ItemBehaviorFactory<SpellcardItem> FACTORY = (pack, path, key, config) -> new SpellcardItem();

    @Override public InteractionResult use(World world, Player player, InteractionHand hand) {
        return cast(player, hand);
    }

    @Override public InteractionResult useOnBlock(UseOnContext context) {
        return cast(context.getPlayer(), context.getHand());
    }

    @Override public InteractionResult useOnEntity(InteractEntityContext context) {
        return cast(context.getPlayer(), context.getHand());
    }

    private static InteractionResult cast(Player player, InteractionHand hand) {
        if (player == null || !(player.platformPlayer() instanceof CraftPlayer owner)) return InteractionResult.PASS;
        return PatternItems.cast(owner.getHandle(), hand == InteractionHand.MAIN_HAND
                ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND);
    }
}
