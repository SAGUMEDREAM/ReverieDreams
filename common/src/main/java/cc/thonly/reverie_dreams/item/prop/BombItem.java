package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import cc.thonly.reverie_dreams.registry.content.advancement.RDCriteriaTriggers;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaOpponent;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import net.minecraft.world.phys.Vec3;


public class BombItem extends Item {
    public BombItem(Properties settings) {
        super(settings);
    }

    static boolean friendly(Player user, Entity target) {
        if (target instanceof ArenaOpponent actor && actor.inMatch()) return true;
        if (target instanceof Player && user.level() == target.level()
                && ArenaProtection.isField(user.level())) return true;
        if (target == user || user.isAlliedTo(target) || target instanceof Player other && !user.canHarmPlayer(other)) return true;
        Entity owner = target instanceof TamableAnimal pet ? pet.getOwner()
                : target instanceof AbstractNPCEntity npc ? npc.getOwner() : null;
        return owner != null && (owner == user || user.isAlliedTo(owner));
    }

    public static boolean hostile(Player user, BaseDanmakuEntity bullet) {
        Entity owner = bullet.getOwner();
        return owner != null && !friendly(user, owner);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer player) {
            release(player, user.getItemInHand(hand));
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean quickRelease(ServerPlayer player) {
        if (tryRelease(player, player.getOffhandItem())) return true;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (tryRelease(player, stack)) return true;
        }
        return false;
    }

    private static boolean tryRelease(ServerPlayer player, ItemStack stack) {
        if (!stack.is(RDItems.BOMB.asItem()) || player.getCooldowns().isOnCooldown(stack)) return false;
        var cooldown = stack.get(DataComponents.USE_COOLDOWN);
        if (cooldown != null) cooldown.apply(stack, player);
        ((BombItem) stack.getItem()).release(player, stack);
        return true;
    }

    private void release(ServerPlayer user, ItemStack itemStack) {
        DanmakuCombat.usedBomb(user);
        ServerLevel serverWorld = user.level();
        serverWorld.playSound(null, user.getX(), user.getEyeY(), user.getZ(), RDSoundEvents.SPELL_CARD, user.getSoundSource(), 1.0f, 1.0f);
        var bullets = serverWorld.getEntitiesOfClass(BaseDanmakuEntity.class, user.getBoundingBox().inflate(20),
                bullet -> hostile(user, bullet));
        // Cancel immediately. Spread the visual cost over a bounded, evenly sampled wave.
        var fragments = new ArrayList<Vec3>();
        int count = Math.min(bullets.size(), CombatVisuals.Wave.LIMIT);
        for (int i = 0; i < count; i++) {
            fragments.add(bullets.get(i * bullets.size() / count).position());
        }
        for (var bullet : bullets) bullet.discard();
        var wave = new CombatVisuals.Wave(user.position(), fragments);
        for (var viewer : serverWorld.players()) {
            if (viewer.distanceToSqr(user) <= 32 * 32) CombatVisuals.send(viewer, wave);
        }
        if (!bullets.isEmpty()) {
            serverWorld.addFreshEntity(new ItemEntity(serverWorld, user.getX(), user.getY(), user.getZ(),
                    new ItemStack(RDItems.POINT.asItem(), Math.min(24, bullets.size()))));
        }
        user.awardStat(Stats.ITEM_USED.get(this));
        RDCriteriaTriggers.USE_ITEM.value().trigger(user, itemStack);
        itemStack.consume(1, user);
    }
}
