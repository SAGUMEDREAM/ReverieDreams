package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.landmark.MuenzukaFindFeature;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableSubProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/** One item per brushable block, resolved when the player starts brushing. */
public final class ArchaeologyLootTableProvider extends SimpleFabricLootTableSubProvider {
    public ArchaeologyLootTableProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, LootContextParamSets.ARCHAEOLOGY);
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        var source = new CompoundTag();
        source.putBoolean(MuenzukaFindFeature.OUTSIDE_FIND, true);
        var hint = new ItemLore(List.of(Component.translatable("muenzuka.reverie_dreams.find")));
        output.accept(MuenzukaFindFeature.LOOT, LootTable.lootTable()
                .apply(SetComponentsFunction.setComponent(DataComponents.CUSTOM_DATA, CustomData.of(source)))
                .apply(SetComponentsFunction.setComponent(DataComponents.LORE, hint))
                .withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(RDItems.EMPTY_PHOTO.asItem()).setWeight(7))
                .add(LootItem.lootTableItem(RDItems.COPPER_COIN.asItem()).setWeight(5))
                .add(LootItem.lootTableItem(Items.COMPASS).setWeight(4))
                .add(LootItem.lootTableItem(Items.CLOCK).setWeight(3))
                .add(LootItem.lootTableItem(Items.SPYGLASS))));
    }
}
