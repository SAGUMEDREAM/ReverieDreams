package cc.thonly.reverie_dreams.util.skin;

import com.mojang.authlib.properties.Property;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkinFetcherTest {
    @Test
    void readsSignedTexturesRegardlessOfJsonSpacingAndFieldOrder() {
        var data = SkinFetcher.getSkinFromReply("""
                {"texture":{"data":{"signature":"signed", "value":"texture data"}}}
                """).orElseThrow();
        assertEquals("texture data", data.value());
        assertEquals("signed", data.signature());
        var mojang = SkinFetcher.getSkinFromReply("""
                {"properties":[{"name":"textures","value":"texture data","signature":"signed"}]}
                """).orElseThrow();
        assertEquals(data, mojang);
    }

    @Test
    void cacheHitAndInvalidImageBothClearTheInputWithoutNetworkAccess() {
        byte[] bytes = {1, 2, 3};
        String key = SkinFetcherCaches.getMD5FromInputStream(new ByteArrayInputStream(bytes));
        var entry = new SkinFetcherCaches.Entry(new Property("textures", "texture", "signature"));
        var previous = SkinFetcherCaches.MD5_CACHED.put(key, entry);
        try {
            assertEquals(entry.property(), SkinFetcher.uploadSkin(bytes, false).orElseThrow());
            assertArrayEquals(new byte[3], bytes);
            SkinFetcherCaches.MD5_CACHED.remove(key);
            byte[] invalid = {1, 2, 3};
            assertTrue(SkinFetcher.uploadSkin(invalid, false).isEmpty());
            assertArrayEquals(new byte[3], invalid);
        } finally {
            if (previous != null) {
                SkinFetcherCaches.MD5_CACHED.put(key, previous);
            } else {
                SkinFetcherCaches.MD5_CACHED.remove(key);
            }
        }
    }

    @Test
    void unsignedLegacyCacheEntryDoesNotCountAsSuccess() {
        byte[] invalidImage = {4, 5, 6};
        String key = SkinFetcherCaches.getMD5FromInputStream(new ByteArrayInputStream(invalidImage));
        var unsigned = new SkinFetcherCaches.Entry(new Property("textures", "old texture", ""));
        var previous = SkinFetcherCaches.MD5_CACHED.put(key, unsigned);
        try {
            assertTrue(SkinFetcher.uploadSkin(invalidImage, false).isEmpty());
            assertArrayEquals(new byte[3], invalidImage);
        } finally {
            if (previous == null) {
                SkinFetcherCaches.MD5_CACHED.remove(key);
            } else {
                SkinFetcherCaches.MD5_CACHED.put(key, previous);
            }
        }
    }

    @Test
    void rejectsMissingAndUnsignedResponses() {
        assertTrue(SkinFetcher.getSkinFromReply(null).isEmpty());
        assertTrue(SkinFetcher.getSkinFromReply("{}").isEmpty());
        assertTrue(SkinFetcher.getSkinFromReply("""
                {"value":"texture","signature":false}
                """).isEmpty());
        assertTrue(SkinFetcher.getSkinFromReply("{\"value\":\"unsigned\"}").isEmpty());
        assertTrue(SkinFetcher.getSkinFromReply("{\"error\":\"busy\"}").isEmpty());
    }
}
