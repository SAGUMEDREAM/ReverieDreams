package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Household goods belong only to the NPC ledger; never mirror a player-facing container. */
public enum HumanCommodity implements StringRepresentable {
    CARROT("carrot", "胡萝卜", 2, 4), WHEAT("wheat", "小麦", 1, 0),
    BREAD("bread", "面包", 4, 5), TIMBER("timber", "木材", 3, 0),
    PAPER("paper", "纸", 2, 0), BOOK("book", "书", 8, 0),
    RICE("rice", "大米", 1, 1), SOYBEAN("soybean", "大豆", 1, 1),
    TOFU("tofu", "豆腐", 3, 3), BAMBOO("bamboo", "竹子", 1, 0),
    CHARCOAL("charcoal", "木炭", 3, 0), HIDE("hide", "兔皮", 2, 0),
    LEATHER("leather", "皮革", 5, 0), WOOL("wool", "羊毛", 3, 0),
    THREAD("thread", "线", 2, 0), FISH("fish", "熟鲑鱼", 4, 6);

    public static final Codec<HumanCommodity> CODEC = StringRepresentable.fromEnum(HumanCommodity::values);
    private final String id;
    public final String label;
    public final int basePrice;
    public final int nutrition;

    HumanCommodity(String id, String label, int basePrice, int nutrition) {
        this.id = id; this.label = label; this.basePrice = basePrice; this.nutrition = nutrition;
    }

    @Override public String getSerializedName() { return this.id; }
    public Item item() {
        return switch (this) {
            case CARROT -> Items.CARROT; case WHEAT -> Items.WHEAT; case BREAD -> Items.BREAD;
            case TIMBER -> Items.OAK_LOG; case PAPER -> Items.PAPER; case BOOK -> Items.BOOK;
            case RICE -> RDIngredientItems.RICE.asItem(); case SOYBEAN -> RDIngredientItems.SOYBEAN.asItem();
            case TOFU -> RDIngredientItems.TOFU.asItem(); case BAMBOO -> Items.BAMBOO;
            case CHARCOAL -> Items.CHARCOAL; case HIDE -> Items.RABBIT_HIDE; case LEATHER -> Items.LEATHER;
            case WOOL -> Items.WHITE_WOOL; case THREAD -> Items.STRING; case FISH -> Items.COOKED_SALMON;
        };
    }

    /** A bounded household demand; raw inputs are otherwise reserved for their craft. */
    public long householdInterval() {
        return switch (this) {
            case BOOK, CHARCOAL -> 12000;
            case PAPER, THREAD -> 24000;
            case LEATHER, BAMBOO -> 48000;
            default -> 0;
        };
    }
}
