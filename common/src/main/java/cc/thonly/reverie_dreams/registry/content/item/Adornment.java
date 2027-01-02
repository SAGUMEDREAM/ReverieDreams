package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.List;

/** A pair of horns or a whole fan of tails occupies one slot. */
public enum Adornment {
    STAR("star_oni_horn", Slot.HORNS),
    KNOTTED("knotted_oni_horns", Slot.HORNS),
    HAKUTAKU("hakutaku_horns", Slot.HORNS),
    JADE_HORNS("jade_dragon_horns", Slot.HORNS),
    WOLF("white_wolf_tail", Slot.TAILS),
    FOX("golden_fox_tail", Slot.TAILS),
    CAT("nekomata_tails", Slot.TAILS),
    TANUKI("tanuki_tail", Slot.TAILS),
    RABBIT("moon_rabbit_tail", Slot.TAILS),
    HORSE("black_horse_tail", Slot.TAILS),
    DRAGON("jade_dragon_tail", Slot.TAILS),
    NINE("nine_fox_tails", Slot.TAILS);

    public enum Slot {
        HORNS("head/rd_horns", "rd_horns"),
        TAILS("legs/rd_tails", "rd_tails");

        public final String path;
        public final String icon;
        public final TagKey<Item> allowed;

        Slot(String path, String icon) {
            this.path = path;
            this.icon = icon;
            this.allowed = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("trinkets", path));
        }

        public String descriptionKey() {
            return "item.reverie_dreams." + icon + ".description";
        }
    }

    public static final List<Adornment> ALL = List.of(values());
    public final Slot slot;
    public final ItemDelegate item;

    Adornment(String id, Slot slot) {
        this.slot = slot;
        this.item = RDItems.registerItem(id, Item::new, new Item.Properties().stacksTo(1));
    }

    public String hintKey() {
        return "item.reverie_dreams." + item.getId().getPath() + ".hint";
    }

    public String descriptionKey() {
        return "item.reverie_dreams." + item.getId().getPath() + ".description";
    }

    public static void initialize() {}
}
