package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractPaletteProvider;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;

import java.util.Comparator;
import java.util.Locale;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Exports the complete biome registry for the map editor's biome palette.
 * This includes vanilla biomes as well as biomes registered by mods.
 */
public class BiomePaletteProvider extends AbstractPaletteProvider {
    public BiomePaletteProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    protected void generate(HolderLookup.Provider provider, PaletteOutput output) {
        var biomes = provider.lookupOrThrow(Registries.BIOME).listElements()
                .map(holder -> holder.key().identifier())
                .sorted(Comparator.comparing(Identifier::toString))
                .map(id -> new ColorEntry(id, colorOf(id)))
                .toList();
        output.write("biomes", Biomes.CODEC, new Biomes(1, biomes));
    }

    private record Biomes(int formatVersion, List<ColorEntry> biomes) {
        private static final Codec<Biomes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("format_version").forGetter(Biomes::formatVersion),
                ColorEntry.CODEC.listOf().fieldOf("biomes").forGetter(Biomes::biomes)
        ).apply(instance, Biomes::new));
    }

    private static String colorOf(Identifier id) {
        String landmark = switch (id.toString()) {
            case ReverieDreams.MOD_ID + ":gensokyo_phantom_meadow" -> "#9bc46b";
            case ReverieDreams.MOD_ID + ":gensokyo_muenzuka" -> "#af89ba";
            case ReverieDreams.MOD_ID + ":gensokyo_garden_of_the_sun" -> "#e4bd42";
            case ReverieDreams.MOD_ID + ":gensokyo_bamboo_forest" -> "#79a646";
            case ReverieDreams.MOD_ID + ":gensokyo_jungle" -> "#4d7e3b";
            default -> null;
        };
        if (landmark != null) return landmark;
        int hash = id.toString().hashCode();
        float hue = Math.floorMod(hash, 360) / 360.0f;
        int rgb = hslToRgb(hue, 0.42f, 0.52f);
        return String.format(Locale.ROOT, "#%06x", rgb);
    }

    private static int hslToRgb(float hue, float saturation, float lightness) {
        float q = lightness < 0.5f
                ? lightness * (1.0f + saturation)
                : lightness + saturation - lightness * saturation;
        float p = 2.0f * lightness - q;
        float r = hueToRgb(p, q, hue + 1.0f / 3.0f);
        float g = hueToRgb(p, q, hue);
        float b = hueToRgb(p, q, hue - 1.0f / 3.0f);
        int red = Math.round(r * 255.0f);
        int green = Math.round(g * 255.0f);
        int blue = Math.round(b * 255.0f);
        return (red << 16) | (green << 8) | blue;
    }

    private static float hueToRgb(float p, float q, float t) {
        float value = t;
        if (value < 0.0f) {
            value += 1.0f;
        }
        if (value > 1.0f) {
            value -= 1.0f;
        }
        if (value < 1.0f / 6.0f) {
            return p + (q - p) * 6.0f * value;
        }
        if (value < 1.0f / 2.0f) {
            return q;
        }
        if (value < 2.0f / 3.0f) {
            return p + (q - p) * (2.0f / 3.0f - value) * 6.0f;
        }
        return p;
    }

    @Override
    public String getName() {
        return "Gensokyo biome palette";
    }
}
