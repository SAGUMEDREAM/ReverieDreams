package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Single-palette art. Index once per level, then install only the current chunk during FEATURES. */
final class NetherworldGardens {
    private record Lot(String name, int x, int y, int z, int width, int height, int depth) {}
    private static final Lot APPROACH = new Lot("approach", -94, 75, 44, 189, 101, 239);
    private static final List<Lot> LOTS = List.of(
            new Lot("hakugyokurou", -94, 140, -82, 189, 32, 126),
            APPROACH,
            new Lot("saigyou_ayakashi", -94, 140, -164, 189, 68, 82));

    private volatile Map<ChunkPos, List<StructureBlockInfo>> estate;
    private final NetherworldGrove grove = new NetherworldGrove();

    void place(ServerLevel level, long seed, ChunkAccess chunk) {
        var cp = chunk.getPos();
        grove.decorate(level, seed, chunk);
        if (cp.getMaxBlockX() < -94 || cp.getMinBlockX() > 94
                || cp.getMaxBlockZ() < -164 || cp.getMinBlockZ() > 282) return;
        for (var info : index(level).getOrDefault(cp, List.of())) {
            var state = info.state();
            var pos = info.pos();
            chunk.setBlockState(pos, state, Block.UPDATE_NONE);
            if (state.hasBlockEntity()) {
                // Never copy a template inventory. Only the designated barrels receive a deferred loot table.
                var entity = ((EntityBlock) state.getBlock()).newBlockEntity(pos, state);
                if (entity instanceof BarrelBlockEntity barrel) NetherworldLoot.assign(barrel, seed);
                if (entity != null) chunk.setBlockEntity(entity);
            }
        }
    }

    private Map<ChunkPos, List<StructureBlockInfo>> index(ServerLevel level) {
        var ready = estate;
        if (ready != null) return ready;
        synchronized (this) {
            if (estate != null) return estate;
            var sections = new HashMap<ChunkPos, List<StructureBlockInfo>>();
            for (var lot : LOTS) {
                for (var block : blocks(level, lot.name)) {
                    var p = block.pos();
                    if (p.getX() < 0 || p.getX() >= lot.width || p.getY() < 0 || p.getY() >= lot.height
                            || p.getZ() < 0 || p.getZ() >= lot.depth) {
                        throw new IllegalStateException("Outside netherworld lot " + lot.name + " at " + p);
                    }
                    var at = p.offset(lot.x, lot.y, lot.z);
                    var cp = new ChunkPos(at.getX() >> 4, at.getZ() >> 4);
                    sections.computeIfAbsent(cp, ignored -> new ArrayList<>())
                            .add(new StructureBlockInfo(at, block.state(), null));
                }
            }
            sections.replaceAll((pos, list) -> List.copyOf(list));
            return estate = Map.copyOf(sections);
        }
    }

    static void forEachApproachBlock(ServerLevel level, Consumer<BlockPos> consumer) {
        for (var info : blocks(level, APPROACH.name)) {
            if (!info.state().isAir()) consumer.accept(info.pos().offset(APPROACH.x, APPROACH.y, APPROACH.z));
        }
    }

    static List<StructureBlockInfo> blocks(ServerLevel level, String name) {
        var key = ReverieDreams.id("netherworld/" + name);
        var template = level.getStructureManager().get(key).orElseThrow(
                () -> new IllegalStateException("Missing netherworld template " + key));
        var access = (StructureTemplateAccessor) (Object) template;
        var palettes = access.reverie$getPalettes();
        if (palettes.size() != 1 || !access.reverie$getEntities().isEmpty()) {
            throw new IllegalStateException("Expected one block palette without entities in " + key);
        }
        var blocks = palettes.getFirst().blocks();
        if (blocks.isEmpty() || blocks.stream().anyMatch(block -> block.nbt() != null)) {
            throw new IllegalStateException("Expected a nonempty, state-only template for " + key);
        }
        return blocks;
    }
}
