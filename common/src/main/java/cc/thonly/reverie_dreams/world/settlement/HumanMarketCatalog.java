package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Fixed player quotes, intentionally independent of every NPC wallet, stock and price. */
public final class HumanMarketCatalog {
    // Copper values: a common hostile averages 1, an elite 4.5. Staple buyback
    // pays for harvested goods; bamboo stays cheap because it grows automatically.
    public static final int BOOK_PRICE = 12;
    public record Offer(String id, Supplier<Item> goods, int count, int coins, int dailyLimit, boolean buying) {
        public ItemStack payment() { return buying ? new ItemStack(goods.get(), count) : new ItemStack(RDItems.COPPER_COIN.asItem(), coins); }
        public ItemStack result() { return buying ? new ItemStack(RDItems.COPPER_COIN.asItem(), coins) : new ItemStack(goods.get(), count); }
    }
    private static Offer sell(String id, Supplier<Item> item, int count, int coins, int limit) {
        return new Offer(id, item, count, coins, limit, false);
    }
    private static Offer buy(String id, Supplier<Item> item, int count, int coins, int limit) {
        return new Offer(id, item, count, coins, limit, true);
    }
    public static final List<Offer> RARE = List.of(
            sell("rare/waterproof_leather", () -> RDItems.WATERPROOF_LEATHER.asItem(), 1, 32, 1),
            sell("rare/herbal_salve", () -> RDMedicineItems.HERBAL_SALVE.asItem(), 1, 24, 1),
            sell("rare/antidote_powder", () -> RDMedicineItems.ANTIDOTE_POWDER.asItem(), 1, 24, 1),
            sell("rare/truffle", () -> RDIngredientItems.TRUFFLE.asItem(), 1, 16, 1));

    public static List<Offer> regular(HumanEconomyData.Profession profession) {
        var offers = new ArrayList<Offer>();
        switch (profession) {
            case GROWER, BEAN_GROWER -> {
                offers.add(sell("carrot", () -> Items.CARROT, 4, 8, 8));
                offers.add(sell("soybean", () -> RDIngredientItems.SOYBEAN.asItem(), 4, 8, 8));
                offers.add(buy("buy/carrot", () -> Items.CARROT, 4, 4, 4));
            }
            case FARMER, RICE_GROWER -> {
                offers.add(sell("wheat", () -> Items.WHEAT, 8, 12, 8));
                offers.add(sell("rice", () -> RDIngredientItems.RICE.asItem(), 4, 8, 8));
                offers.add(buy("buy/wheat", () -> Items.WHEAT, 8, 6, 4));
            }
            case BAKER, TOFU_MAKER -> {
                offers.add(sell("bread", () -> Items.BREAD, 2, 10, 8));
                offers.add(sell("tofu", () -> RDIngredientItems.TOFU.asItem(), 2, 8, 8));
                offers.add(buy("buy/soybean", () -> RDIngredientItems.SOYBEAN.asItem(), 4, 3, 4));
            }
            case FORESTER, BAMBOO_CUTTER -> {
                offers.add(sell("timber", () -> Items.OAK_LOG, 4, 12, 8));
                offers.add(sell("bamboo", () -> Items.BAMBOO, 8, 4, 8));
                offers.add(buy("buy/bamboo", () -> Items.BAMBOO, 16, 2, 4));
            }
            case PAPERMAKER, SCRIBE -> {
                offers.add(sell("paper", () -> Items.PAPER, 8, 12, 8));
                offers.add(sell("book", () -> Items.BOOK, 1, BOOK_PRICE, 8));
                offers.add(sell("ink", () -> Items.INK_SAC, 2, 8, 4));
                offers.add(buy("buy/paper", () -> Items.PAPER, 8, 6, 4));
            }
            case CHARCOAL_BURNER -> {
                offers.add(sell("charcoal", () -> Items.CHARCOAL, 4, 16, 8));
                offers.add(buy("buy/timber", () -> Items.OAK_LOG, 4, 6, 4));
            }
            case HUNTER, TANNER -> {
                offers.add(sell("leather", () -> Items.LEATHER, 2, 12, 6));
                offers.add(sell("hide", () -> Items.RABBIT_HIDE, 4, 4, 6));
                offers.add(buy("buy/hide", () -> Items.RABBIT_HIDE, 8, 4, 4));
            }
            case SHEPHERD, SPINNER -> {
                offers.add(sell("thread", () -> Items.STRING, 8, 8, 8));
                offers.add(sell("wool", () -> Items.WHITE_WOOL, 2, 8, 6));
                offers.add(buy("buy/wool", () -> Items.WHITE_WOOL, 4, 6, 4));
            }
            case FISHER -> {
                offers.add(sell("fish", () -> Items.COOKED_SALMON, 2, 8, 8));
                offers.add(sell("salt", () -> RDIngredientItems.BLACK_SALT.asItem(), 2, 6, 4));
                offers.add(buy("buy/fish", () -> Items.SALMON, 4, 4, 4));
            }
        }
        // Household sundries keep existing six-profession villages useful after upgrading.
        if (offers.stream().noneMatch(o -> o.id().equals("leather")))
            offers.add(sell("leather", () -> Items.LEATHER, 1, 8, 2));
        if (offers.stream().noneMatch(o -> o.id().equals("thread")))
            offers.add(sell("thread", () -> Items.STRING, 4, 6, 4));
        return List.copyOf(offers);
    }
    public static List<Offer> offers(HumanEconomyData.Profession profession, String rare) {
        var result = new ArrayList<>(regular(profession));
        RARE.stream().filter(o -> o.id().equals(rare)).findFirst().ifPresent(result::add);
        return List.copyOf(result);
    }
    private HumanMarketCatalog() {}
}
