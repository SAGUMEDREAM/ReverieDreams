package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.google.common.hash.Hashing;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataProviderHelperTest {
    private byte[] encode(String json) {
        AtomicReference<byte[]> output = new AtomicReference<>();
        DataProviderHelper.write((path, bytes, hash) -> {
            assertEquals(Hashing.sha1().hashBytes(bytes), hash);
            output.set(bytes);
        }, Path.of("fixture.json"), JsonParser.parseString(json));
        return output.get();
    }

    @Test void stableObjectOrderingKeepsMeaningfulArrayOrderAndHashesFinalBytes() {
        byte[] first = encode("{\"z\":1,\"values\":[\"b\",\"a\"],\"a\":{\"y\":2,\"x\":1}}");
        byte[] second = encode("{\"a\":{\"x\":1,\"y\":2},\"values\":[\"b\",\"a\"],\"z\":1}");
        assertArrayEquals(first, second);
        assertEquals(JsonParser.parseString("[\"b\",\"a\"]"), JsonParser.parseString(new String(first, StandardCharsets.UTF_8)).getAsJsonObject().get("values"));
    }

    @Test void diskErrorsPropagateWithTheTargetPath() {
        var error = assertThrows(IllegalStateException.class, () -> DataProviderHelper.write((path, bytes, hash) -> {
            throw new IOException("fixture full disk");
        }, Path.of("fixture.json"), new byte[]{1}));
        assertTrue(error.getMessage().contains("fixture.json"));
    }
}
