package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.RuleMigration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(MinecraftServer.class)
abstract class ServerGameRulesMixin {
    @Shadow @Final private SavedDataStorage savedDataStorage;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/gamerules/GameRules;<init>(Lnet/minecraft/world/flag/FeatureFlagSet;Lnet/minecraft/world/level/gamerules/GameRuleMap;)V"), index = 1)
    private GameRuleMap reverieDreams$importLegacyRules(GameRuleMap map) {
        return RuleMigration.apply(savedDataStorage, map);
    }
}
