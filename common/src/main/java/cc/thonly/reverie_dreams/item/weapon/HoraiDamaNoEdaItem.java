package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuAim;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuTrajectory;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;

public class HoraiDamaNoEdaItem extends SwordItem {
    public static final ToolMaterial HORAI_DAMA_NO_EDA = new ToolMaterial(RDBlockTags.EMPTY, 300, 4.5f, 3.5f, 5, RDItemTags.ORB_BLOCK);

    public HoraiDamaNoEdaItem(float attackDamage, float attackSpeed, Properties settings) {
        super(HORAI_DAMA_NO_EDA, attackDamage + 1f, attackSpeed - 2.4f, settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            ServerLevel serverWorld = (ServerLevel) world;

            DelayedTask.repeat(world.getServer(), 3, 5, () -> {
                if (!player.isAlive() || player.isRemoved() || player.level() != serverWorld) return;
                var aim = DanmakuAim.projectile(player, player.getEyePosition(), 1.5f);
                float pitch = aim.pitch();
                float yaw = aim.yaw();
                DanmakuEntity center = spawnFireball(serverWorld, player, pitch, yaw);
                spawnFireball(serverWorld, player, pitch, yaw - 10);
                spawnFireball(serverWorld, player, pitch, yaw + 10);

                if (center != null) {
                    world.playSound(null, center.getOnPos(), RDSoundEvents.FIRE.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            });

            ItemCooldowns itemCooldownManager = player.getCooldowns();
            itemCooldownManager.addCooldown(stack, 20 * 5);
            if (!player.hasInfiniteMaterials()) {
                stack.hurtAndBreak(1, player, hand);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.use(world, user, hand);
    }

    private static DanmakuEntity spawnFireball(ServerLevel world, ServerPlayer player, float pitch, float yaw) {
        DanmakuEntity fireball = DanmakuTrajectory.spawnByItemStack(
                world, player, player.getX(), player.getEyeY(), player.getZ(),
                DanmakuTypes.random(DanmakuTypes.FIREBALL).create(),
                pitch, yaw, 0.0F, 0.8F
        );
        if (fireball != null) {
            fireball.setDanmakuProperties(fireball.getDanmakuProperties()
                    .withDamage(3.0F)
                    .withSpeed(1.5F)
                    .withScale(1.15F));
            fireball.setHitCallback((self, target, damage) ->
                    target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 60)));
        }
        return fireball;
    }
}
