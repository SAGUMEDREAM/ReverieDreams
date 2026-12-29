package cc.thonly.reverie_dreams.item.danmaku;

import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ProjectileWeaponItem;

public final class BoundDanmaku {
    private BoundDanmaku() {}

    public static boolean canBind(ItemStack host, ItemStack ammo) {
        var binding = RDDataComponentTypes.BOUND_DANMAKU.value();
        return host.getCount() == 1 && host.getMaxStackSize() == 1
                && !(host.getItem() instanceof AbstractDanmakuItem)
                && !host.has(binding) && !ammo.has(binding)
                && ammo.getCount() == 1 && ammo.getItem() instanceof DanmakuItem
                && ammo.has(RDDataComponentTypes.DANMAKU_PROPERTIES.value())
                && isWeaponOrTool(host);
    }

    static void store(ItemStack host, DataComponentType<ItemStackTemplate> binding, ItemStack ammo) {
        if (ammo.isEmpty()) {
            host.remove(binding);
        } else {
            host.set(binding, ItemStackTemplate.fromNonEmptyStack(ammo));
        }
    }

    public static boolean isWeaponOrTool(ItemStack stack) {
        return stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON)
                || stack.has(DataComponents.PIERCING_WEAPON) || stack.has(DataComponents.KINETIC_WEAPON)
                || stack.getItem() instanceof ProjectileWeaponItem
                || stack.is(ItemTags.WEAPON_ENCHANTABLE) || stack.is(ItemTags.MINING_ENCHANTABLE)
                || stack.is(ItemTags.TRIDENT_ENCHANTABLE) || stack.is(ItemTags.FISHING_ENCHANTABLE);
    }

    static boolean shouldFire(boolean sneaking, boolean otherHandBusy, InteractionResult original) {
        return sneaking || (!otherHandBusy && original == InteractionResult.PASS);
    }

    public static InteractionResult fire(ItemStack host, Player player, InteractionHand hand, InteractionResult original) {
        if (host.isEmpty() || player.isSpectator() || player.getItemInHand(hand) != host
                || !shouldFire(player.isShiftKeyDown(), hand == InteractionHand.MAIN_HAND
                        && !player.getOffhandItem().isEmpty(), original)) {
            return original;
        }
        var binding = RDDataComponentTypes.BOUND_DANMAKU.value();
        ItemStackTemplate template = host.get(binding);
        if (template == null || !(template.item().value() instanceof DanmakuItem item)) {
            return original;
        }
        ItemStack ammo = template.create();
        if (!ammo.has(RDDataComponentTypes.DANMAKU_PROPERTIES.value()) || player.getCooldowns().isOnCooldown(ammo)) {
            return InteractionResult.FAIL;
        }
        InteractionResult result = item.useDanmaku(player.level(), player, hand, ammo);
        if (!player.level().isClientSide() && result.consumesAction()) {
            store(host, binding, ammo);
        }
        return result;
    }
}
