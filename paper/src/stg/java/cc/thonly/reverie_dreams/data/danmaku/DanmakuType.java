package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.craftbukkit.inventory.CraftItemStack;

/** An STG type has a CE display item even when the ordinary ammunition list excludes it. */
public record DanmakuType(Identifier id, DanmakuRules.Type type, boolean unlisted) {
    public DanmakuType(DanmakuRules.Type type, boolean unlisted) {
        this(Identifier.parse(type.id()), type, unlisted);
    }

    public Identifier getId() { return id; }

    public ItemStack display(int rgb) {
        var key = id.getNamespace() + ":danmaku/" + id.getPath();
        var item = CraftEngineItems.byId(key);
        if (item == null) throw new IllegalStateException("Missing STG display " + key);
        var stack = CraftItemStack.asNMSCopy(item.buildBukkitItem());
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb >= 0 ? rgb : 14606046));
        return stack;
    }

    public DanmakuRules.Properties properties(float speed, float scale, float damage) {
        float size = scale > 0 ? scale : 1;
        float box = type.hitboxScale() > 0 ? type.hitboxScale() : type.scale();
        return new DanmakuRules.Properties("reverie_dreams:single", 1, damage > 0 ? damage : type.damage(),
                type.damageType(), type.scale() * size, speed, 0, type.tile(), type.infinite(), 1, box * size);
    }

    public float actualSpeed() {
        return type.speedVersion() >= 1 ? type.speed() : type.speed() * .5f;
    }
}
