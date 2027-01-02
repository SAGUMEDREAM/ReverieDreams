package cc.thonly.reverie_dreams.paper.food;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.JsonObject;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** One registered Mod potion carried by a normal drinkable potion on vanilla clients. */
public final class KanjuPotion {
    static final int DURATION = 3600;
    private static final int COLOR = 16262179;
    private static final String NAME = "kanju_kusuri";
    private static final String ID = Ids.MOD_ID + ":" + NAME;
    private static final NamespacedKey POTION = Ids.namespacedKey("potion");

    public static boolean matchesOutput(JsonObject output) {
        if (!output.keySet().equals(Set.of("id", "count", "components"))
                || !output.get("id").isJsonPrimitive() || !"minecraft:potion".equals(output.get("id").getAsString())
                || !output.get("count").isJsonPrimitive() || !output.getAsJsonPrimitive("count").isNumber()
                || output.get("count").getAsBigDecimal().compareTo(BigDecimal.ONE) != 0
                || !output.get("components").isJsonObject()) return false;
        var components = output.getAsJsonObject("components");
        if (!components.keySet().equals(Set.of("minecraft:potion_contents"))
                || !components.get("minecraft:potion_contents").isJsonObject()) return false;
        var contents = components.getAsJsonObject("minecraft:potion_contents");
        return contents.keySet().equals(Set.of("potion")) && contents.get("potion").isJsonPrimitive()
                && ID.equals(contents.get("potion").getAsString());
    }

    public static ItemStack create() {
        var potion = new ItemStack(Material.POTION);
        potion.editMeta(meta -> {
            meta.itemName(Component.translatable("item.minecraft.potion.effect.kanju_kusuri").fallback("绀珠药"));
            var effect = Component.translatable("effect.reverie_dreams.kanju_kansuri").fallback("绀珠");
            meta.lore(List.of(effect.append(Component.text(" (3:00)"))
                    .color(NamedTextColor.BLUE).decoration(TextDecoration.ITALIC, false)));
            meta.getPersistentDataContainer().set(POTION, PersistentDataType.STRING, ID);
        });
        potion.setData(DataComponentTypes.POTION_CONTENTS,
                PotionContents.potionContents().customName(NAME).customColor(Color.fromRGB(COLOR)));
        potion.setData(DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay().addHiddenComponents(DataComponentTypes.POTION_CONTENTS));
        return potion;
    }

    public static boolean isKanju(ItemStack item) {
        if (item == null || item.getType() != Material.POTION
                || !ID.equals(item.getPersistentDataContainer().get(POTION, PersistentDataType.STRING))) return false;
        var contents = item.getData(DataComponentTypes.POTION_CONTENTS);
        return contents != null && NAME.equals(contents.customName()) && contents.potion() == null
                && contents.customEffects().isEmpty() && Color.fromRGB(COLOR).equals(contents.customColor());
    }

    private KanjuPotion() {}
}
