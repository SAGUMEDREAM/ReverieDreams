package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.block.BlockTypeGroup;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.List;

record BlockFamilyTags(BlockTypeGroup group, TagKey<Block> blockTag, TagKey<Item> itemTag) {
    static final List<BlockFamilyTags> FAMILIES = List.of(
            new BlockFamilyTags(BlockTypeGroup.FENCE, BlockTags.FENCES, ItemTags.FENCES),
            new BlockFamilyTags(BlockTypeGroup.FENCE_GATE, BlockTags.FENCE_GATES, ItemTags.FENCE_GATES),
            new BlockFamilyTags(BlockTypeGroup.WALL, BlockTags.WALLS, ItemTags.WALLS),
            new BlockFamilyTags(BlockTypeGroup.STAIR, BlockTags.STAIRS, ItemTags.STAIRS),
            new BlockFamilyTags(BlockTypeGroup.SLAB, BlockTags.SLABS, ItemTags.SLABS),
            new BlockFamilyTags(BlockTypeGroup.BUTTON, BlockTags.BUTTONS, ItemTags.BUTTONS),
            new BlockFamilyTags(BlockTypeGroup.PRESSURE_PLATE, BlockTags.WOODEN_PRESSURE_PLATES, ItemTags.WOODEN_PRESSURE_PLATES),
            new BlockFamilyTags(BlockTypeGroup.TRAPDOOR, BlockTags.TRAPDOORS, ItemTags.TRAPDOORS),
            new BlockFamilyTags(BlockTypeGroup.DOOR, BlockTags.DOORS, ItemTags.DOORS),
            new BlockFamilyTags(BlockTypeGroup.LEAVES, BlockTags.LEAVES, ItemTags.LEAVES)
    );
}
