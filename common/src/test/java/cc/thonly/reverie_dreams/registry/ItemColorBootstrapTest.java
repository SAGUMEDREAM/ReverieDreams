package cc.thonly.reverie_dreams.registry;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemColorBootstrapTest {
    @Test
    void registryBootstrapRegistersAllDyesWithoutPriorItemColorAccess() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        BuiltInBiRegistryProviders.bootstrap();
        var expectedDyes = Set.of(Items.WHITE_DYE, Items.ORANGE_DYE, Items.MAGENTA_DYE,
                Items.LIGHT_BLUE_DYE, Items.YELLOW_DYE, Items.LIME_DYE, Items.PINK_DYE,
                Items.GRAY_DYE, Items.LIGHT_GRAY_DYE, Items.CYAN_DYE, Items.PURPLE_DYE,
                Items.BLUE_DYE, Items.BROWN_DYE, Items.GREEN_DYE, Items.RED_DYE, Items.BLACK_DYE);
        assertEquals(expectedDyes, BuiltInBiRegistryProviders.ITEM_COLOR.keysStream()
                .map(holder -> holder.value()).collect(Collectors.toSet()));
        assertEquals(16, BuiltInBiRegistryProviders.ITEM_COLOR.values().size());

        BuiltInBiRegistryProviders.bootstrap();
        assertEquals(16, BuiltInBiRegistryProviders.ITEM_COLOR.values().size());
    }
}
