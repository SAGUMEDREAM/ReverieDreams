package cc.thonly.reverie_dreams.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZabutonTemplateTest {
    @Test
    void tenguCushionsRestOnTopOfPlankFloors() throws IOException {
        Path root = Path.of("src/main/resources/data/reverie_dreams/structure/gensokyo");
        int checked = 0;
        try (var files = Files.newDirectoryStream(root, "tengu_*.nbt")) {
            for (Path file : files) {
                var template = NbtIo.readCompressed(file, NbtAccounter.create(16L * 1024 * 1024));
                var palette = template.getListOrEmpty("palette");
                var blocks = new HashMap<BlockPos, CompoundTag>();
                for (var raw : template.getListOrEmpty("blocks")) {
                    var block = (CompoundTag) raw;
                    var pos = block.getListOrEmpty("pos");
                    var key = new BlockPos(pos.getIntOr(0, -1), pos.getIntOr(1, -1), pos.getIntOr(2, -1));
                    blocks.put(key, palette.getCompoundOrEmpty(block.getIntOr("state", -1)));
                }
                for (var entry : blocks.entrySet()) {
                    var state = entry.getValue();
                    if (!state.getStringOr("Name", "").endsWith("zabuton")) continue;
                    var below = blocks.get(entry.getKey().below());
                    if (below == null || !below.getStringOr("Name", "").endsWith("_planks")) continue;
                    assertEquals("floor", state.getCompoundOrEmpty("Properties").getStringOr("support", "floor"),
                            file.getFileName() + " at " + entry.getKey());
                    checked++;
                }
            }
        }
        assertTrue(checked > 0, "No cushions on plank floors found in the tengu templates");
    }
}
