package cc.thonly.reverie_dreams.mixin.block;

import cc.thonly.reverie_dreams.data.accessory.AccessoryEffects;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.util.OreDetector;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(Block.class)
public abstract class FoxOreMixin {
    // Use the actual drop, never reroll Fortune or copy the ore block itself.
    @ModifyExpressionValue(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;"))
    private static List<ItemStack> reverieDreams$foxLuck(List<ItemStack> drops, BlockState state, Level level, BlockPos pos,
                                                        BlockEntity entity, Entity breaker, ItemStack tool) {
        if (!(breaker instanceof ServerPlayer player) || drops.isEmpty() || player.isCreative() || !OreDetector.isOre(state)
                || !AccessoryEffects.wearing(player, Adornment.FOX) || player.getRandom().nextFloat() >= .05F) return drops;
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) return drops;
        for (var stack : drops) {
            if (stack.isEmpty() || stack.is(state.getBlock().asItem())) continue;
            var result = new ArrayList<>(drops);
            result.add(stack.copyWithCount(1));
            return result;
        }
        return drops;
    }
}
