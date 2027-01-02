package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;

public final class KogasaUmbrella extends SwordItem {
    public KogasaUmbrella(Properties properties) {
        super(ToolMaterial.DIAMOND, 3, -2.4F, properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return toggle(level, player, hand, true);
    }

    // Only the open form belongs to the back slot. Both forms share the same damage range.
    public static final class Open extends Item {
        public Open(Properties properties) {
            super(properties.durability(ToolMaterial.DIAMOND.durability()));
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return toggle(level, player, hand, false);
        }
    }

    private static InteractionResult toggle(Level level, Player player, InteractionHand hand, boolean opening) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        var target = opening ? RDItems.KOGASA_UMBRELLA_OPEN : RDItems.KOGASA_UMBRELLA;
        // Keep stack changes (damage, name, enchantments), letting the target supply its own defaults.
        var result = player.getItemInHand(hand).transmuteCopy(target.asItem());
        if (!level.isClientSide()) {
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    SoundSource.PLAYERS, 0.8F, opening ? 1.3F : 0.8F);
        }
        return InteractionResult.SUCCESS.heldItemTransformedTo(result);
    }
}
