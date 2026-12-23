package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.base.BaseFumoBlock;
import cc.thonly.reverie_dreams.block.entity.FumoBlockEntity;
import cc.thonly.reverie_dreams.data.FumoType;
import cc.thonly.reverie_dreams.registry.content.FumoTypes;
import cc.thonly.reverie_dreams.state.SixteenDirection;
import cc.thonly.reverie_dreams.util.FumoGrowth;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Real loader registries must migrate saved IDs without registering duplicate plushes. */
public final class FumoAliasGameTest {
    @GameTest
    public void retiredIdsKeepItemsAndPlacedBlockState(GameTestHelper helper) {
        check(helper, "new_reimu", FumoTypes.REIMU, new BlockPos(1, 1, 1));
        check(helper, "mcky", FumoTypes.CHIMATA, new BlockPos(3, 1, 1));
        helper.succeed();
    }

    private static void check(GameTestHelper helper, String oldPath, FumoType target, BlockPos pos) {
        var oldTypeId = ReverieDreams.id(oldPath);
        var oldId = ReverieDreams.id("fumo/" + oldPath);
        var canonical = target.getRegistryKey();
        helper.assertTrue(FumoTypes.REGISTRY_KEY.get(oldTypeId).orElseThrow().value() == target,
                "custom FUMO registry resolves " + oldTypeId);
        helper.assertFalse(FumoTypes.REGISTRY_KEY.keys().contains(oldTypeId), "retired type is not a second entry");
        helper.assertFalse(BuiltInRegistries.ITEM.keySet().contains(oldId), "retired item is not independently registered");
        helper.assertFalse(BuiltInRegistries.BLOCK.keySet().contains(oldId), "retired block is not independently registered");
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var stack = new ItemStack(target.item(), 3);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Saved plush"));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("other", "keep"));
        FumoGrowth.writeItem(stack, 7);
        var savedItem = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
        savedItem.putString("id", oldId.toString());
        var restored = ItemStack.CODEC.parse(ops, savedItem).getOrThrow();
        helper.assertTrue(restored.is(target.item()) && restored.getCount() == 3, "old item ID keeps item and count");
        helper.assertTrue(FumoGrowth.fromItem(restored) == 7, "item growth survives migration");
        helper.assertTrue(restored.getHoverName().getString().equals("Saved plush"), "custom name survives migration");
        helper.assertTrue(restored.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr("other", "").equals("keep"),
                "unrelated custom data survives migration");
        var rewritten = (CompoundTag) ItemStack.CODEC.encodeStart(ops, restored).getOrThrow();
        helper.assertTrue(rewritten.getStringOr("id", "").equals(canonical.toString()), "next save uses canonical item ID");
        var state = target.block().defaultBlockState().setValue(BaseFumoBlock.FACING_16, SixteenDirection.EAST_NORTHEAST);
        var savedState = (CompoundTag) BlockState.CODEC.encodeStart(ops, state).getOrThrow();
        savedState.putString("Name", oldId.toString());
        var loadedState = BlockState.CODEC.parse(ops, savedState).getOrThrow();
        helper.assertTrue(loadedState.equals(state), "old chunk palette ID keeps all orientation properties");
        var rewrittenState = (CompoundTag) BlockState.CODEC.encodeStart(ops, loadedState).getOrThrow();
        helper.assertTrue(rewrittenState.getStringOr("Name", "").equals(canonical.toString()), "next save uses canonical block ID");
        helper.setBlock(pos, loadedState);
        var entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(entity instanceof FumoBlockEntity, "migrated block remains a supported Fumo block entity");
        target.block().setPlacedBy(helper.getLevel(), helper.absolutePos(pos), loadedState, null, restored);
        helper.assertTrue(((FumoBlockEntity) entity).getCakesFed() == 7, "migrated item places with preserved growth");
        var savedEntity = entity.saveWithFullMetadata(helper.getLevel().registryAccess());
        var reloadedEntity = BlockEntity.loadStatic(helper.absolutePos(pos), loadedState, savedEntity, helper.getLevel().registryAccess());
        helper.assertTrue(reloadedEntity instanceof FumoBlockEntity fumo && fumo.getCakesFed() == 7,
                "placed plush growth survives block entity reload with the migrated state");
    }
}
