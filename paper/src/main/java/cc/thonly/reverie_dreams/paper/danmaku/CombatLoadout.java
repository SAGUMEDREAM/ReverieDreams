package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import com.google.gson.JsonParser;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Read the actual nested tags. A CE tag on the projectile alone cannot grant lock-on to its host. */
final class CombatLoadout {
    private final Set<String> shooters = new LinkedHashSet<>();

    CombatLoadout() {
        load("danmaku_shooters");
    }

    private void load(String tag) {
        String path = "/migration/data/reverie_dreams/tags/item/" + tag + ".json";
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                CombatLoadout.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
            for (var value : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values")) {
                String key = value.getAsString();
                if (key.startsWith("#")) {
                    if (!key.equals("#reverie_dreams:danmaku_item") || !tag.equals("danmaku_shooters"))
                        throw new IllegalArgumentException("Unsupported shooter tag " + key);
                    load("danmaku_item");
                } else shooters.add(key);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    boolean supports(String id) {
        return shooters.contains(id) && !id.equals(PatternItems.CARD) && !id.equals(PatternItems.TECHNIQUE);
    }

    private boolean shooter(ItemStack item) {
        if (item.isEmpty()) return false;
        var id = CraftEngineItems.getCustomItemId(item);
        if (id == null || !shooters.contains(id.asString())) return false;
        return supports(id.asString()) || PatternItems.armed(item);
    }

    boolean armed(Player player) {
        if (!player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return false;
        var inventory = player.getInventory();
        return shooter(inventory.getItemInMainHand()) || shooter(inventory.getItemInOffHand());
    }
}
