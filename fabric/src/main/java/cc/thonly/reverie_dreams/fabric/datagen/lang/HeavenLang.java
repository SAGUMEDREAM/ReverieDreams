package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.heaven.HeavenBiomes;
import cc.thonly.reverie_dreams.world.heaven.HeavenSpecies;
import cc.thonly.reverie_dreams.world.heaven.HeavenTerrain.Region;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.util.Util;

public final class HeavenLang {
    private HeavenLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        builder.add(RDItems.CELESTIAL_PEACH.asItem(), text.get("heaven.celestial_peach"));
        builder.add(RDBlocks.CLOUDSTONE.asBlock(), text.get("heaven.cloudstone"));
        builder.add(RDBlocks.CLOUDSTONE_BRICKS.asBlock(), text.get("heaven.cloudstone_bricks"));
        builder.add(RDItems.RAIJU_FANG.asItem(), text.get("heaven.raiju_fang"));
        for (var species : HeavenSpecies.values()) {
            builder.add(RDEntityTypes.HEAVEN_FAUNA.get(species).value(), text.get("heaven." + species.id));
        }
        builder.add(RDEntityTypes.HEAVEN_DWELLER.value(), text.get("heaven.heaven_dweller"));
        builder.add(RDBuiltinLevels.HEAVEN.identifier().toLanguageKey("dimension"), text.get("heaven.dimension"));
        for (var region : Region.values()) {
            var id = HeavenBiomes.key(region).identifier();
            builder.add(Util.makeDescriptionId("biome", id), text.get("biome." + id.getPath()));
        }
        text.addGroup(builder, "heaven.message.", "message.reverie_dreams.heaven.");
    }
}
