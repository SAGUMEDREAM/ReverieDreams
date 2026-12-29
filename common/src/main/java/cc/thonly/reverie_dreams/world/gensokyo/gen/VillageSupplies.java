package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopStorageBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

public final class VillageSupplies {
    public static final ResourceKey<LootTable> PANTRY = key("pantry");
    public static final ResourceKey<LootTable> GRAIN = key("grain");
    public static final ResourceKey<LootTable> LAUNDRY = key("laundry");
    public static final ResourceKey<LootTable> BOOKS = key("books");
    public static final ResourceKey<LootTable> GARDEN = key("garden");
    public static final ResourceKey<LootTable> FISHING = key("fishing");
    public static final ResourceKey<LootTable> REPAIRS = key("repairs");
    public static final ResourceKey<LootTable> HERBS = key("herbs");
    public static final ResourceKey<LootTable> SUNDRIES = key("sundries");
    public static final ResourceKey<LootTable> TEA = key("tea");
    public static final ResourceKey<LootTable> SUPPER = key("supper");
    public static final ResourceKey<LootTable> BREWING = key("brewing");

    private static ResourceKey<LootTable> key(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReverieDreams.id("chest/gensokyo/village_daily/" + path));
    }

    @Nullable
    static ResourceKey<LootTable> table(GensokyoVillageDecorations.Group group, GensokyoVillageDecorations.Prop prop) {
        var state = prop.state();
        if(state.is(Blocks.BARREL)&&group.theme().startsWith("livestock_"))return switch(group.theme()) {
            case "livestock_pig" -> PANTRY;
            case "livestock_chicken" -> GARDEN;
            default -> GRAIN;
        };
        if (group.theme().startsWith("market/")) {
            if (state.is(Blocks.BARREL)) {
                switch (group.theme()) {
                    case "market/wall_scribe": return BOOKS;
                    case "market/wall_herbs": return HERBS;
                    case "market/wall_mending": return LAUNDRY;
                    case "market/wall_milling": return GRAIN;
                }
            }
            if (state.is(Blocks.BARREL) && prop.pos().getY() == group.origin().getY()) {
                if (group.house().getPath().endsWith("_brewery")) return BREWING;
                return group.theme().endsWith("/human_village_market_supper") ? SUPPER : PANTRY;
            }
            if (state.getBlock() instanceof WorkshopStorageBlock storage) {
                return switch (storage.kind()) {
                    case INGREDIENT_BASKET -> PANTRY;
                    case MEDICINE_CABINET -> HERBS;
                    case BOOK_BOX -> BOOKS;
                    case MERCHANDISE_SHELF -> LAUNDRY;
                    default -> null;
                };
            }
            return null;
        }
        boolean crate = state.is(RDBlocks.WOODEN_BOX.chestBlock().asBlock());
        if (state.is(Blocks.BARREL)) {
            // Only merchant rooms have barrels. Stock one per street house, even in a paired shop.
            if (group.theme().startsWith("machiya_")) {
                for (var slot : group.props())
                    if (slot.state().is(Blocks.BARREL)) return slot.pos().equals(prop.pos()) ? SUNDRIES : null;
                return null;
            }
            switch (group.theme()) {
                case "stall_food_wood": return SUPPER;
                case "stall_produce_cart": return GRAIN;
                case "front_stock": return SUNDRIES;
                case "front_craft": return REPAIRS;
                case "front_casks": return BREWING;
                case "commons_laundry": return LAUNDRY;
                case "commons_garden": return GARDEN;
                case "commons_woodwork": return REPAIRS;
                case "commons_store": return GRAIN;
            }
        }
        return switch (group.theme()) {
            case "daily_herbs" -> state.is(RDJapaneseSet2Blocks.get(WorkshopKind.MEDICINE_CABINET).asBlock()) ? HERBS : null;
            case "daily_laundry" -> crate ? LAUNDRY : null;
            case "daily_books" -> state.is(RDJapaneseSet2Blocks.get(WorkshopKind.BOOK_BOX).asBlock()) ? BOOKS : null;
            case "daily_garden" -> crate ? GARDEN : null;
            case "daily_fishing" -> state.is(Blocks.BARREL) ? FISHING : null;
            case "daily_pantry" -> state.is(RDJapaneseSet2Blocks.get(WorkshopKind.INGREDIENT_BASKET).asBlock()) ? PANTRY : null;
            case "daily_repairs" -> crate ? REPAIRS : null;
            case "pile_crates", "pile_barrels" -> {
                if (!crate && !state.is(Blocks.BARREL)) yield null;
                var facing = state.is(Blocks.BARREL) ? state.getValue(BlockStateProperties.FACING)
                        : state.getValue(BlockStateProperties.HORIZONTAL_FACING);
                if (!prop.pos().equals(GensokyoVillagePiles.transform(group, facing, 0, 1))) yield null;
                yield switch (group.house().getPath()) {
                    case "human_village_sake_brewery" -> BREWING;
                    case "human_village_river_boat_house" -> FISHING;
                    case "human_village_riverside_warehouse" -> REPAIRS;
                    default -> GRAIN;
                };
            }
            default -> null;
        };
    }

    private VillageSupplies() {}
}
