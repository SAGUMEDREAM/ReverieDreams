package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import com.google.common.collect.Iterables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/** Incremental, server-thread-only paste. Players wait at their origin until the shell and both spawns are ready. */
final class ArenaConstruction {
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private final ArenaPool.Lease lease;
    private final BlockPos corner;
    private final Vec3i size;
    private final Iterator<BlockPos> oldSections;
    private final List<StructureTemplate.StructureBlockInfo> blocks;
    private final Iterator<BlockPos> shell;
    private Iterator<BlockPos> clearing = Collections.emptyIterator();
    private int cursor;
    int progress() {
        if (lease.field() != null) return lease.field().progress();
        return 100 * cursor / Math.max(1, blocks.size());
    }

    static int extent(ArenaPool.Scene scene) {
        var size = scene.template().getSize();
        var c = scene.map().center();
        return Math.max(scene.map().radius() + 1, Math.max(Math.max(c.getX(), c.getZ()),
                Math.max(size.getX() - c.getX() - 1, size.getZ() - c.getZ() - 1)));
    }

    ArenaConstruction(ArenaPool.Lease lease, int oldRadius) {
        this.lease = lease;
        if (lease.field() != null) {
            corner = BlockPos.ZERO;
            size = Vec3i.ZERO;
            blocks = List.of();
            oldSections = shell = Collections.emptyIterator();
            return;
        }
        var scene = lease.scene();
        var center = lease.center();
        corner = center.subtract(scene.map().center());
        size = scene.template().getSize();
        blocks = ((StructureTemplateAccessor) scene.template()).reverie$getPalettes().getFirst().blocks();
        oldSections = oldRadius == 0 ? Collections.emptyIterator() : BlockPos.betweenClosed(
                (center.getX() - oldRadius) >> 4, (center.getY() - 127) >> 4, (center.getZ() - oldRadius) >> 4,
                (center.getX() + oldRadius) >> 4, (center.getY() + 127) >> 4, (center.getZ() + oldRadius) >> 4).iterator();
        int hi = scene.map().radius() + 1, lo = -hi, top = scene.map().height();
        // Six faces only. Skip the empty half-million-block interior and consume mutable positions lazily.
        var faces = new ArrayList<Iterable<BlockPos>>(6);
        faces.add(BlockPos.betweenClosed(center.offset(lo, -1, lo), center.offset(hi, -1, hi)));
        faces.add(BlockPos.betweenClosed(center.offset(lo, top, lo), center.offset(hi, top, hi)));
        for (int side : new int[]{lo, hi}) {
            faces.add(BlockPos.betweenClosed(center.offset(side, 0, lo), center.offset(side, top - 1, hi)));
            faces.add(BlockPos.betweenClosed(center.offset(lo + 1, 0, side), center.offset(hi - 1, top - 1, side)));
        }
        shell = Iterables.concat(faces).iterator();
    }

    boolean step(ServerLevel level, int budget, long nanos) {
        long started = System.nanoTime();
        if (lease.field() != null) {
            if (!lease.field().step(level, started + nanos)) return false;
            ArenaPool.cleanEntities(level, lease);
            return true;
        }
        int loads = 0;
        int remainingWrites = budget / 4;
        while (budget-- > 0) {
            if (remainingWrites <= 0 || ((budget & 63) == 0 && System.nanoTime() - started >= nanos)) return false;
            if (clearing.hasNext()) {
                var pos = clearing.next();
                if (!level.isEmptyBlock(pos)) {
                    ArenaProtection.place(level, pos, Blocks.AIR.defaultBlockState(), FLAGS);
                    remainingWrites--;
                }
            } else if (oldSections.hasNext()) {
                if (++loads > 16) return false;
                var section = oldSections.next();
                var chunk = level.getChunk(section.getX(), section.getZ());
                var start = new BlockPos(section.getX() << 4, section.getY() << 4, section.getZ() << 4);
                if (!chunk.getSection(level.getSectionIndex(start.getY())).hasOnlyAir())
                    clearing = BlockPos.betweenClosed(start, start.offset(15, 15, 15)).iterator();
            } else if (cursor < blocks.size()) {
                var info = blocks.get(cursor++);
                var pos = info.pos();
                if (pos.getX() < 0 || pos.getX() >= size.getX() || pos.getY() < 0 || pos.getY() >= size.getY()
                        || pos.getZ() < 0 || pos.getZ() >= size.getZ())
                    throw new IllegalArgumentException("Block outside declared arena size: " + pos);
                // Scenery only. Never import mobs, inventory contents, commands or arbitrary block-entity NBT.
                var state = info.state();
                if (state.isAir() || state.is(Blocks.STRUCTURE_VOID) || state.is(Blocks.STRUCTURE_BLOCK)
                        || state.is(Blocks.JIGSAW)) continue;
                if (state.is(Blocks.COMMAND_BLOCK) || state.is(Blocks.REPEATING_COMMAND_BLOCK)
                        || state.is(Blocks.CHAIN_COMMAND_BLOCK) || state.is(Blocks.SPAWNER)
                        || state.is(Blocks.TRIAL_SPAWNER) || state.is(Blocks.NETHER_PORTAL)
                        || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY))
                    throw new IllegalArgumentException("Interactive block in arena: " + state);
                var target = corner.offset(pos);
                if (!level.getChunkSource().hasChunk(target.getX() >> 4, target.getZ() >> 4) && ++loads > 2) {
                    cursor--;
                    return false;
                }
                ArenaProtection.place(level, target, state, FLAGS);
                remainingWrites--;
            } else if (shell.hasNext()) {
                var pos = shell.next();
                if (level.isEmptyBlock(pos)) ArenaProtection.place(level, pos, Blocks.BARRIER.defaultBlockState(), FLAGS);
            } else {
                return true;
            }
        }
        return false;
    }
}
