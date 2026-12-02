package cc.thonly.reverie_dreams.mixin.block;

import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import cc.thonly.reverie_dreams.world.dream.DreamNightmareEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Actual first loot unpack covers opening, breaking and extraction; vanilla clears the marker once.
 */
@Mixin(RandomizableContainer.class)
public interface DreamNightmareLootMixin {
    @Inject(method = "unpackLootTable", at = @At("HEAD"))
    default void reverie_dreams$wakeSeal(Player player, CallbackInfo ci) {
        var container = (RandomizableContainer) this;
        if (DreamChestLoot.NIGHTMARE.equals(container.getLootTable()) && container.getLevel() instanceof ServerLevel level)
            DreamNightmareEvents.wake(level, container.getBlockPos());
    }
}
