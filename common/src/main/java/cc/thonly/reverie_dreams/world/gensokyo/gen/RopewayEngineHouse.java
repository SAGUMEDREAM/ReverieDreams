package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;

/** Adapt the Moriya engine house during generation or on an explicit administrator request. */
public final class RopewayEngineHouse {
    private static final Identifier STATION = Identifier.parse("reverie_dreams:moriya_cable_station");
    private static final Identifier TEMPLATE = Identifier.parse("reverie_dreams:gensokyo/moriya_cable_station");
    private static final Identifier CUSHION = Identifier.parse("reverie_dreams:white_zabuton");
    private static final BlockPos ORIGIN = new BlockPos(5620, 817, 4845);
    private static final BlockPos CABIN = new BlockPos(5613, 820, 4835);
    private static final AABB WORK_AREA = new AABB(5612, 818, 4833, 5615, 824, 4837);
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private RopewayEngineHouse() {}

    /** Called on the server thread by the operator-only refit command. Never queues a delayed write. */
    public static int refit(ServerPlayer player, boolean apply) {
        var level = player.level();
        try {
            if (!CABIN.closerToCenterThan(player.position(), 24)
                    || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                    || !RopewayStations.installed(level, true))
                return reject(player, "请到幻想乡守矢上站旧车厢 24 格内，确认运营站台和呼叫柱已安装。");
            var chunk = level.getChunkSource().getChunkNow(CABIN.getX() >> 4, CABIN.getZ() >> 4);
            if (chunk == null || !level.areEntitiesLoaded(chunk.getPos().pack()))
                return reject(player, "上站区块或实体尚未加载，请稍后重试。");
            var structures = generator.prepareAuthoredStructures(level).getNow(null);
            if (structures == null) return reject(player, "固定地图目录正在准备，请稍后重试。");
            if (generator.mapData().anchors().stream().noneMatch(anchor -> applies(generator.mapId(), anchor))
                    || structures.updates().paused(STATION.toString()))
                return reject(player, "上站位置或模板不符，或正在更新，已取消。");
            var blueprint = structures.blueprint(STATION).getNow(null);
            if (blueprint == null) return reject(player, "上站蓝图正在准备，请稍后重试。");
            var slice = blueprint.chunks().get(chunk.getPos().pack());
            if (slice == null || blueprint.version() != 1 || !STATION.toString().equals(blueprint.id()))
                return reject(player, "无法确认上站旧蓝图版本，已取消。");
            var plan = RopewayRefit.inspect(slice, chunk::getBlockState);
            if (plan.problem() != null) return reject(player, plan.problem());
            if (plan.edits().isEmpty()) {
                player.sendSystemMessage(Component.literal("守矢上站已改造，无需写入。"));
                return 1;
            }
            if (!level.getEntitiesOfClass(Entity.class, WORK_AREA, entity -> true).isEmpty())
                return reject(player, "旧车厢内有玩家、物品或其他实体，请清空后再试。");
            for (var edit : plan.edits()) {
                if (chunk.getBlockEntities().containsKey(edit.pos()) || !level.mayInteract(player, edit.pos()))
                    return reject(player, "检测到方块实体或没有施工权限，已取消。位置 " + edit.pos().toShortString());
            }
            if (!apply) {
                player.sendSystemMessage(Component.literal("守矢上站符合旧蓝图。将清除 37 格旧车体，改挂 2 个轮子。预览未写入，确认后使用 /ropeway refit apply。"));
                return 1;
            }
            plan.apply(chunk::getBlockState, (pos, state) -> level.setBlock(pos, state, FLAGS));
            player.sendSystemMessage(Component.literal("守矢上站已清除旧车体并改挂两只轮子，共改动 39 格。"));
            return 1;
        } catch (RuntimeException failure) {
            ReverieDreams.LOGGER.error("Upper ropeway station refit failed for {} at {}", player.getUUID(), CABIN, failure);
            return reject(player, failure instanceof RopewayRefit.WriteFailure ? failure.getMessage()
                    : "上站改造检查异常，请查看服务器日志。");
        }
    }

    private static int reject(ServerPlayer player, String reason) {
        player.sendSystemMessage(Component.literal(reason));
        return 0;
    }

    static boolean applies(Identifier map, GensokyoMapData.Anchor anchor) {
        return STATION.equals(anchor.id()) && TEMPLATE.equals(anchor.template())
                && GensokyoChunkGenerator.DEFAULT_MAP.equals(map) && ORIGIN.equals(anchor.pos())
                && "CLOCKWISE_180".equals(anchor.rotation()) && "NONE".equals(anchor.mirror())
                && anchor.scale() == 1 && anchor.integrity() == 1;
    }

    /** World coordinates after the template's 180-degree rotation. Keep the floor, shelves and drive shaft. */
    static BlockState fit(BlockPos pos, BlockState state) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (x < 5612 || x > 5614 || z < 4833 || z > 4836 || y < 818 || y > 823) return state;
        boolean side = x != 5613;
        boolean corner = side && (z == 4834 || z == 4836);
        // The forward pulleys can hang directly from the transverse timber at Y824.
        // The other pair rested on the mock cabin roof and has no beam overhead.
        if (y == 823 && corner && state.is(Blocks.GRINDSTONE)
                && state.getValue(GrindstoneBlock.FACE) == AttachFace.FLOOR) {
            return z == 4834 ? state.setValue(GrindstoneBlock.FACE, AttachFace.CEILING)
                    : Blocks.AIR.defaultBlockState();
        }
        boolean cabin = switch (y) {
            case 818 -> z >= 4834 && state.is(Blocks.SPRUCE_TRAPDOOR);
            case 819 -> z == 4833 ? state.is(Blocks.SPRUCE_TRAPDOOR)
                    : side && CUSHION.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
            case 820, 821 -> corner && state.is(Blocks.SPRUCE_FENCE);
            case 822 -> z == 4835 ? state.is(Blocks.SPRUCE_SLAB)
                    : z >= 4834 && state.is(Blocks.SPRUCE_STAIRS);
            default -> false;
        };
        return cabin ? Blocks.AIR.defaultBlockState() : state;
    }
}
