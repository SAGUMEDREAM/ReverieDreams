package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.advancement.SimpleTrigger;
import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.advancements.criterion.LootTableTrigger;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTableTrigger.class)
abstract class JourneyLootMixin {
    @Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/resources/ResourceKey;)V", at = @At("TAIL"))
    private void reverieDreams$treasure(ServerPlayer player, ResourceKey<LootTable> table, CallbackInfo ci) {
        var id = table.identifier();
        if (!id.getNamespace().equals(ReverieDreams.MOD_ID)) return;
        if (id.getPath().startsWith("chest/gensokyo/scarlet/") && GensokyoWorlds.isGensokyo(player.level()))
            JourneyGoal.SCARLET_TREASURE.grant(player);
        if (player.level().dimension().equals(RDBuiltinLevels.THE_MOON)
                && (id.getPath().startsWith("chest/moon_") || id.getPath().startsWith("chest/lunar_")))
            SimpleTrigger.trigger(player, RDBuiltInAdvancements.TREASURES_BENEATH_THE_MOON.identifier());
    }
}
