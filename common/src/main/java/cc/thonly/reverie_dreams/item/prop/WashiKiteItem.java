package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.WashiKite;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class WashiKiteItem extends Item {
    public WashiKiteItem(Properties properties) { super(properties); }

    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (player.isInWater() || player.isSpectator() || player.isUsingItem()) return InteractionResult.FAIL;
        if (world instanceof ServerLevel server) {
            var kite = new WashiKite(RDEntityTypes.WASHI_KITE.get(), server);
            if (!kite.launch(player) || !server.addFreshEntity(kite)) return InteractionResult.FAIL;
            if (player instanceof ServerPlayer owner)
                owner.sendOverlayMessage(Component.translatable("tengu.reverie_dreams.kite"));
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
}
