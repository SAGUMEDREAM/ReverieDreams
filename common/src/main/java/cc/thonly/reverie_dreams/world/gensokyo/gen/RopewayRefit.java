package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.update.StructureBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;

/** The whole work area and its surrounding supports lie in chunk (350, 302). */
record RopewayRefit(List<Edit> edits, String problem) {
    record Edit(BlockPos pos, BlockState before, BlockState after) {}

    static RopewayRefit inspect(StructureBlueprint.Slice slice, Function<BlockPos, BlockState> read) {
        var edits = new ArrayList<Edit>();
        int fitted = 0;
        // Top down removes the roof fittings before their supports, then seats before the floor.
        for (int y = 824; y >= 817; y--) {
            for (int x = 5611; x <= 5615; x++) {
                for (int z = 4832; z <= 4837; z++) {
                    var pos = new BlockPos(x, y, z);
                    int packed = StructureBlueprint.pack(pos);
                    var old = slice.stateAt(packed);
                    if (old == null || slice.terrainRepairs().contains(packed))
                        return refused("上站蓝图不完整。位置 " + pos.toShortString());
                    if (y == 824 && z == 4834 && (x == 5612 || x == 5614) && !old.is(Blocks.STRIPPED_DARK_OAK_LOG))
                        return refused("上站蓝图缺少吊轮横梁。位置 " + pos.toShortString());
                    if (y == 817 && !old.is(Blocks.STONE_BRICKS) && !old.is(Blocks.CRACKED_STONE_BRICKS)
                            && !old.is(Blocks.MOSSY_STONE_BRICKS))
                        return refused("上站蓝图缺少原始地砖。位置 " + pos.toShortString());
                    var target = RopewayEngineHouse.fit(pos, old);
                    var current = read.apply(pos);
                    if (!old.equals(current) && !target.equals(current))
                        return refused("站房或支撑已改动，未写入。位置 " + pos.toShortString());
                    if (old.equals(target)) continue;
                    if (old.hasBlockEntity() || target.hasBlockEntity() || slice.blockEntities().containsKey(packed))
                        return refused("蓝图中有受保护的方块实体。位置 " + pos.toShortString());
                    if (current.equals(target)) fitted++;
                    else edits.add(new Edit(pos, old, target));
                }
            }
        }
        if (fitted + edits.size() != 39 || fitted != 0 && !edits.isEmpty())
            return refused("旧车厢与完整的 39 格蓝图不符，可能已局部修改，未写入。");
        return new RopewayRefit(List.copyOf(edits), null);
    }

    private static RopewayRefit refused(String reason) {
        return new RopewayRefit(List.of(), reason);
    }

    void apply(Function<BlockPos, BlockState> read, BiPredicate<BlockPos, BlockState> write) {
        if (problem != null) throw new IllegalStateException(problem);
        for (var edit : edits) {
            if (!edit.before.equals(read.apply(edit.pos)))
                throw new WriteFailure("施工前方块发生变化，未写入。位置 " + edit.pos.toShortString(), null);
        }
        int attempted = 0;
        try {
            for (var edit : edits) {
                attempted++;
                if (!write.test(edit.pos, edit.after))
                    throw new IllegalStateException("Station block write failed at " + edit.pos);
            }
            for (var edit : edits) {
                if (!edit.after.equals(read.apply(edit.pos)))
                    throw new IllegalStateException("Station block verification failed at " + edit.pos);
            }
        } catch (RuntimeException failure) {
            boolean restored = true;
            while (attempted > 0) {
                var edit = edits.get(--attempted);
                try {
                    if (!edit.before.equals(read.apply(edit.pos))) {
                        write.test(edit.pos, edit.before);
                        if (!edit.before.equals(read.apply(edit.pos)))
                            throw new IllegalStateException("Station rollback failed at " + edit.pos);
                    }
                } catch (RuntimeException rollback) {
                    restored = false;
                    if (failure != rollback) failure.addSuppressed(rollback);
                }
            }
            throw new WriteFailure(restored ? "施工失败，已恢复施工前的方块。请查看服务器日志。"
                    : "施工失败且有方块未能恢复，请停止操作并查看服务器日志。", failure);
        }
    }

    static final class WriteFailure extends IllegalStateException {
        WriteFailure(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
