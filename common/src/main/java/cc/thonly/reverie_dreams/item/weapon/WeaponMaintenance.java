package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.item.prop.Sunflower;
import cc.thonly.reverie_dreams.item.prop.TimeStopClock;
import cc.thonly.reverie_dreams.item.prop.VaisravanasPagodaItem;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.stream.Stream;

public final class WeaponMaintenance {
    private WeaponMaintenance() {}

    // Keep the scope explicit. Ordinary tools and weapons still break normally.
    public static boolean keepsBrokenItem(Item item) {
        return item instanceof BaguaFurnace || item instanceof HakureiCane || item instanceof WindBlessingCane
                || item instanceof Gungnir || item instanceof Levatin
                || item instanceof Rokanken || item instanceof Hakuroken || item instanceof PapilioPatternFan
                || item instanceof HoraiDamaNoEdaItem || item instanceof YukaFlowerUmbrella || item instanceof MapleLeafFan
                || item instanceof Ibukiho || item instanceof SwordOfHisou || item instanceof ManpozuchiItem
                || item instanceof NueTrident || item instanceof TrumpetGun || item instanceof TreasureHuntingRod
                || item instanceof DeathScytheItem || item instanceof WeaponOfTheMoon || item instanceof TimeStopClock
                || item instanceof VaisravanasPagodaItem || item instanceof Sunflower;
    }

    public static boolean disabled(ItemStack stack) {
        return stack.isBroken() && keepsBrokenItem(stack.getItem());
    }

    public static boolean canRepair(Item item) {
        return keepsBrokenItem(item) || item instanceof IronBarItem || item instanceof MagicBroom;
    }

    public static Stream<Item> materials(ItemStack weapon) {
        var repairable = weapon.get(DataComponents.REPAIRABLE);
        Stream<Item> standard = repairable == null ? Stream.empty() : repairable.items().stream().map(holder -> holder.value());
        if (weapon.has(RDDataComponentTypes.BOUND_DANMAKU.value())) {
            standard = standard.filter(item -> !item.builtInRegistryHolder().is(RDItemTags.POWER_BLOCK)
                    && item != RDItems.POWER.asItem());
        }
        return Stream.concat(extraMaterials(weapon.getItem()), standard).distinct();
    }

    private static Stream<Item> extraMaterials(Item item) {
        if (item instanceof HakureiCane || item instanceof WindBlessingCane) {
            return Stream.of(RDOfudaItems.PURIFYING_OFUDA.asItem(), RDItems.BOUNDARY_OFUDA.asItem());
        }
        if (item instanceof WeaponOfTheMoon) return Stream.of(RDItems.LUNAR_SIGNAL_COIL.asItem());
        if (item instanceof Ibukiho) return Stream.of(RDItems.ONI_HORN.asItem());
        if (item instanceof BaguaFurnace || item instanceof MagicBroom || item instanceof Sunflower) {
            return Stream.of(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem());
        }
        return Stream.empty();
    }
}
