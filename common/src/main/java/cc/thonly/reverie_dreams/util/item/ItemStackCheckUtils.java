package cc.thonly.reverie_dreams.util.item;

import cc.thonly.reverie_dreams.util.PlatformContext;
import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

@Slf4j
public class ItemStackCheckUtils {

    /** Explicit diagnostic for a fully initialized registry. */
    public static void test() {
        if (!PlatformContext.isFabric()) {
            return;
        }
        BuiltInRegistries.ITEM
                .stream()
                .filter(item -> item != Items.AIR)
                .forEach(item -> {
                    try {
                        ItemStackTemplate template = new ItemStackTemplate(item);
                        DataResult<JsonElement> result = ItemStackTemplate.CODEC.encodeStart(JsonOps.INSTANCE, template);
                        result.getOrThrow();
                    } catch (Exception e) {
                        log.error("Failed to encode item {}", BuiltInRegistries.ITEM.getKey(item), e);
                    }
                });
    }
}
