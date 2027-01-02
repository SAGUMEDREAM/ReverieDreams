package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OldCapitalRoofMaterialTest {
    @Test void generatedRoofsUseVanillaTilesWithoutDirectionalSlabProperties() throws Exception {
        Path root = Path.of(System.getProperty("oldcapital.roof.generated-root", "src/generated/resources"))
                .resolve("data/reverie_dreams/structure/gensokyo");
        int checked = 0;
        try (var files = Files.walk(root)) {
            for (var file : files.filter(p -> p.toString().endsWith(".nbt")).toList()) {
                String relative = root.relativize(file).toString().replace('\\', '/');
                if (!relative.startsWith("old_capital_") && !relative.startsWith("former_capital/old_capital_")
                        && !relative.startsWith("former_capital/town_house_")) continue;
                var template = NbtIo.readCompressed(file, NbtAccounter.create(16L * 1024 * 1024));
                boolean tiled = false;
                for (var raw : template.getListOrEmpty("palette")) {
                    var state = (CompoundTag) raw;
                    String name = state.getStringOr("Name", "");
                    assertFalse(name.startsWith("reverie_dreams:kawara_tiles"), relative);
                    if (!name.startsWith("minecraft:deepslate_tile")) continue;
                    tiled = true;
                    if (!name.endsWith("_stairs"))
                        assertFalse(state.getCompoundOrEmpty("Properties").contains("facing"), relative);
                }
                assertTrue(tiled, relative);
                assertEquals(10, template.getCompoundOrEmpty("reverie_structure_metadata").getIntOr("content_version", -1), relative);
                checked++;
            }
        }
        assertEquals(23, checked);
    }

    @Test void registeredFestivalRoofMaterialsMatchTheGeneratedBuildings() throws Exception {
        // Inspect the factory without initializing mod registries in a plain JUnit JVM.
        String resource = "/cc/thonly/reverie_dreams/world/gensokyo/gen/OldCapitalFestival$Materials.class";
        ClassModel model;
        try (var input = getClass().getResourceAsStream(resource)) {
            assertNotNull(input);
            model = ClassFile.of().parse(input.readAllBytes());
        }
        var factory = model.methods().stream().filter(method -> method.methodName().equalsString("registered"))
                .findFirst().orElseThrow();
        Set<String> fields = new HashSet<>();
        for (var instruction : factory.code().orElseThrow()) {
            if (instruction instanceof FieldInstruction field && field.opcode() == Opcode.GETSTATIC)
                fields.add(field.owner().asInternalName() + "." + field.name().stringValue());
        }
        String vanilla = "net/minecraft/world/level/block/Blocks.";
        assertTrue(fields.contains(vanilla + "DEEPSLATE_TILES"));
        assertTrue(fields.contains(vanilla + "DEEPSLATE_TILE_SLAB"));
        assertFalse(fields.stream().anyMatch(field -> field.contains("KAWARA_TILES")));
    }
}
