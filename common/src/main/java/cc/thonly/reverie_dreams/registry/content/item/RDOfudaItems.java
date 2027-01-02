package cc.thonly.reverie_dreams.registry.content.item;

import cc.thonly.reverie_dreams.block.props.PlacedOfudaBlock;
import cc.thonly.reverie_dreams.item.prop.GuidanceOfudaItem;
import cc.thonly.reverie_dreams.item.prop.UtilityOfudaItem;
import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.List;

/** The six consumable papers share their inventory silhouette and paper material. */
public final class RDOfudaItems {
    public static final BlockDelegate WARD_OFUDA = placed("ward_ofuda", PlacedOfudaBlock.Kind.WARD);
    public static final ItemDelegate SEALING_OFUDA = utility("sealing_ofuda", UtilityOfudaItem.Kind.SEALING);
    public static final BlockDelegate ALARM_OFUDA = placed("alarm_ofuda", PlacedOfudaBlock.Kind.ALARM);
    public static final ItemDelegate PURIFYING_OFUDA = utility("purifying_ofuda", UtilityOfudaItem.Kind.PURIFYING);
    public static final BlockDelegate GUIDANCE_OFUDA = placed("guidance_ofuda", PlacedOfudaBlock.Kind.GUIDANCE);
    public static final ItemDelegate REVEALING_OFUDA = utility("revealing_ofuda", UtilityOfudaItem.Kind.REVEALING);
    public static final List<BlockDelegate> PLACED = List.of(WARD_OFUDA, ALARM_OFUDA, GUIDANCE_OFUDA);
    public static final List<ItemLike> ALL = List.of(WARD_OFUDA, SEALING_OFUDA, ALARM_OFUDA,
            PURIFYING_OFUDA, GUIDANCE_OFUDA, REVEALING_OFUDA);

    private static Item.Properties properties() {
        return new Item.Properties().stacksTo(16);
    }

    private static BlockDelegate placed(String id, PlacedOfudaBlock.Kind kind) {
        RegistrySupplier<Block> supplier = MCBuiltInRegistries.BLOCK.register(id, () -> new PlacedOfudaBlock(kind,
                BlockBehaviour.Properties.of().setId(RDBlocks.keyOf(id)).noCollision().noOcclusion()
                        .instabreak().sound(SoundType.GRASS)));
        var block = BlockDelegate.of(supplier);
        var item = RDItems.registerItem(id, p -> kind == PlacedOfudaBlock.Kind.GUIDANCE
                ? new GuidanceOfudaItem(supplier.get(), p) : new BlockItem(supplier.get(), p), properties());
        block.bindBlockItem(item);
        RDBlocks.registerSimpleBlock(block);
        RDBlocks.BLOCKS.add(block);
        return block;
    }

    private static ItemDelegate utility(String id, UtilityOfudaItem.Kind kind) {
        return RDItems.registerItem(id, p -> new UtilityOfudaItem(p, kind), properties());
    }

    public static void initialize() {}
    private RDOfudaItems() {}
}
