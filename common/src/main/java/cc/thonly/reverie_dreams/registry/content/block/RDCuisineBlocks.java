package cc.thonly.reverie_dreams.registry.content.block;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.registry.block.CuisineBlockBindings;
import cc.thonly.reverie_dreams.block.kitchen.CuisineBlock;
import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class RDCuisineBlocks {
    private static boolean initialized;
    private RDCuisineBlocks() { }

    // Declare the block before its item on Fabric. NeoForge resolves it in the item event.
    public static BlockDelegate registerPlaceable(String path) {
        return register(path, true);
    }

    private static BlockDelegate register(String path, boolean placeable) {
        var key = ResourceKey.create(Registries.BLOCK, ReverieDreams.id(path));
        return BlockDelegate.of(MCBuiltInRegistries.BLOCK.register(path, () -> {
            var settings = BlockBehaviour.Properties.of().setId(key).strength(0.1f).noCollision().noOcclusion().sound(SoundType.WOOL);
            return new CuisineBlock(placeable ? settings : settings.noLootTable());
        }));
    }

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        for (var item : RDCuisineItems.CUISINE_ITEMS) {
            var paired = CuisineBlockBindings.find(item);
            if (paired.isPresent()) {
                RDBlocks.HOLDERS.add(paired.get());
                continue;
            }
            // Preserve display-only blocks for extensions supplying their own Item factory.
            String path = item.unwrapKey().orElseThrow().identifier().getPath();
            var block = register(path, false);
            RDBlocks.HOLDERS.add(block);
            CuisineBlockBindings.bind(item, block);
        }
    }
}
