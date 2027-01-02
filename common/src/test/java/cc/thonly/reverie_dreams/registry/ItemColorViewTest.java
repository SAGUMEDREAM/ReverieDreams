package cc.thonly.reverie_dreams.registry;

import cc.thonly.reverie_dreams.registry.content.ItemColor;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ItemColorViewTest {
    private static final Identifier RICE = Identifier.parse("test:rice");
    private static final Identifier STAR = Identifier.parse("test:star");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void entriesAreIsolatedByIdTypeAndColor() {
        var red = new ItemColor(Items.RED_DYE.builtInRegistryHolder(), 0xFF0000L);
        var blue = new ItemColor(Items.BLUE_DYE.builtInRegistryHolder(), 0x0000FFL);
        red.view(String.class).register(RICE, "red rice");
        red.view(String.class).register(STAR, "red star");
        red.view(Integer.class).register(RICE, 42);
        blue.view(String.class).register(RICE, "blue rice");
        assertEquals("red rice", red.view(String.class).get(RICE));
        assertEquals("red star", red.view(String.class).get(STAR));
        assertEquals(42, red.view(Integer.class).get(RICE));
        assertEquals("blue rice", blue.view(String.class).get(RICE));
        assertNull(blue.view(String.class).get(STAR));
    }

    @Test
    void duplicateRegistrationFailsAndLazyCreationRunsOnce() {
        var color = new ItemColor(Items.RED_DYE.builtInRegistryHolder(), 0xFF0000L);
        var view = color.view(Object.class);
        var first = new Object();
        assertSame(first, view.register(RICE, first));
        assertThrows(IllegalStateException.class, () -> view.register(RICE, new Object()));
        assertSame(first, view.get(RICE));
        var calls = new AtomicInteger();
        var created = view.getOrCreate(STAR, () -> { calls.incrementAndGet(); return new Object(); });
        assertSame(created, color.view(Object.class).getOrCreate(STAR, () -> {
            fail("existing entry must not run factory");
            return new Object();
        }));
        assertEquals(1, calls.get());
        assertThrows(NullPointerException.class, () -> view.register(Identifier.parse("test:null"), null));
        assertThrows(NullPointerException.class, () -> view.getOrCreate(Identifier.parse("test:null"), () -> null));
        assertNull(view.get(Identifier.parse("test:null")));
    }

    @Test
    void vanillaDyeColorsResolveToRegisteredHolderIdentities() {
        for (var dyeColor : DyeColor.values()) {
            var color = ItemColor.fromDyeColor(dyeColor);
            assertEquals(Identifier.withDefaultNamespace(dyeColor.getName() + "_dye"),
                    color.dyeItem().unwrapKey().orElseThrow().identifier());
            assertSame(color, BuiltInBiRegistryProviders.ITEM_COLOR.get(color.dyeItem()));
        }
        assertSame(ItemColor.RED, ItemColor.fromDyeColor(DyeColor.RED));
        assertThrows(NullPointerException.class, () -> ItemColor.fromDyeColor(null));
    }

    @Test
    void viewMutationPreservesColorIdentityAndRegistryReverseLookup() {
        BuiltInBiRegistryProviders.bootstrap();
        var color = ItemColor.RED;
        int hash = color.hashCode();
        var map = new HashMap<ItemColor, String>();
        var set = new HashSet<ItemColor>();
        map.put(color, "found");
        set.add(color);
        color.view(String.class).register(Identifier.parse("test:identity"), "metadata");
        var equivalent = new ItemColor(color.dyeItem(), color.color());
        assertEquals(hash, color.hashCode());
        assertEquals(equivalent, color);
        assertEquals(equivalent.hashCode(), color.hashCode());
        assertEquals("found", map.get(equivalent));
        assertTrue(set.contains(equivalent));
        assertEquals(color.dyeItem(), BuiltInBiRegistryProviders.ITEM_COLOR.getKey(color));
    }
}
