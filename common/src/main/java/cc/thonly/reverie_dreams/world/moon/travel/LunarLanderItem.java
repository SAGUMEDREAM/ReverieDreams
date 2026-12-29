package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class LunarLanderItem extends Item {
    public LunarLanderItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP || !DreamTravel.canDream(context.getLevel())) return InteractionResult.FAIL;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var pos = context.getClickedPos().above();
        if (!(context.getPlayer() instanceof ServerPlayer player) || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())) return InteractionResult.FAIL;
        var rocket = LunarLander.parked(level, pos);
        if (rocket == null || !level.addFreshEntity(rocket)) {
            LunarRoutes.tell(player, "blocked");
            return InteractionResult.FAIL;
        }
        context.getItemInHand().consume(1, player);
        LunarRoutes.tell(player, "fuel");
        return InteractionResult.SUCCESS_SERVER;
    }
}
