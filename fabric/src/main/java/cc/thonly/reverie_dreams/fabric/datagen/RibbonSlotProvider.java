package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.datagen.TrinketsDataProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

public final class RibbonSlotProvider extends TrinketsDataProvider {
    public RibbonSlotProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void generate(TrinketsOutput output) {
        output.slotType(WingAccessory.SLOT).amount(1).maxStackSize(1).isVanityOnly(false).cosmeticSlots(false)
                .icon(ReverieDreams.id("container/slots/rd_wings"));
        var player = output.entitySlots("reverie_dreams").addPlayer().addSlot(DefaultTrinketSlots.CHEST_CAPE)
                .addSlot(DefaultTrinketSlots.CHEST_BACK).addSlot(WingAccessory.SLOT);
        for (var slot : Keepsake.NEW_SLOTS) {
            output.slotType(slot.path).amount(1).maxStackSize(1).isVanityOnly(false).cosmeticSlots(false)
                    .icon(ReverieDreams.id("container/slots/" + slot.path.split("/")[1]));
            player.addSlot(slot.path);
        }
        for (var slot : Adornment.Slot.values()) {
            output.slotType(slot.path).amount(1).maxStackSize(1).isVanityOnly(false).cosmeticSlots(false)
                    .icon(ReverieDreams.id("container/slots/" + slot.icon));
            player.addSlot(slot.path);
        }
    }

    @Override
    public String getName() {
        return "Reverie Dreams player trinket slots";
    }
}
