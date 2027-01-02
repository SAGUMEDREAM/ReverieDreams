package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The item and its wearable model share an ID. Only the client owns animation data. */
public enum WingAccessory {
    // Ritual block events use the original wire IDs, independent of declaration order.
    FLANDRE(0, "flandre_wings", Rarity.EPIC),
    REMILIA(1, "remilia_wings", Rarity.RARE),
    NUE(2, "nue_wings", Rarity.EPIC),
    CROW_TENGU(3, "crow_tengu_wings", Rarity.UNCOMMON),
    CIRNO(4, "cirno_wings", Rarity.RARE),
    DAIYOUSEI(5, "daiyousei_wings", Rarity.COMMON),
    LILY_WHITE(6, "lily_white_wings", Rarity.COMMON),
    MYSTIA(7, "mystia_wings", Rarity.UNCOMMON),
    UTSUHO(8, "utsuho_wings", Rarity.EPIC),
    CLOWNPIECE(9, "clownpiece_wings", Rarity.RARE),
    HATATE(10, "hatate_wings", Rarity.UNCOMMON),
    LARVA(11, "larva_wings", Rarity.UNCOMMON);

    public static final ItemDelegate BLANK = RDItems.registerItem("wing_blank", Item::new, new Item.Properties());
    public static final String SLOT = "chest/rd_wings";
    public static final TagKey<Item> ALLOWED = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("trinkets", SLOT));
    public static final String DESCRIPTION = "item.reverie_dreams.wings.description";
    public static final List<WingAccessory> ALL = List.of(values());
    private static final Map<Integer, WingAccessory> BY_RITUAL_ID = ALL.stream()
            .collect(Collectors.toUnmodifiableMap(WingAccessory::ritualId, Function.identity()));

    private final int ritualId;
    private final ItemDelegate item;

    WingAccessory(int ritualId, String path, Rarity rarity) {
        this.ritualId = ritualId;
        item = RDItems.registerItem(path, WingItem::new, new Item.Properties().stacksTo(1).rarity(rarity));
    }

    public int ritualId() {
        return ritualId;
    }

    public static @Nullable WingAccessory fromRitualId(int id) {
        return BY_RITUAL_ID.get(id);
    }

    private static final class WingItem extends Item {
        private WingItem(Properties properties) {
            super(properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            // The wing collection uses green and blue in place of vanilla yellow and aqua.
            return super.getName(stack).copy().withStyle(switch (stack.getRarity()) {
                case UNCOMMON -> ChatFormatting.GREEN;
                case RARE -> ChatFormatting.BLUE;
                default -> stack.getRarity().color();
            });
        }
    }

    public String descriptionKey() {
        return "item.reverie_dreams." + item.getId().getPath() + ".description";
    }

    public ItemDelegate item() {
        return item;
    }

    public static void initialize() {}
}
