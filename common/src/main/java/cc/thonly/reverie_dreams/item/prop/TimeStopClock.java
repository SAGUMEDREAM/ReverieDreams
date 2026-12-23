package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.time.TimeFields;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;


public class TimeStopClock extends Item {
    public TimeStopClock(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        MinecraftServer server = world.getServer();
        if (world.isClientSide() || server == null) {
            return InteractionResult.PASS;
        }

        boolean singleplayerHost = server.isSingleplayer() && server.getPlayerList().getPlayerCount() <= 1;
        boolean hasPermission = singleplayerHost
                || (user instanceof ServerPlayer serverPlayer
                && serverPlayer.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        if (!hasPermission && !server.getGameRules().get(RDBuiltInGameRules.ALLOW_MULTIPLAYER_TIME_STOP.value())) {
            user.sendSystemMessage(Component.translatable("message.reverie_dreams.time_stop.no_permission"));
            return InteractionResult.FAIL;
        }

        ItemStack itemStack = user.getItemInHand(hand);
        ItemCooldowns itemCooldownManager = user.getCooldowns();
        if (itemCooldownManager.isOnCooldown(itemStack)) {
            return InteractionResult.FAIL;
        }
        if (!(user instanceof ServerPlayer caster) || !TimeFields.cast(caster)) {
            user.sendSystemMessage(Component.translatable("message.reverie_dreams.time_stop.already_frozen"));
            return InteractionResult.FAIL;
        }
        itemCooldownManager.addCooldown(itemStack, TimeFields.COOLDOWN);
        world.playSound(null, user.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.5f, 1.0f);

        if (!user.hasInfiniteMaterials()) {
            itemStack.hurtWithoutBreaking(1, user);
            if (itemStack.isDamageableItem() && itemStack.getDamageValue() >= itemStack.getMaxDamage()) {
                itemStack.shrink(1);
            }
        }

        return InteractionResult.SUCCESS_SERVER;
    }
}
