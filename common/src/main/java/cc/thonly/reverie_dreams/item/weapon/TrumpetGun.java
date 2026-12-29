package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuAim;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuTrajectory;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.item.base.IDanmakuItem;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.world.gensokyo.npc.DuelSound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.BooleanSupplier;

public class TrumpetGun extends Item implements IDanmakuItem {

    public TrumpetGun(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            Item ammunition = RDItems.POWER.asItem();
            if (!player.hasInfiniteMaterials() && findAmmunition(player.getInventory(), ammunition).isEmpty()) {
                return InteractionResult.FAIL;
            }
            ServerLevel serverWorld = (ServerLevel) world;
            boolean[] fired = {false};
            DelayedTask.repeat(world.getServer(), 3, 2, () -> {
                if (!player.isAlive() || player.isRemoved() || player.level() != serverWorld || player.getItemInHand(hand) != stack) {
                    return;
                }
                boolean shot = tryFireShot(player.getInventory(), ammunition, player.hasInfiniteMaterials(), () -> {
                    ItemStack projectile = DanmakuTypes.random(DanmakuTypes.BULLET).create();
                    var component = RDDataComponentTypes.DANMAKU_PROPERTIES.value();
                    var properties = projectile.getOrDefault(component, DanmakuProperties.ofDefault());
                    float speed = properties.actualSpeed() * 1.15F;
                    projectile.set(component, properties.withSpeed(speed));
                    var aim = DanmakuAim.projectile(user, user.getEyePosition(), speed);
                    return DanmakuTrajectory.spawnByItemStack(serverWorld, user, user.getX(), user.getEyeY(),
                            user.getZ(), projectile, aim.pitch(), aim.yaw(), 0.0f, 1.5f) != null;
                });
                if (!shot) {
                    return;
                }
                if (!fired[0]) {
                    fired[0] = true;
                    if (!player.hasInfiniteMaterials()) {
                        stack.hurtAndBreak(1, player, hand);
                    }
                }
                if (!DuelSound.playPlayerShot(player, SoundSource.HOSTILE)) {
                    world.playSound(null, user.getOnPos(), RDSoundEvents.FIRE.value(), SoundSource.HOSTILE, 1.0f, 1.0f);
                }
            });
            player.getCooldowns().addCooldown(stack, 10);
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.use(world, user, hand);
    }

    private static ItemStack findAmmunition(Container inventory, Item ammunition) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ammunition) && !stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    // Each delayed shot checks current stock, so a partial burst needs no upfront reload.
    static boolean tryFireShot(Container inventory, Item ammunition, boolean infinite, BooleanSupplier spawnShot) {
        ItemStack ammo = infinite ? ItemStack.EMPTY : findAmmunition(inventory, ammunition);
        if ((!infinite && ammo.isEmpty()) || !spawnShot.getAsBoolean()) {
            return false;
        }
        if (!infinite) {
            ammo.shrink(1);
            inventory.setChanged();
        }
        return true;
    }

}
