package cc.thonly.reverie_dreams.item;

import cc.thonly.reverie_dreams.item.base.ArmorItem;
import cc.thonly.reverie_dreams.item.base.CustomSpear;
import cc.thonly.reverie_dreams.item.base.PickaxeItem;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.item.weapon.Gungnir;
import cc.thonly.reverie_dreams.item.weapon.YukaFlowerUmbrella;
import lombok.Getter;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Stream;

@Getter
public enum ItemTypeGroup {
    SWORD(),
    PICKAXES(),
    AXES(),
    SHOVELS(),
    HOES(),
    SPEARS(),
    ARMOR(),
    ;
    private final Set<Item> entries = new LinkedHashSet<>(16);

    ItemTypeGroup() {
    }

    public static void join(Item item) {
        if (item instanceof SwordItem) {
            SWORD.add(item);
        }
        if (item instanceof PickaxeItem) {
            PICKAXES.add(item);
        }
        if (item instanceof AxeItem) {
            AXES.add(item);
        }
        if (item instanceof ShovelItem) {
            SHOVELS.add(item);
        }
        if (item instanceof HoeItem) {
            HOES.add(item);
        }
        if (item instanceof ArmorItem) {
            ARMOR.add(item);
        }
        if (item instanceof CustomSpear || item instanceof Gungnir || item instanceof YukaFlowerUmbrella) {
            SPEARS.add(item);
        }
    }

    public void add(Item item) {
        this.entries.add(item);
    }

    public Stream<Item> stream() {
        return this.entries.stream();
    }

    public Collection<Item> items() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(this.entries));
    }
}
