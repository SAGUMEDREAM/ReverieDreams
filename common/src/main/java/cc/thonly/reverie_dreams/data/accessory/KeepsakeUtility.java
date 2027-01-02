package cc.thonly.reverie_dreams.data.accessory;

import cc.thonly.reverie_dreams.block.base.AbstractCropBlock;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.mixin.accessor.ItemEntityAccessor;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class KeepsakeUtility {
    private KeepsakeUtility() {}

    static void tick(ServerPlayer player) {
        int now = player.tickCount;
        if (now % 4 == 0 && Keepsake.KAPPA.wornBy(player)) attract(player);
        if (now % 10 == 0 && Keepsake.MYSTIA.wornBy(player)) serve(player);
        if (now % 40 == 0 && player.isOnFire() && Keepsake.MOKOU.wornBy(player)) player.heal(1);
        if (now % 5 != 0) return;
        var neck = Keepsake.Slot.NECK.equipped(player);
        if (neck.is(Keepsake.REISEN.item.asItem())) drink(player);
        if (now % 80 == 0 && neck.is(Keepsake.AKYUU.item.asItem())) ResidentPrototype.readNotes(player);
        if (now % 40 == 0 && neck.is(Keepsake.NAZRIN.item.asItem())) treasure(player);
        if (now % 20 == 0 && neck.is(Keepsake.KOMACHI.item.asItem())) guide(player);
        if (neck.is(Keepsake.WRIGGLE.item.asItem()) && player.level().isDarkOutside()) {
            double angle = now * .12;
            KeepsakeCombat.burst(player.level(), ParticleTypes.FIREFLY,
                    player.position().add(Math.cos(angle), 1 + .4 * Math.sin(angle * 2), Math.sin(angle)), 2);
        }
    }

    public static void replant(ServerPlayer player, BlockPos pos, BlockState before) {
        var level = player.level();
        if (!Keepsake.MINORIKO.wornBy(player) || player.hasInfiniteMaterials() || !player.mayBuild()
                || !player.mayInteract(level, pos) || !level.getBlockState(pos).isAir()) return;
        BlockState fresh;
        if (before.getBlock() instanceof CropBlock crop && crop.isMaxAge(before)) fresh = crop.getStateForAge(0);
        else if (before.getBlock() instanceof AbstractCropBlock crop && crop.isMature(before)) fresh = crop.withAge(0);
        else if (before.is(Blocks.NETHER_WART) && before.getValue(NetherWartBlock.AGE) == 3) fresh = Blocks.NETHER_WART.defaultBlockState();
        else return;
        if (!fresh.canSurvive(level, pos)) return;
        var seed = before.getCloneItemStack(level, pos, false);
        if (seed.isEmpty()) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!ItemStack.isSameItemSameComponents(stack, seed)) continue;
            if (level.setBlockAndUpdate(pos, fresh)) {
                stack.shrink(1);
                inventory.setChanged();
            }
            return;
        }
    }

    private static void serve(ServerPlayer player) {
        var dish = player.getMainHandItem();
        if (dish.isEmpty()) return;
        for (var guest : player.level().getEntitiesOfClass(NPCSimpleEntity.class, player.getBoundingBox().inflate(16),
                npc -> npc.getCustomerContainer().waitingFor(dish))) {
            player.level().sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false, false, guest.getX(),
                    guest.getEyeY() + .5, guest.getZ(), 3, .15, .06, .15, .01);
        }
    }

    private static void attract(ServerPlayer player) {
        var level = player.level();
        for (var drop : level.getEntities(player, player.getBoundingBox().inflate(6),
                e -> e instanceof ExperienceOrb || e instanceof ItemEntity)) {
            if (drop.distanceToSqr(player) > 36 || drop.distanceToSqr(player) < .25 || !player.hasLineOfSight(drop)) continue;
            if (drop instanceof ItemEntity item) {
                var owner = ((ItemEntityAccessor) item).reverieDreams$pickupTarget();
                if (item.hasPickUpDelay() || owner != null && !owner.equals(player.getUUID())) continue;
            }
            Vec3 pull = player.position().add(0, .4, 0).subtract(drop.position()).normalize();
            drop.setDeltaMovement(pull.scale(.4));
            drop.hurtMarked = true;
        }
    }

    private static void drink(ServerPlayer player) {
        if (player.isUsingItem() || player.hasInfiniteMaterials() || player.getHealth() >= player.getMaxHealth() * .3F) return;
        var stack = player.getOffhandItem();
        if (!stack.is(Items.POTION) || player.getCooldowns().isOnCooldown(stack)) return;
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion == null || !potion.customEffects().isEmpty() || potion.potion().isEmpty()) return;
        var kind = potion.potion().get();
        if (!kind.equals(Potions.HEALING) && !kind.equals(Potions.STRONG_HEALING)) return;
        var timers = KeepsakeTimers.of(player);
        if (player.level().getGameTime() < timers.medicineReady) return;
        timers.medicineReady = player.level().getGameTime() + 1200;
        var remainder = stack.finishUsingItem(player.level(), player);
        player.setItemInHand(InteractionHand.OFF_HAND, remainder);
    }

    private static void treasure(ServerPlayer player) {
        var chunks = player.level().getChunkSource();
        var at = player.chunkPosition();
        for (int x = at.x() - 1; x <= at.x() + 1; x++) {
            for (int z = at.z() - 1; z <= at.z() + 1; z++) {
                var chunk = chunks.getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof ChestBlockEntity chest && chest.getLootTable() != null
                            && player.distanceToSqr(chest.getBlockPos().getCenter()) <= 100) {
                        SoundEventPlayUtils.playUISound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, .5F, 1.6F);
                        return;
                    }
                }
            }
        }
    }

    private static void guide(ServerPlayer player) {
        var target = player.getLastDeathLocation().orElse(null);
        if (target == null || target.dimension() != player.level().dimension()) return;
        var offset = target.pos().getCenter().subtract(player.position());
        player.sendOverlayMessage(Component.translatable("keepsake.reverie_dreams.path", Math.round(offset.length())));
        for (int i = 1; i <= 6; i++) {
            var pos = player.position().add(0, .8, 0).add(offset.normalize().scale(i * .45));
            player.level().sendParticles(player, ParticleTypes.END_ROD, false, false,
                    pos.x, pos.y, pos.z, 1, .01, .01, .01, 0);
        }
    }
}
