package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/** Player-facing retail and buyback, separate from NPC inventories and human market wallets. */
public final class TenguMarketCatalog {
    public record Offer(String id, Supplier<Item> goods, int count, int coins, int dailyLimit, boolean buying) {
        public ItemStack payment() { return new ItemStack(buying ? goods.get() : RDItems.COPPER_COIN.asItem(), buying ? count : coins); }
        public ItemStack result() { return new ItemStack(buying ? RDItems.COPPER_COIN.asItem() : goods.get(), buying ? coins : count); }
    }
    private static Offer sell(String id, Supplier<Item> item, int count, int coins, int limit) {
        return new Offer(id, item, count, coins, limit, false);
    }
    private static Offer buy(String id, Supplier<Item> item, int count, int coins, int limit) {
        return new Offer(id, item, count, coins, limit, true);
    }
    public static List<Offer> offers(TenguResidentData.Role role) {
        return switch (role) {
            case TAVERN -> List.of(
                    sell("tengu_dance", () -> RDBeverageItems.TENGU_DANCE.asItem(), 1, 3, 12),
                    sell("green_tea", () -> RDBeverageItems.GREEN_TEA.asItem(), 1, 4, 8),
                    sell("rice_ball", () -> RDCuisineItems.RICE_BALL.asItem(), 2, 8, 8),
                    buy("buy/rice", () -> RDIngredientItems.RICE.asItem(), 4, 3, 4),
                    buy("buy/fish", () -> Items.SALMON, 4, 4, 4));
            case SHOPKEEPER -> List.of(
                    sell("paper", () -> Items.PAPER, 8, 12, 12),
                    sell("book", () -> Items.BOOK, 1, 16, 6),
                    sell("ink", () -> Items.INK_SAC, 2, 8, 6),
                    sell("arrow", () -> Items.ARROW, 8, 8, 8),
                    sell("waterproof_leather", () -> RDItems.WATERPROOF_LEATHER.asItem(), 1, 32, 1),
                    buy("buy/paper", () -> Items.PAPER, 8, 6, 4),
                    buy("buy/bamboo", () -> Items.BAMBOO, 16, 2, 4));
            default -> List.of();
        };
    }
    private TenguMarketCatalog() {}
}
