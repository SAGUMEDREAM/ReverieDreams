package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractPaletteProvider;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Exports the registered block list for the map editor's block palette.
 * Colors are map colors, used only for editor previews; block textures/IDs remain authoritative.
 */
@SuppressWarnings({"deprecation", "ConstantValue"})
public class BlockPaletteProvider extends AbstractPaletteProvider {
    private static final int FORMAT_VERSION = 1;

    public BlockPaletteProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    protected void generate(HolderLookup.Provider provider, PaletteOutput output) {
        var blocks = new ArrayList<ColorEntry>();
        var states = new LinkedHashMap<Identifier, StateEntry>();
        BuiltInRegistries.BLOCK.stream()
                .sorted(Comparator.comparing(block -> block.builtInRegistryHolder().key().identifier().toString()))
                .forEach(block -> {
                    Identifier id = block.builtInRegistryHolder().key().identifier();
                    blocks.add(new ColorEntry(id, colorOf(block)));

                    var properties = new LinkedHashMap<String, List<String>>();
                    var defaults = new LinkedHashMap<String, String>();
                    BlockState defaultState = block.defaultBlockState();
                    block.getStateDefinition().getProperties().stream()
                            .sorted(Comparator.comparing(Property::getName))
                            .forEach(property -> {
                                properties.put(property.getName(), valuesOf(property));
                                defaults.put(property.getName(), defaultOf(property, defaultState));
                            });
                    states.put(id, new StateEntry(properties, defaults));
                });

        output.write("blocks", Blocks.CODEC, new Blocks(FORMAT_VERSION, blocks));
        output.write("block_states", States.CODEC, new States(FORMAT_VERSION, states));
    }

    private static String colorOf(Block block) {
        MapColor mapColor = block.defaultMapColor();
        int argb = mapColor == null
                ? 0xFFFFFFFF
                : mapColor.calculateARGBColor(MapColor.Brightness.NORMAL);
        return String.format(Locale.ROOT, "#%06x", argb & 0xFFFFFF);
    }

    private static <T extends Comparable<T>> List<String> valuesOf(Property<T> property) {
        return property.getPossibleValues().stream().map(property::getName).sorted().toList();
    }

    private static <T extends Comparable<T>> String defaultOf(Property<T> property, BlockState state) {
        return property.getName(state.getValue(property));
    }

    @Override
    public String getName() {
        return "Gensokyo block palette";
    }

    private record Blocks(int formatVersion, List<ColorEntry> blocks) {
        private static final Codec<Blocks> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("format_version").forGetter(Blocks::formatVersion),
                ColorEntry.CODEC.listOf().fieldOf("blocks").forGetter(Blocks::blocks)
        ).apply(instance, Blocks::new));
    }

    private record States(int formatVersion, Map<Identifier, StateEntry> blocks) {
        private static final Codec<States> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("format_version").forGetter(States::formatVersion),
                Codec.unboundedMap(Identifier.CODEC, StateEntry.CODEC).fieldOf("blocks").forGetter(States::blocks)
        ).apply(instance, States::new));
    }

    private record StateEntry(Map<String, List<String>> properties, Map<String, String> defaults) {
        private static final Codec<StateEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).fieldOf("properties").forGetter(StateEntry::properties),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("defaults").forGetter(StateEntry::defaults)
        ).apply(instance, StateEntry::new));
    }
}
