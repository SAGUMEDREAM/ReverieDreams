package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.settlement.tengu.TenguStationEntity;
import cc.thonly.reverie_dreams.world.settlement.tengu.StreetLamp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.MAIL;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.NEWSSTAND;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.PRESS;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.RACK;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.SHOGI;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.VAT;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.BODY;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.EAVES;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.FREE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.KEEP;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.KERB;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.MIN_X;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.MIN_Z;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.PATH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.PAVED;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.RUBBLE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.Role;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.STAIR_N;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.WIDTH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.inside;

/** Bind the existing workshop benches before rotation. Never replace an authored inventory. */
final class TenguWorkshops {
    static BlockState bench(Identifier template, BlockPos p, BlockState old) {
        if (!template.getNamespace().equals("reverie_dreams")) return old;
        String name = template.getPath();
        if (name.equals("gensokyo/tengu_lantern") && old.getBlock() instanceof StreetLamp)
            return old.setValue(StreetLamp.AUTOMATIC, true);
        // Uncover only the converted work surfaces. The authored NBT and neighboring furniture stay intact.
        if (name.equals("gensokyo/tengu_paper_a") && p.getX() == 3 && p.getY() == 8
                && (p.getZ() == 9 && prop(old, "suzuri") || p.getZ() == 10 && prop(old, "book_stack"))
                || name.equals("gensokyo/tengu_paper_b") && p.getY() == 12 && p.getZ() == 10
                && (p.getX() == 5 && prop(old, "book_stack") || p.getX() == 7 && prop(old, "suzuri"))
                || old.is(Blocks.WHITE_CARPET) && (name.equals("gensokyo/tengu_papermill") && p.equals(new BlockPos(8,8,9))
                || name.equals("gensokyo/tengu_press") && p.equals(new BlockPos(5,9,7)))) return Blocks.AIR.defaultBlockState();
        if (old.is(Blocks.CRAFTING_TABLE) && name.equals("gensokyo/tengu_tavern")
                && p.equals(new BlockPos(14,8,11))) return MAIL.asBlock().defaultBlockState();
        if (old.is(Blocks.SMITHING_TABLE)) {
            if (name.equals("gensokyo/tengu_paper_a") && p.getY() == 7) {
                if (p.getZ() == 9 && p.getX() == 3) return VAT.asBlock().defaultBlockState();
                if (p.getZ() == 9 && p.getX() == 4) return RACK.asBlock().defaultBlockState();
                if (p.getZ() == 10 && p.getX() == 3) return water();
            }
            if (name.equals("gensokyo/tengu_paper_b") && p.getY() == 11 && p.getZ() == 10) {
                if (p.getX() == 5) return water();
                if (p.getX() == 6) return VAT.asBlock().defaultBlockState();
                if (p.getX() == 7) return RACK.asBlock().defaultBlockState();
            }
            if (name.equals("gensokyo/tengu_papermill") && p.equals(new BlockPos(8,7,9))) return RACK.asBlock().defaultBlockState();
            if (name.equals("gensokyo/tengu_press") && p.getX() == 5 && p.getY() == 8) return PRESS.asBlock().defaultBlockState();
        }
        if (old.is(Blocks.WATER_CAULDRON) && name.equals("gensokyo/tengu_papermill")
                && p.equals(new BlockPos(8,7,7))) return VAT.asBlock().defaultBlockState();
        if (old.is(Blocks.FLETCHING_TABLE) && name.equals("gensokyo/tengu_guardhouse")
                && p.equals(new BlockPos(9,8,13))) return SHOGI.asBlock().defaultBlockState();
        return old;
    }

    private static boolean prop(BlockState state, String path) {
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key.getNamespace().equals("reverie_dreams") && key.getPath().equals(path);
    }

    private static BlockState water() {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
    }

