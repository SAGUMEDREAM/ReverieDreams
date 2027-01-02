package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/** Floor nodes in travel order. Legacy lines have no physical supports between the two stations. */
public record RopewayLine(int id, UUID owner, List<BlockPos> nodes, BlockPos start, BlockPos end,
                          List<BlockPos> supports) {
    public static final Codec<RopewayLine> CODEC = RecordCodecBuilder.<RopewayLine>create(i -> i.group(
            Codec.intRange(2, Integer.MAX_VALUE).fieldOf("id").forGetter(RopewayLine::id),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(RopewayLine::owner),
            BlockPos.CODEC.listOf(2, 10).fieldOf("nodes").forGetter(RopewayLine::nodes),
            BlockPos.CODEC.fieldOf("start").forGetter(RopewayLine::start),
            BlockPos.CODEC.fieldOf("end").forGetter(RopewayLine::end),
            BlockPos.CODEC.listOf(0, 8).optionalFieldOf("supports", List.of()).forGetter(RopewayLine::supports)
    ).apply(i, RopewayLine::new)).validate(line -> {
        String error = line.anchorError();
        return error == null ? DataResult.success(line) : DataResult.error(() -> error);
    });

    public RopewayLine(int id, UUID owner, List<BlockPos> nodes, BlockPos start, BlockPos end) {
        this(id, owner, nodes, start, end, List.of());
    }

    public RopewayLine {
        Objects.requireNonNull(owner);
        nodes = nodes.stream().map(BlockPos::immutable).toList();
        start = start.immutable();
        end = end.immutable();
        supports = supports.stream().map(BlockPos::immutable).toList();
    }

    String anchorError() {
        return RopewaySurvey.stations(nodes, start, end, supports);
    }

    public List<BlockPos> checkpoints() {
        if (supports.isEmpty()) return List.of(start, end);
        var anchors = new ArrayList<BlockPos>(supports.size() + 2);
        anchors.add(start);
        anchors.addAll(supports);
        anchors.add(end);
        return List.copyOf(anchors);
    }

    boolean readyForDeparture(Predicate<BlockPos> stationInstalled, Predicate<BlockPos> supportInstalled) {
        return stationInstalled.test(start) && stationInstalled.test(end) && supports.stream().allMatch(supportInstalled);
    }

    public static BlockPos dock(BlockPos anchor, Direction facing) {
        if (facing.getStepY() != 0) throw new IllegalArgumentException("Vertical ropeway anchor facing " + facing);
        return anchor.above().relative(facing, 4);
    }

    public BlockPos button(boolean upper) {
        return upper ? end : start;
    }

    public RopewayPath path() {
        return RopewayPath.custom(nodes);
    }
}
