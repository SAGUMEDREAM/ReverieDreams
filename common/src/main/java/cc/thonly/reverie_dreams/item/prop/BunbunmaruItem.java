package cc.thonly.reverie_dreams.item.prop;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.WrittenBookItem;

/** A readable edition. Holding a photo edition also displays its original locked map. */
public final class BunbunmaruItem extends WrittenBookItem {
    public BunbunmaruItem(Properties properties) {
        super(properties);
    }

    @Override public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        if (owner instanceof Player reader && stack.has(DataComponents.MAP_ID)) {
            var picture = MapItem.getSavedData(stack, level);
            if (picture != null && picture.locked) picture.tickCarriedBy(reader, stack, null);
        }
    }
}