    record Depot(BlockPos pos, Direction facing, BlockPos garden, String shop, BlockPos destination) {
        void generate(ChunkAccess chunk) {
            var groundCover = chunk.getBlockState(pos);
            // The map's seasonal decoration pass runs before depots. Only loose leaf litter
            // may be displaced here. Keep the planned address and never replace a container.
            if (!(groundCover.isAir() || groundCover.getBlock() instanceof LeafLitterBlock) || !chunk.getBlockState(pos.above()).isAir()
                    || !chunk.getBlockState(pos.below()).isCollisionShapeFullBlock(chunk, pos.below())) return;
            Direction front = facing;
            for (var side : List.of(facing, facing.getCounterClockWise(), facing.getClockWise(), facing.getOpposite())) {
                BlockPos entry = pos.relative(side);
                if (entry.equals(garden)) continue;
                if (!chunk.getPos().equals(ChunkPos.containing(entry))) {
                    if (side == facing) break; // Adjacent chunks may not yet exist. Respect the surface plan.
                    continue;
                }
                if (chunk.getBlockState(entry.below()).isCollisionShapeFullBlock(chunk, entry.below())
                        && chunk.getBlockState(entry).getCollisionShape(chunk, entry).isEmpty()
                        && chunk.getBlockState(entry.above()).getCollisionShape(chunk, entry.above()).isEmpty()) {
                    front = side;
                    break;
                }
            }
            if (shop.equals("tengu_newsstand")) {
                var rack = NEWSSTAND.asBlock().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front);
                chunk.setBlockState(pos, rack, Block.UPDATE_NONE);
                chunk.setBlockEntity(new TenguStationEntity(pos, rack));
                return;
            }
            var state = MAIL.asBlock().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front);
            chunk.setBlockState(pos, state, Block.UPDATE_NONE);
            BlockPos planted = null;
            if (garden != null && chunk.getBlockState(garden).isAir() && chunk.getBlockState(garden.above()).isAir()
                    && chunk.getBlockState(garden.below()).isCollisionShapeFullBlock(chunk, garden.below())) {
                chunk.setBlockState(garden.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_NONE);
                chunk.setBlockState(garden, Blocks.BAMBOO.defaultBlockState(), Block.UPDATE_NONE);
                chunk.setBlockState(garden.above(), Blocks.BAMBOO.defaultBlockState(), Block.UPDATE_NONE);
                planted = garden;
            }
            var box = new TenguStationEntity(pos, state);
            box.initializeDepot(planted, false, shop.startsWith("tengu_paper"));
            if (shop.equals("tengu_kura")) box.setItem(0, new ItemStack(Items.PAPER, 16));
            box.address(destination);
            chunk.setBlockEntity(box);
        }
    }

    static Map<Long,List<Depot>> depots(TenguSettlementPlan plan) {
        Set<Long> used = new HashSet<>();
        for (var lamp : plan.lamps) used.add(ChunkPos.pack(lamp.x(), lamp.z()));
        for (var wall : plan.walls) used.add(ChunkPos.pack(wall.x(), wall.z()));
        var placed = new ArrayList<Depot>();
        for (var lot : plan.placed) {
            var t = lot.template();
            if (t.role() != Role.SHOP && !t.name().equals("tengu_press")) continue;
            // Stay outside the doorway, carriageway, eaves and authored footprint.
            var facing = Direction.from2DDataValue(lot.turns() + 2);
            var door = new BlockPos(lot.x(), lot.y()+t.doorY(), lot.z()).relative(facing.getOpposite(), t.doorZ())
                    .relative(facing.getClockWise(), t.doorX());
            var sites = new ArrayList<BlockPos>();
            for (int depth = 1; depth <= 5; depth++) for (int offset = 2; offset <= 7; offset++) for (int sign : new int[]{-1,1}) {
                var site = door.relative(facing, depth).relative(facing.getClockWise(), offset * sign);
                int x = site.getX(), z = site.getZ();
                if (!inside(x,z) || used.contains(ChunkPos.pack(x,z))) continue;
                int k = (z-MIN_Z)*WIDTH+x-MIN_X;
                if ((plan.use[k] == FREE || plan.use[k] == KERB) && plan.surface[k] == KEEP
                        && Math.abs(plan.height[k]-door.getY()) <= 1) sites.add(new BlockPos(x, plan.height[k]+1, z));
            }
            // Some press entrances open straight onto the street. A flat, paved shoulder
            // beside the steps is still usable even when the mailbox has no grassy site.
            if (t.name().equals("tengu_press") && sites.isEmpty()) {
                var stand = streetStand(plan, door, facing, used);
                if (stand != null) {
                    placed.add(stand);
                    used.add(ChunkPos.pack(stand.pos().getX(), stand.pos().getZ()));
                }
            }
            if (sites.isEmpty()) continue;
            // A lower verge can bury the letter slot behind a raised road. Face clear, walkable ground.
            var pos = sites.stream().filter(p -> p.getY() == door.getY()+1).findFirst().orElse(sites.getFirst());
            Direction outward = facing;
            int best = Integer.MIN_VALUE;
            for (var side : List.of(facing, facing.getCounterClockWise(), facing.getClockWise(), facing.getOpposite())) {
                var front = pos.relative(side);
                if (!inside(front.getX(), front.getZ()) || used.contains(ChunkPos.pack(front.getX(),front.getZ()))) continue;
                int k = (front.getZ()-MIN_Z)*WIDTH+front.getX()-MIN_X;
                if (plan.height[k] >= pos.getY() || plan.height[k] < pos.getY()-2
                        || plan.use[k] == BODY || plan.use[k] == EAVES) continue;
                int score = plan.use[k] == PATH || plan.use[k] == PAVED ? 3 : plan.use[k] == FREE ? 2 : 1;
                if (plan.height[k] == pos.getY()-1) score += 4;
                if (score > best) { best = score; outward = side; }
            }
            var opening = pos.relative(outward);
            var approach = opening.relative(outward);
            used.add(ChunkPos.pack(opening.getX(), opening.getZ()));
            used.add(ChunkPos.pack(pos.getX(),pos.getZ()));
            BlockPos garden = null;
            if (t.name().startsWith("tengu_paper")) {
                garden = sites.stream().filter(p -> !p.equals(pos) && !p.equals(opening) && !p.equals(approach)
                        && p.distSqr(pos) <= 4 &&
                        (p.getX()>>4) == (pos.getX()>>4) && (p.getZ()>>4) == (pos.getZ()>>4)).findFirst().orElse(null);
                if (garden != null) used.add(ChunkPos.pack(garden.getX(),garden.getZ()));
            }
            placed.add(new Depot(pos, outward, garden, t.name(), null));
            if (t.name().equals("tengu_press")) {
                // Use the same surveyed verge, never the mailbox approach or the press doorway.
                for (var site : sites) {
                    if (site.equals(pos) || site.equals(opening) || site.equals(approach) || site.getY() != pos.getY()) continue;
                    var entry = site.relative(outward);
                    if (!inside(entry.getX(), entry.getZ()) || used.contains(ChunkPos.pack(entry.getX(), entry.getZ()))) continue;
                    int k = (entry.getZ() - MIN_Z) * WIDTH + entry.getX() - MIN_X;
                    if (plan.height[k] != site.getY() - 1 || plan.use[k] == BODY || plan.use[k] == EAVES) continue;
                    placed.add(new Depot(site, outward, null, "tengu_newsstand", null));
                    used.add(ChunkPos.pack(site.getX(), site.getZ()));
                    used.add(ChunkPos.pack(entry.getX(), entry.getZ()));
                    break;
                }
            }
        }
        Map<Long,List<Depot>> byChunk = new HashMap<>();
        for (var depot : placed) {
            var pos = depot.pos();
            BlockPos destination = null;
            boolean mill = depot.shop().startsWith("tengu_paper");
            if (mill || depot.shop().equals("tengu_kura")) {
                destination = placed.stream().filter(d -> d.shop().startsWith("tengu_store") || mill && d.shop().equals("tengu_kura"))
                        .map(Depot::pos).filter(p -> p.distSqr(pos) <= 128*128)
                        .min(Comparator.comparingDouble(pos::distSqr)).orElse(null);
                if (mill) {
                    // Prefer a warehouse when the two short trips can both be serviced locally.
                    var warehouse = placed.stream().filter(d -> d.shop().equals("tengu_kura"))
                            .map(Depot::pos).filter(p -> p.distSqr(pos) <= 96*96)
                            .filter(p -> placed.stream().anyMatch(d -> d.shop().startsWith("tengu_store") && p.distSqr(d.pos()) <= 128*128))
                            .min(Comparator.comparingDouble(pos::distSqr));
                    if (warehouse.isPresent()) destination = warehouse.get();
                }
            }
            byChunk.computeIfAbsent(ChunkPos.pack(pos.getX()>>4, pos.getZ()>>4), key -> new ArrayList<>())
                    .add(new Depot(pos, depot.facing(), depot.garden(), depot.shop(), destination));
        }
        return byChunk;
    }
    private static Depot streetStand(TenguSettlementPlan plan, BlockPos door, Direction facing, Set<Long> used) {
        for (int depth = 0; depth <= 5; depth++) for (int offset = 3; offset <= 7; offset++) for (int sign : new int[]{-1, 1}) {
            var curb = door.relative(facing, depth).relative(facing.getClockWise(), sign * offset);
            var entry = curb.relative(facing);
            if (!inside(curb.getX(), curb.getZ()) || !inside(entry.getX(), entry.getZ())
                    || used.contains(ChunkPos.pack(curb.getX(), curb.getZ()))
                    || used.contains(ChunkPos.pack(entry.getX(), entry.getZ()))) continue;
            int i = (curb.getZ() - MIN_Z) * WIDTH + curb.getX() - MIN_X;
            int j = (entry.getZ() - MIN_Z) * WIDTH + entry.getX() - MIN_X;
            if (plan.use[i] == KERB && plan.surface[i] == RUBBLE && plan.use[j] == PAVED
                    && plan.surface[j] < STAIR_N && plan.height[i] == plan.height[j]
                    && plan.height[i] == door.getY()) {
                return new Depot(curb.above(), facing, null, "tengu_newsstand", null);
            }
        }
        return null;
    }

    private TenguWorkshops() {}
}
