package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.data.skin.SkinType;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceholderSkinPacketTest {
    @Test void fallbackProfileSurvivesTheVanillaWireCodecWithValueAndSignatureIntact() throws Exception {
        var field = SkinType.class.getDeclaredField("PLACEHOLDER");
        field.setAccessible(true);
        var skin = (Property) field.get(null);
        assertEquals("textures", skin.name());
        assertTrue(skin.value().length() > 64);
        assertNotNull(skin.signature());
        var profile = new GameProfile(UUID.randomUUID(), "", new PropertyMap(ImmutableMultimap.of("textures", skin)));
        var buffer = Unpooled.buffer();
        try {
            assertDoesNotThrow(() -> ByteBufCodecs.GAME_PROFILE.encode(buffer, profile));
            var decoded = ByteBufCodecs.GAME_PROFILE.decode(buffer);
            assertEquals(profile, decoded);
        } finally {
            buffer.release();
        }
    }
}
