package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Authored barrel positions in the fixed estate, in dimension coordinates. */
public enum NetherworldLoot {
    GRAIN("grain", new BlockPos(31, 146, -33), new BlockPos(31, 146, -32)),
    PICNIC("picnic", new BlockPos(31, 146, -31)),
    TEA("tea", new BlockPos(31, 146, -30), new BlockPos(60, 147, 19)),
    GARDEN("garden", new BlockPos(-57, 146, 5), new BlockPos(-57, 146, 7)),
    NURSERY("nursery", new BlockPos(-57, 146, 6)),
    TRAVEL("travel", new BlockPos(58, 146, 19), new BlockPos(59, 146, 19),
            new BlockPos(60, 146, 19), new BlockPos(61, 146, 19)),
    LETTERS("letters", new BlockPos(67, 146, 19), new BlockPos(68, 146, 19),
            new BlockPos(69, 146, 19), new BlockPos(70, 146, 19)),
    KEEPSAKE("keepsake", new BlockPos(69, 147, 19));

    private final ResourceKey<LootTable> key;
    private final List<BlockPos> positions;
    private static final Map<BlockPos, NetherworldLoot> BARRELS = indexBarrels();

    NetherworldLoot(String name, BlockPos... positions) {
        this.key = ResourceKey.create(Registries.LOOT_TABLE, ReverieDreams.id("chest/netherworld/" + name));
        this.positions = List.of(positions);
    }

    public ResourceKey<LootTable> key() {
        return key;
    }

    private static Map<BlockPos, NetherworldLoot> indexBarrels() {
        Map<BlockPos, NetherworldLoot> byPosition = new HashMap<>();
        for (var entry : values()) {
            for (var position : entry.positions) {
                if (byPosition.put(position, entry) != null) {
                    throw new IllegalStateException("Duplicate Netherworld loot assignment at " + position);
                }
            }
        }
        return Map.copyOf(byPosition);
    }

    /** Called only when a template creates a new barrel. Vanilla persists and consumes its table on first use. */
    static void assign(BarrelBlockEntity barrel, long seed) {
        var pos = barrel.getBlockPos();
        var loot = BARRELS.get(pos);
        if (loot == null) return;
        // Include the shelf height so vertically stacked barrels roll independently.
        long roll = NetherworldTerrain.hash(seed ^ pos.asLong(), pos.getX(), pos.getZ());
        barrel.setLootTable(loot.key, roll == 0 ? 1L : roll);
    }
}
