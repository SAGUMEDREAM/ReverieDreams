package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.world.moon.field.LunarSite;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** The lunar field originals are standard, editable structure NBT, without Gensokyo map metadata. */
public final class LunarTemplateProvider implements DataProvider {
    private final PackOutput.PathProvider output;

    public LunarTemplateProvider(FabricPackOutput output) {
        this.output = output.createPathProvider(PackOutput.Target.DATA_PACK, "structure");
    }

    private static Path sources() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path dir = p.resolve("common/src/main/structures");
            if (Files.isDirectory(dir.resolve("lunar_field"))) return dir;
        }
        throw new IllegalStateException("Missing common/src/main/structures/lunar_field");
    }

    @Override public String getName() { return "Lunar field structure templates"; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            Path root = sources();
            var ids = Stream.concat(Stream.of(LunarSite.HARBOR),
                    Stream.of(LunarSite.values()).flatMap(site -> site.templates().stream())
                            .filter(id -> id.getPath().startsWith("lunar_field/"))).toList();
            for (var id : ids) {
                Path source = root.resolve(id.getPath() + ".nbt").normalize();
                if (!source.startsWith(root)) throw new IllegalArgumentException(id.toString());
                try {
                    CompoundTag template = GensokyoTemplateSources.read(source);
                    validate(template);
                    var bytes = new ByteArrayOutputStream();
                    NbtIo.writeCompressed(template, bytes);
                    DataProviderHelper.write(cache, output.file(id, "nbt"), bytes.toByteArray());
                } catch (IOException | RuntimeException error) {
                    throw new IllegalStateException("Could not generate " + id + " from " + source, error);
                }
            }
        });
    }

    private static int coordinate(ListTag list, int axis) {
        if (list.size() != 3) throw new IllegalArgumentException("Expected three coordinates");
        return list.getIntOr(axis, -1);
    }

    static void validate(CompoundTag template) {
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
