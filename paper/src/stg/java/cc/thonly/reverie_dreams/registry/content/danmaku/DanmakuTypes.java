package cc.thonly.reverie_dreams.registry.content.danmaku;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Extra source types marked unlist() stay out of crafting, dyeing and ordinary use. */
public final class DanmakuTypes {
    public static final DanmakuType LASER = extra("laser", 4, 1.5f, 1.2f, false, 120, 10, 1.5f);
    public static final DanmakuType BIG_LASER = extra("big_laser", 4, 1.5f, 1.2f, false, 120, 10, 1.5f);
    public static final DanmakuType SHORT_LASER = extra("short_laser", 1.75f, 1, 1, false, 120, 10, 1);
    public static final DanmakuType LUNATIC_MOON = extra("lunatic_moon", 2, 2, 1, true, 80, 14, 1.35f);
    public static final DanmakuType FAMILIAR = extra("familiar", 0, .8f, 0, true, 100, 20, .8f);

    private DanmakuTypes() {}

    private static DanmakuType extra(String path, float damage, float size, float speed, boolean tile,
                                     int durability, int cooldown, float hitbox) {
        return new DanmakuType(new DanmakuRules.Type(ReverieDreams.id(path).toString(),
                "reverie_dreams:danmaku_generic", damage, size, speed, tile, false, 1, durability, cooldown, hitbox), true);
    }

    public static Map<Identifier, DanmakuType> index(DanmakuRules rules) {
        var types = new LinkedHashMap<Identifier, DanmakuType>();
        for (var source : rules.types()) types.put(Identifier.parse(source.id()), new DanmakuType(source, false));
        for (var extra : List.of(LASER, BIG_LASER, SHORT_LASER, LUNATIC_MOON, FAMILIAR)) {
            if (types.putIfAbsent(extra.id(), extra) != null) throw new IllegalStateException("Listed " + extra.id());
        }
        return Map.copyOf(types);
    }

    public static @Nullable DanmakuType fromItem(ItemStack stack) {
        var key = CraftEngineItems.getCustomItemId(CraftItemStack.asCraftMirror(stack));
        if (key == null || !key.value().startsWith("danmaku/")) return null;
        return DanmakuModule.service().spellType(Identifier.fromNamespaceAndPath(key.namespace(),
                key.value().substring("danmaku/".length())));
    }
}
