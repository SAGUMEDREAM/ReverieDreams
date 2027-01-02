package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.block.base.FruitLeavesBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Activity;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The time of day selects a preference. Only visit facilities that still exist in loaded terrain. */
record HeavenOuting(Activity activity, BlockPos stand, BlockPos focus, @Nullable Site partner) {
    private static final BlockPos PAVILION = HeavenResidentSites.origin(HeavenResidentSites.PAVILION).orElseThrow();
    private static final BlockPos SHORE = new BlockPos(57, HeavenTerrain.SEA + 1, 138);
    private static final BlockPos FLOAT = SHORE.east(4).below();

    static Activity preference(Site site, long clock) {
        int time = Math.floorMod(clock, 24000);
        if (time >= 14000 && time < 22000) return Activity.WALK;
        return switch (site) {
            case LAKE -> time < 11000 ? Activity.FISH : Activity.WALK;
            case PLUM, WISTERIA -> {
                if (time >= 5000 && time < 11000) yield Activity.GO;
                boolean picking = site == Site.PLUM ? time < 5000 : time >= 11000 && time < 14000;
                yield picking ? Activity.PICK : Activity.WALK;
            }
            case CRANE, DUSK -> time >= 5000 && time < 14000 ? Activity.CHAT : Activity.WALK;
            case DAWN -> time < 8000 || time >= 22000 ? Activity.FLOWERS : Activity.WALK;
            case LOTUS -> time >= 5000 && time < 14000 ? Activity.FLOWERS : Activity.WALK;
            case MEADOW, WILLOW, RAIN -> Activity.FLOWERS;
        };
    }

    static List<HeavenOuting> choices(ServerLevel level, HeavenDweller actor, Activity preference) {
        var site = actor.site();
        return switch (preference) {
            case GO -> {
                boolean black = site == Site.PLUM;
                var seat = HeavenGo.BOARD.below().relative(black ? Direction.NORTH : Direction.SOUTH);
                yield List.of(new HeavenOuting(Activity.GO, seat, HeavenGo.BOARD, black ? Site.WISTERIA : Site.PLUM));
            }
            case CHAT -> {
                boolean west = site == Site.CRANE;
                yield List.of(new HeavenOuting(Activity.CHAT, west ? PAVILION.west() : PAVILION.east(),
                        PAVILION, west ? Site.DUSK : Site.CRANE));
            }
            case FISH -> List.of(new HeavenOuting(Activity.FISH, SHORE, FLOAT, null));
            case PICK -> orchard(level, actor.blockPosition());
            case FLOWERS -> flowers(level, actor.blockPosition());
            default -> List.of();
        };
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getWorldBorder().isWithinBounds(pos) && level.hasChunkAt(pos) && level.isPositionEntityTicking(pos);
    }

    static boolean walkable(ServerLevel level, BlockPos feet) {
        if (feet.getY() < HeavenTerrain.SEA + 1 || feet.getY() > HeavenTerrain.MEADOW + 8
                || !loaded(level, feet) || !HeavenDweller.clearFeet(level, feet) || !level.isEmptyBlock(feet.above())) return false;
        var ground = level.getBlockState(feet.below());
        return ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.GRAVEL) || ground.is(Blocks.SAND)
                || ground.is(Blocks.POLISHED_ANDESITE) || ground.is(Blocks.SMOOTH_STONE)
                || ground.is(Blocks.STRIPPED_DARK_OAK_LOG) || ground.is(RDWoodBlocks.PEACH_BUNDLE.planks().asBlock());
    }

    private static boolean flower(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(Blocks.OXEYE_DAISY) || state.is(Blocks.LILY_OF_THE_VALLEY) || state.is(Blocks.AZURE_BLUET);
    }

    private static List<HeavenOuting> flowers(ServerLevel level, BlockPos here) {
        // Look down at one real nearby bloom from the edge of the walk, without picking it.
        for (var pos : BlockPos.withinManhattan(here, 3, 0, 3)) {
            if (pos.distSqr(here) >= 2 && pos.distSqr(here) <= 10 && loaded(level, pos) && flower(level, pos)) {
                return List.of(new HeavenOuting(Activity.FLOWERS, here, pos.immutable(), null));
            }
        }
        return List.of();
    }

    private static boolean ripe(ServerLevel level, BlockPos pos) {
        var leaf = level.getBlockState(pos);
        return leaf.is(RDWoodBlocks.PEACH_FRUIT_LEAVES.asBlock()) && !leaf.getValue(LeavesBlock.PERSISTENT)
                && leaf.getValue(FruitLeavesBlock.AGE_PROPERTY) == FruitLeavesBlock.MAX_AGE
                && level.getBiome(pos).is(HeavenBiomes.key(HeavenTerrain.Region.PEACH_GROVE));
    }

    private static List<HeavenOuting> orchard(ServerLevel level, BlockPos here) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return List.of();
        var choices = new ArrayList<HeavenOuting>();
        // Search the near edge of the grove only on departure, never during path following.
        for (var column : BlockPos.betweenClosed(new BlockPos(-62, 146, 104), new BlockPos(-40, 146, 136))) {
            if (!loaded(level, column) || column.distSqr(here) > 26 * 26) continue;
            int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            var stand = column.atY(floor);
            if (!walkable(level, stand) || !level.getBlockState(stand.below()).is(Blocks.GRASS_BLOCK)) continue;
            for (int height = 2; height <= 6; height++) {
                var leaf = stand.above(height);
                if (ripe(level, leaf)) {
                    choices.add(new HeavenOuting(Activity.PICK, stand.immutable(), leaf.immutable(), null));
                    break;
                }
                if (!level.isEmptyBlock(leaf)) break;
            }
        }
        choices.sort(Comparator.comparingDouble(choice -> choice.stand.distSqr(here)));
        return choices;
    }

    private boolean canPick(ServerLevel level) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING) || !ripe(level, focus)) return false;
        for (int y = stand.getY() + 2; y < focus.getY(); y++) {
            if (!level.isEmptyBlock(stand.atY(y))) return false;
        }
        return true;
    }

    boolean available(ServerLevel level) {
        if (!loaded(level, focus) || !walkable(level, stand)) return false;
        if (activity != Activity.FLOWERS && level.players().stream().anyMatch(player -> player.isAlive()
                && !player.isSpectator() && (player.distanceToSqr(stand.getBottomCenter()) < 2.25
                || player.distanceToSqr(focus.getCenter()) < 6.25))) return false;
        return switch (activity) {
            case FISH -> level.getBlockState(focus).is(Blocks.WATER) && level.getFluidState(focus).isSource()
                    && level.isEmptyBlock(focus.above()) && level.getBlockState(focus.below()).is(Blocks.WATER);
            case GO -> HeavenGo.available(level, focus);
            case CHAT -> level.getBlockState(focus.below()).is(RDWoodBlocks.PEACH_BUNDLE.planks().asBlock())
                    && level.getBlockState(focus.above(4)).is(RDWoodBlocks.PEACH_BUNDLE.planks().asBlock());
            case PICK -> canPick(level);
            case FLOWERS -> flower(level, focus);
            default -> false;
        };
    }
}
