package cc.thonly.reverie_dreams.world.moon.lunarcity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

class LunarPlanTest {
    /** A lot's size decides which chunks build it, so a stale size cuts the building off at a chunk edge. */
    @Test
    void everyPlannedBuildingHasATemplateOfItsSize() throws IOException {
        var templates = read("/data/reverie_dreams/lunar_capital/plan.nbt").getListOrEmpty("templates");
        assertFalse(templates.isEmpty());
        for (var template : templates.compoundStream().toList()) {
            var id = Identifier.parse(template.getStringOr("id", ""));
            var size = read("/data/" + id.getNamespace() + "/structure/" + id.getPath() + ".nbt").getListOrEmpty("size");
            assertEquals(
                    List.of(template.getIntOr("width", 0), template.getIntOr("height", 0), template.getIntOr("depth", 0)),
                    List.of(size.getIntOr(0, 0), size.getIntOr(1, 0), size.getIntOr(2, 0)),
                    id.toString());
        }
    }

    private static CompoundTag read(String resource) throws IOException {
        try (var stream = LunarPlanTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, resource);
            return NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
        }
    }
}
