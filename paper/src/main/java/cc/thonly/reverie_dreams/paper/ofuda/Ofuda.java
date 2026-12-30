package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.inventory.ItemStack;

enum Ofuda {
    WARD("ward_ofuda", 0),
    ALARM("alarm_ofuda", 0),
    GUIDANCE("guidance_ofuda", 20),
    SEALING("sealing_ofuda", 40),
    PURIFYING("purifying_ofuda", 40),
    REVEALING("revealing_ofuda", 100),
    EXORCISM("exorcism_paper", 30),
    BOUNDARY("boundary_ofuda", 0);

    final String path;
    final int cooldown;

    Ofuda(String path, int cooldown) {
        this.path = path;
        this.cooldown = cooldown;
    }

    boolean placed() { return this == WARD || this == ALARM || this == GUIDANCE; }
    long lifetime() { return this == GUIDANCE ? 48000L : 24000L; }

    boolean matches(ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        Key key = CraftEngineItems.getCustomItemId(item);
        return key != null && key.equals(Ids.key(path));
    }

    static Ofuda of(Key id) {
        for (var paper : values()) if (id.equals(Ids.key(paper.path))) return paper;
        throw new IllegalArgumentException("Unknown ofuda " + id.asString());
    }
}
