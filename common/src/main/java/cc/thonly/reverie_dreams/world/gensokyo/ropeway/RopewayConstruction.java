package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One survey, in click order. The live line remains untouched until the last fitting. */
final class RopewayConstruction {
    record Mark(BlockPos block, Direction facing) {
        Mark {
            block = block.immutable();
        }

        BlockPos dock() {
            return RopewayLine.dock(block, facing);
        }
    }

    /** A regular click quotes the job. Only a different gesture at the same station can cut it. */
    record Cut(RopewayLine line, BlockPos station, long expires) {
        boolean matches(RopewayLine current, BlockPos clicked, long tick) {
            return station.equals(clicked) && tick <= expires && line.equals(current);
        }
    }

    private final int lineId;
    private final List<Mark> wheels = new ArrayList<>();
    private Mark first;
    private Mark last;
    private boolean quoted;
    private boolean creativeQuote;

    RopewayConstruction(int lineId, Mark first) {
        this.lineId = lineId;
        this.first = first;
    }

    int lineId() { return lineId; }
    boolean editing() { return lineId != 0; }
    boolean startsAt(BlockPos block) { return first.block().equals(block); }
    boolean endsAt(BlockPos block) { return last != null && last.block().equals(block); }
    boolean complete() { return last != null; }
    int wheelCount() { return wheels.size(); }

    void station(Mark mark) {
        if (mark.equals(first) || mark.equals(last)) return;
        if (startsAt(mark.block())) first = mark;
        else last = mark;
        quoted = false;
    }

    boolean wheel(Mark mark) {
        int index = wheelAt(mark.block());
        if (index >= 0 && mark.equals(wheels.get(index))) return true;
        if (index >= 0) wheels.set(index, mark);
        else if (wheels.size() < 8) wheels.add(mark);
        else return false;
        quoted = false;
        return true;
    }

    private int wheelAt(BlockPos block) {
        for (int i = 0; i < wheels.size(); i++) {
            if (wheels.get(i).block().equals(block)) return i;
        }
        return -1;
    }

    boolean unhook(BlockPos block) {
        if (endsAt(block)) last = null;
        else {
            int index = wheelAt(block);
            if (index < 0) return false;
            wheels.remove(index);
        }
        quoted = false;
        return true;
    }

    RopewayLine line(int nextId, UUID owner) {
        if (!complete()) throw new IllegalStateException("Incomplete ropeway survey");
        var nodes = new ArrayList<BlockPos>(wheels.size() + 2);
        nodes.add(first.dock());
        for (var wheel : wheels) nodes.add(wheel.dock());
        nodes.add(last.dock());
        return new RopewayLine(editing() ? lineId : nextId, owner, nodes, first.block(), last.block(),
                wheels.stream().map(Mark::block).toList());
    }

    void quoted(boolean creative) {
        quoted = true;
        creativeQuote = creative;
    }

    void invalidateQuote() {
        quoted = false;
    }

    boolean canConfirm(BlockPos station, boolean creative) {
        return quoted && creativeQuote == creative && endsAt(station);
    }
}
