package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ResidentQuestUseMixin {
    @Inject(method = "awardStat(Lnet/minecraft/stats/Stat;I)V", at = @At("TAIL"))
    private void reverieDreams$used(Stat<?> stat, int amount, CallbackInfo callback) {
        if (stat.getType() == Stats.ITEM_USED && stat.getValue() instanceof Item item)
            ResidentQuestEvents.item((ServerPlayer) (Object) this, ResidentQuest.Event.USE, new ItemStack(item), amount);
    }
}
