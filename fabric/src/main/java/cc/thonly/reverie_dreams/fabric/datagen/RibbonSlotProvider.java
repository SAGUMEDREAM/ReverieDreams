package cc.thonly.reverie_dreams.fabric.datagen;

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
        output.entitySlots("reverie_dreams").addPlayer().addSlot(DefaultTrinketSlots.CHEST_CAPE);
    }

    @Override
    public String getName() {
        return "Reverie Dreams player trinket slots";
    }
}
