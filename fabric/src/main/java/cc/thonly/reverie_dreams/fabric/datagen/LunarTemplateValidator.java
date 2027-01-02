package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.world.moon.field.LunarSite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.HashSet;

/** Check the packaged lunar structures when generating their worldgen registries. */
final class LunarTemplateValidator {
    private LunarTemplateValidator() {}

    static void validateAll() {
        validateResource(LunarSite.HARBOR);
        for (var site : LunarSite.values()) {
            for (var id : site.templates()) {
                if (id.getPath().startsWith("lunar_field/")) validateResource(id);
            }
        }
    }

    private static void validateResource(Identifier id) {
        String resource = "/data/" + id.getNamespace() + "/structure/" + id.getPath() + ".nbt";
        try (var input = LunarTemplateValidator.class.getResourceAsStream(resource)) {
            if (input == null) throw new IllegalStateException("Missing lunar structure " + resource);
            validate(NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap()));
        } catch (IOException | IllegalArgumentException error) {
            throw new IllegalStateException("Invalid lunar structure " + resource, error);
        }
    }

    private static int coordinate(ListTag list, int axis) {
        if (list.size() != 3) throw new IllegalArgumentException("Expected three coordinates");
        return list.getIntOr(axis, -1);
    }

    private static void validate(CompoundTag template) {
        var size = template.getListOrEmpty("size");
        int w = coordinate(size, 0), h = coordinate(size, 1), d = coordinate(size, 2);
        if (w < 1 || h < 1 || d < 1 || w > 96 || h > 128 || d > 96) throw new IllegalArgumentException("Invalid size " + size);
        var palette = template.getListOrEmpty("palette");
        for (var entry : palette.compoundStream().toList()) {
            var id = Identifier.parse(entry.getStringOr("Name", ""));
            var block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(() -> new IllegalArgumentException("Unknown block " + id));
            var props = entry.getCompoundOrEmpty("Properties");
            for (var name : props.keySet()) {
                var prop = block.getStateDefinition().getProperty(name);
                if (prop == null || prop.getValue(props.getStringOr(name, "")).isEmpty())
                    throw new IllegalArgumentException("Invalid state " + entry);
            }
        }
        var occupied = new HashSet<Integer>();
        for (var block : template.getListOrEmpty("blocks").compoundStream().toList()) {
            var pos = block.getListOrEmpty("pos");
            int x = coordinate(pos, 0), y = coordinate(pos, 1), z = coordinate(pos, 2);
            int state = block.getIntOr("state", -1);
            if (state < 0 || state >= palette.size() || x < 0 || y < 0 || z < 0 || x >= w || y >= h || z >= d
                    || !occupied.add((y * d + z) * w + x)) throw new IllegalArgumentException("Invalid or duplicate block " + block);
        }
        if (occupied.isEmpty()) throw new IllegalArgumentException("Empty structure");
    }
}
