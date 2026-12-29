package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseLivingBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomSupport;

import java.util.LinkedHashMap;
import java.util.Set;

/** Authored street-house shells; Java selects, furnishes semantic slots, then orients them. */
final class GensokyoVillageMachiya {
    private enum Trade {
        DYER(Blocks.LOOM, Blocks.BLUE_WOOL, RDJapaneseLivingBlocks.FOLDED_FUTON.asBlock(), RDBlocks.NOREN_INDIGO.asBlock()),
        BINDER(Blocks.LECTERN, Blocks.BOOKSHELF, RDJapaneseSet2Blocks.get(WorkshopKind.BOOK_STACK).asBlock(), RDBlocks.NOREN_BROWN.asBlock()),
        COOK(Blocks.SMOKER, Blocks.PUMPKIN, RDBlocks.TEA_SET.asBlock(), RDBlocks.NOREN_RED.asBlock()),
        CARPENTER(Blocks.CRAFTING_TABLE, Blocks.STRIPPED_OAK_LOG, RDBlocks.GO_BOARD.asBlock(), RDBlocks.NOREN_GREEN.asBlock()),
        MERCHANT(Blocks.BARREL, Blocks.BARREL, RDJapaneseSet2Blocks.get(WorkshopKind.INGREDIENT_BASKET).asBlock(), RDBlocks.NOREN_WHITE.asBlock()),
        SCRIBE(Blocks.CARTOGRAPHY_TABLE, Blocks.BOOKSHELF, RDJapaneseSet2Blocks.get(WorkshopKind.SUZURI).asBlock(), RDBlocks.NOREN_BLACK.asBlock());

        final Block work, goods, display, noren;
        Trade(Block work, Block goods, Block display, Block noren) {
            this.work = work;
            this.goods = goods;
            this.display = display;
            this.noren = noren;
        }
    }

    private GensokyoVillageMachiya() {}

    static int[] doors(int width) {
        return width >= 9 ? new int[]{width/4, width-1-width/4} : new int[]{width/2};
    }

    static Identifier template(int width, int depth, String form) {
        if (!Set.of("gable", "hip", "lean_to").contains(form))
            throw new IllegalArgumentException("Unknown street-house form " + form);
        return Identifier.fromNamespaceAndPath("reverie_dreams",
                "gensokyo/human_village_machiya_" + width + "x" + depth + "_" + form);
    }

    static GensokyoVillageDecorations.Group build(ServerLevel level, Identifier owner, BlockPos origin,
            Direction facing, int width, int depth, long order, String form) {
        Identifier id = template(width, depth, form);
        var source = level.getStructureManager().get(id).orElseThrow(
                () -> new IllegalStateException("Missing authored street-house shell " + id));
        if (!source.getSize().equals(new BlockPos(width, 6, depth)))
            throw new IllegalStateException("Invalid authored street-house size " + id + ": " + source.getSize());
        var palettes = ((StructureTemplateAccessor) source).reverie$getPalettes();
        if (palettes.size() != 1) throw new IllegalStateException("Street house requires one palette: " + id);
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        for (var info : palettes.getFirst().blocks()) {
            if (info.nbt() != null) throw new IllegalStateException("Unexpected block-entity payload in shell " + id);
            if (!info.state().isAir()) blocks.put(origin.offset(info.pos().below()), info.state());
        }
        var metadata = BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(id).orElseThrow().value();
        long variation = RandomSupport.mixStafford13(order);
        int first = GensokyoVillageRenewal.trade(origin, variation);
        var trades = Trade.values();
        for (var point : metadata.functionPoints()) {
            String[] parts = point.id().split("_");
            if (parts.length != 2) throw new IllegalStateException("Invalid street-house slot " + point.id());
            int room = Integer.parseInt(parts[1]);
            if (room < 0 || room >= doors(width).length)
                throw new IllegalStateException("Street-house room outside shell " + point.id());
            Trade trade = trades[(first + room * (1 + Math.floorMod(variation >>> 8, trades.length - 1))) % trades.length];
            BlockState state = switch (parts[0]) {
                case "work" -> trade.work.defaultBlockState();
                case "goods" -> trade.goods.defaultBlockState();
                case "lamp" -> RDBlocks.ANDON.asBlock().defaultBlockState();
                case "display" -> trade.display.defaultBlockState();
                case "noren" -> trade.noren.defaultBlockState();
                default -> throw new IllegalStateException("Unknown street-house slot " + point.id());
            };
            if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            else if (state.hasProperty(BlockStateProperties.FACING))
                state = state.setValue(BlockStateProperties.FACING, Direction.NORTH);
            var target = origin.offset(point.pos().below());
            if (blocks.putIfAbsent(target, state) != null)
                throw new IllegalStateException("Authored street-house slot is not empty: " + id + "/" + point.id());
        }
        var props = blocks.entrySet().stream()
                .map(e -> new GensokyoVillageDecorations.Prop(e.getKey(), e.getValue())).toList();
        String theme = (doors(width).length == 2 ? "machiya_pair" : width == 4 ? "machiya_annex" : "machiya_shop") + "_" + form;
        return GensokyoVillageDecorations.orient(owner, theme, origin, props, width, depth, facing, false);
    }

    // All three authored shells retain a complete lower roof deck; only the upper crest
    // is optional below naturally generated leaves. Existing persistent trees are not cut.
    static GensokyoVillageDecorations.Group fitCanopy(ChunkAccess chunk, GensokyoVillageDecorations.Group group) {
        if (!group.theme().startsWith("machiya_")) return group;
        int ridge = group.origin().getY() + 4;
        boolean low = false;
        for (var prop : group.props()) {
            if (prop.pos().getY() != ridge) continue;
            var state = chunk.getBlockState(prop.pos());
            if (state.isAir()) continue;
            if (!state.is(BlockTags.LEAVES) || !state.hasProperty(BlockStateProperties.PERSISTENT)
                    || state.getValue(BlockStateProperties.PERSISTENT) || !state.getFluidState().isEmpty()) return group;
            low = true;
        }
        if (!low) return group;
        return new GensokyoVillageDecorations.Group(group.house(), group.theme(), group.origin(),
                group.width(), group.depth(), group.props().stream().filter(p -> p.pos().getY() != ridge).toList());
    }
}
