package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuTrajectory;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.IntConsumer;

public class HakureiCane extends SwordItem {
    public static final String FOCUSED_SHOT_TAG = "reverie_dreams:hakurei_focused";
    public static final ToolMaterial HAKUREI_CANE = new ToolMaterial(RDBlockTags.EMPTY, 250, 4.0f, 3.5f, 5, ItemTags.IRON_TOOL_MATERIALS);

    public HakureiCane(float attackDamage, float attackSpeed, Properties settings) {
        super(HAKUREI_CANE, attackDamage, attackSpeed, settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            boolean focused = player.isShiftKeyDown();
            int lanes = consumePower(player.getInventory(), RDItems.POWER.asItem(), player.hasInfiniteMaterials(), focused ? 3 : 1);
            if (lanes == 0) {
                return InteractionResult.FAIL;
            }
            ServerLevel serverWorld = (ServerLevel) world;
            var aim = DanmakuCombat.Aim.from(user, user.getEyePosition());
            float pitch = aim.pitch();
            float yaw = aim.yaw();

            Vec3 look = Vec3.directionFromRotation(pitch, yaw);
            Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();

            Runnable factory = () -> {
                if (!player.isAlive() || player.isRemoved() || player.level() != serverWorld) {
                    return;
                }
                forEachLane(lanes, side -> spawnDanmaku(serverWorld, user, side,
                        side == 0 ? look : right, pitch, yaw - side, focused));
                SoundEventPlayUtils.playSound(user, RDSoundEvents.FIRE.value(), SoundSource.NEUTRAL, 1.0f, 1.0f);
            };
            factory.run();
            DelayedTask.createFromSecond(serverWorld.getServer(), 0.2f, () -> {
                factory.run();
                DelayedTask.createFromSecond(serverWorld.getServer(), 0.3f, factory);
            });

            ItemCooldowns itemCooldownManager = player.getCooldowns();
            itemCooldownManager.addCooldown(stack, 5);
            if (!player.hasInfiniteMaterials()) {
                stack.hurtWithoutBreaking(1, player);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.use(world, user, hand);
    }

    // Pay once per activation; all three waves retain the same available lanes.
    static int consumePower(Container inventory, Item power, boolean infinite) {
        return consumePower(inventory, power, infinite, 3);
    }

    static int consumePower(Container inventory, Item power, boolean infinite, int lanes) {
        if (infinite)
            return lanes;
        int consumed = 0;
        for (int slot = 0; slot < inventory.getContainerSize() && consumed < lanes; slot++) {
            ItemStack ammo = inventory.getItem(slot);
            if (!ammo.isEmpty() && ammo.is(power)) {
                int amount = Math.min(lanes - consumed, ammo.getCount());
                ammo.shrink(amount);
                consumed += amount;
            }
        }
        if (consumed > 0)
            inventory.setChanged();
        return consumed;
    }

    static void forEachLane(int count, IntConsumer fire) {
        if (count > 0)
            fire.accept(0);
        if (count > 1)
            fire.accept(-1);
        if (count > 2)
            fire.accept(1);
    }

    private void spawnDanmaku(ServerLevel world, Player user, double sideOffset, Vec3 right, float pitch, float yaw, boolean focused) {
        Vec3 pos = user.position().add(right.scale(sideOffset));

        DanmakuEntity danmaku = DanmakuTrajectory.spawnByItemStack(
                world,
                user,
                pos.x, user.getEyeY(), pos.z,
                DanmakuTypes.withColor(DanmakuTypes.AMULET, ItemColor.RED).create(),
                pitch, yaw,
                0.0f, 0.8f
        );

        if (danmaku != null) {
            if (focused) danmaku.addTag(FOCUSED_SHOT_TAG);
            danmaku.setDanmakuProperties(
                    danmaku.getDanmakuProperties().withSpeed(3.4f)
            );
        }
    }
}
