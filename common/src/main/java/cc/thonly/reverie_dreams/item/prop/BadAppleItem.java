package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.api.dialog.DialogVideoAPI;
import cc.thonly.reverie_dreams.registry.content.sound.RDJukeboxSongs;
import cc.thonly.reverie_dreams.server.dialog.video.DialogPlayerManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

@SuppressWarnings("resource")
public class BadAppleItem extends Item {
    public static final String FILE_NAME = "badapple.json";

    public BadAppleItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer && !DialogPlayerManager.canStartBadApple(serverPlayer)) {
            return InteractionResult.FAIL;
        }
        return super.use(world, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
        if (!world.isClientSide() && user instanceof ServerPlayer serverPlayer) {
            ResourceKey<SoundEvent> key = RDJukeboxSongs.BAD_APPLE.getSoundEventKey();
            SoundEvent sound = key == null ? null : new SoundEvent(key.identifier(), Optional.empty());
            // Playback can start elsewhere while eating. Only consume on a successful start.
            if (DialogVideoAPI.play(serverPlayer, FILE_NAME, sound) == null) return stack;
            // Sync the initial 0.75 s delay to the client so holding use won't restart eating.
            serverPlayer.getCooldowns().addCooldown(stack, 15);
        }
        return super.finishUsingItem(stack, world, user);
    }
}
