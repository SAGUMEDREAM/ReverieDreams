package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldBiomes;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.util.Util;

public final class NetherworldLang {
    private NetherworldLang() {}

    public static void add(TranslationBuilder builder, TranslationTable text) {
        builder.add(RDBuiltinLevels.NETHERWORLD.identifier().toLanguageKey("dimension"), text.get("netherworld.dimension"));
        builder.add("landmark.reverie_dreams.netherworld/hakugyokurou", text.get("netherworld.hakugyokurou"));
        for (var region : Region.values()) {
            var id = NetherworldBiomes.key(region).identifier();
            builder.add(Util.makeDescriptionId("biome", id), text.get("biome." + id.getPath()));
        }
        builder.add(RDEntityTypes.GARDEN_WISP.value(), text.get("netherworld.garden_wisp"));
        builder.add(RDEntityTypes.RETURNING_BUTTERFLY.value(), text.get("netherworld.returning_butterfly"));
        builder.add(RDEntityTypes.FERRY_SPIRIT.value(), text.get("netherworld.ferry_spirit"));
        builder.add(RDEntityTypes.GRAVE_LANTERN.value(), text.get("netherworld.grave_lantern"));
        text.addGroup(builder, "netherworld.message.", "netherworld.reverie_dreams.");
    }
}
