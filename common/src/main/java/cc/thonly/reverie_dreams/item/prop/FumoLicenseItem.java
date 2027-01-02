package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.villager.AbstractSeller;
import cc.thonly.reverie_dreams.entity.villager.FumoSeller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class FumoLicenseItem extends Item {
    public FumoLicenseItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
        return entity instanceof Villager villager
                ? AbstractSeller.convert(villager, user, hand, stack, FumoSeller::new)
                : InteractionResult.PASS;
    }
}
