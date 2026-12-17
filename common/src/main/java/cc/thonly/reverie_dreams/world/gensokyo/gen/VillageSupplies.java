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

    private static ResourceKey<LootTable> key(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReverieDreams.id("chest/gensokyo/village_daily/" + path));
    }

    @Nullable
    static ResourceKey<LootTable> table(GensokyoVillageDecorations.Group group, GensokyoVillageDecorations.Prop prop) {
        var state = prop.state();
        if (group.theme().startsWith("market/")) {
            if (state.is(Blocks.BARREL) && prop.pos().getY() == group.origin().getY())
                return group.house().getPath().endsWith("_brewery") ? GRAIN : PANTRY;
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
