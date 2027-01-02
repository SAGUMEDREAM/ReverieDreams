package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

public enum Keepsake {
    REIMU("prayer_ward", Slot.NECK),
    MARISA("stardust_bookmark", Slot.CAPE),
    CIRNO("ninth_crystal", Slot.HAIR),
    SAKUYA("silver_pocket_watch", Slot.NECK),
    YOUMU("half_phantom", Slot.ORBIT),
    ALICE("doll_spindle", Slot.ORBIT),
    SANAE("frog_pin", Slot.HAIR),
    YUKARI("gap_brooch", Slot.CAPE),
    IKU("scarlet_shawl", Slot.BACK),
    TENSHI("bound_keystone", Slot.BACK),
    YUYUKO("spectral_shawl", Slot.BACK),
    KAPPA("kappa_rig", Slot.BACK),
    RAN("shikigami_scroll", Slot.BACK),
    OKINA("rear_portal", Slot.BACK),
    SHOU("golden_halo", Slot.BACK),
    DOREMY("dream_cushion", Slot.BACK),
    MYSTIA("serving_apron", Slot.CAPE),
    AKYUU("field_notes", Slot.NECK),
    NAZRIN("dowsing_pendant", Slot.NECK),
    MINORIKO("harvest_sprig", Slot.HAIR),
    REISEN("medic_pouch", Slot.NECK),
    KOMACHI("ferry_coins", Slot.NECK),
    MOKOU("immortal_plume", Slot.HAIR),
    WRIGGLE("firefly_locket", Slot.NECK);

    public enum Slot {
        HAIR("head/rd_hair"),
        NECK("chest/rd_neck"),
        ORBIT("chest/rd_orbit"),
        CAPE(DefaultTrinketSlots.CHEST_CAPE),
        BACK(DefaultTrinketSlots.CHEST_BACK);

        public final String path;
        public final TagKey<Item> allowed;

        Slot(String path) {
            this.path = path;
            this.allowed = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("trinkets", path));
        }

        public String nameKey() {
            return "trinkets.slot." + path.replace('/', '.');
        }

        public ItemStack equipped(Player player) {
            var access = TrinketsApi.getAttachment(player).getSlotAccess(path, 0);
            return access != null && access.canApplyEffects() ? access.get() : ItemStack.EMPTY;
        }
    }

    public static final List<Slot> NEW_SLOTS = List.of(Slot.HAIR, Slot.NECK, Slot.ORBIT);
    public static final List<Keepsake> ALL = List.of(values());
    public final Slot slot;
    public final ItemDelegate item;

    Keepsake(String id, Slot slot) {
        this.slot = slot;
        this.item = RDItems.registerItem(id, Item::new, new Item.Properties().stacksTo(1));
    }

    public boolean wornBy(Player player) {
        return slot.equipped(player).is(item.asItem());
    }

    public String key(String suffix) {
        return "item.reverie_dreams." + item.getId().getPath() + "." + suffix;
    }

    private static final String DOLLS = "reverie_dreams:dolls";

    public static int dolls(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getIntOr(DOLLS, 0), 0, 3);
    }

    public static void showDolls(ItemStack stack, int count) {
        if (count != dolls(stack)) CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(DOLLS, count));
    }

    public static void initialize() {}
}
