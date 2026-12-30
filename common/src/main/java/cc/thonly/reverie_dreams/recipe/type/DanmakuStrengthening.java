package cc.thonly.reverie_dreams.recipe.type;

import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.component.DanmakuUpgrades.Stat;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Upgrade;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.UpgradeStatus;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** One material schedule shared by the server, recipe viewers and the table's next-rank hints. */
public enum DanmakuStrengthening {
    POWER(Stat.POWER, Fee.DAMAGE, () -> Items.GUNPOWDER, () -> RDItems.RED_ORB.asItem()),
    SPEED(Stat.SPEED, Fee.SPEED, () -> Items.FEATHER, () -> RDItems.GREEN_ORB.asItem()),
    SPLIT(Stat.SPLIT, Fee.COUNT, () -> RDItems.FAIRY_DUST.asItem(), () -> RDItems.PURPLE_ORB.asItem()),
    RAPID(Stat.RAPID, Fee.RAPID, () -> Items.REDSTONE, () -> RDItems.YELLOW_ORB.asItem()),
    PRECISION(Stat.PRECISION, Fee.PRECISION, () -> Items.AMETHYST_SHARD, () -> RDItems.BLUE_ORB.asItem());

    public final Stat stat;
    public final Fee fee;
    private final Supplier<Item> starter;
    private final Supplier<Item> orb;

    DanmakuStrengthening(Stat stat, Fee fee, Supplier<Item> starter, Supplier<Item> orb) {
        this.stat = stat;
        this.fee = fee;
        this.starter = starter;
        this.orb = orb;
    }

    public static int quantity(int rank) {
        return switch (rank) {
            case 1, 4 -> 4;
            case 2 -> 1;
            case 3 -> 2;
            case 5 -> 6;
            default -> throw new IllegalArgumentException("Unknown rank " + rank);
        };
    }

    public ItemStack material(int rank) {
        return new ItemStack(rank == 1 ? starter.get() : orb.get(), quantity(rank));
    }

    public static boolean legacy(ItemStack stack, DanmakuProperties current, DanmakuProperties base) {
        return DanmakuUpgrades.of(stack).total() == 0 && (current.damage() != base.damage()
                || current.actualSpeed() != base.actualSpeed() || current.count() != base.count());
    }

    static Upgrade evaluate(ItemStack subject, DanmakuItem ammo, ItemStack material, DanmakuProperties current) {
        var base = ammo.baseProperties();
        var ranks = DanmakuUpgrades.of(subject);
        for (var path : values()) {
            boolean feather = path == SPEED && material.is(RDItems.SPEED_FEATHER.asItem());
            if (!feather && !material.is(path.starter.get()) && !material.is(path.orb.get())) continue;
            if (legacy(subject, current, base)) return new Upgrade(null, UpgradeStatus.LEGACY);
            if (!ranks.canRaise(path.stat)) return new Upgrade(null, UpgradeStatus.LIMIT);
            int target = ranks.rank(path.stat) + 1;
            ItemStack needed = path.material(target);
            if (feather && target == 1) needed = RDItems.SPEED_FEATHER.createStack();
            if (!material.is(needed.getItem()) || material.getCount() < needed.getCount()) {
                return new Upgrade(null, UpgradeStatus.NEEDS_MATERIAL, path.fee, target, needed.getCount(), List.of());
            }
            var next = ranks.raise(path.stat);
            subject.set(RDDataComponentTypes.DANMAKU_UPGRADES.value(), next);
            subject.set(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), next.applyTo(current, base));
            return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, path.fee, target, needed.getCount(), List.of());
        }
        return new Upgrade(null, UpgradeStatus.INVALID);
    }

    /** Carry a leftover half to the next colour, so the total is floor(all paid orbs / 2). */
    static List<ItemStack> refunds(DanmakuUpgrades ranks) {
        List<ItemStack> result = new ArrayList<>();
        int carry = 0;
        for (var path : values()) {
            for (int level = 2; level <= ranks.rank(path.stat); level++) carry += quantity(level);
            if (carry >= 2) result.add(new ItemStack(path.orb.get(), carry / 2));
            carry %= 2;
        }
        return List.copyOf(result);
    }
}
