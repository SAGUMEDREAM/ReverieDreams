package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestReceipt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ResidentQuestReceiptMixin implements ResidentQuestReceipt {
    @Unique private String reverieDreams$receipt = "";
    @Unique private String reverieDreams$challengeReceipt = "";

    @Override
    public String reverieDreams$questReceipt() { return reverieDreams$receipt; }

    @Override
    public void reverieDreams$questReceipt(String value) { reverieDreams$receipt = value; }

    @Override
    public String reverieDreams$challengeReceipt() { return reverieDreams$challengeReceipt; }

    @Override
    public void reverieDreams$challengeReceipt(String value) { reverieDreams$challengeReceipt = value; }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void reverieDreams$restoreChallengeReceipt(ServerPlayer previous, boolean keepEverything, CallbackInfo callback) {
        reverieDreams$challengeReceipt = ((ResidentQuestReceipt) previous).reverieDreams$challengeReceipt();
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void reverieDreams$readReceipt(ValueInput input, CallbackInfo callback) {
        reverieDreams$receipt = input.getStringOr(KEY, "");
        reverieDreams$challengeReceipt = input.getStringOr(CHALLENGE_KEY, "");
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void reverieDreams$saveReceipt(ValueOutput output, CallbackInfo callback) {
        if (!reverieDreams$receipt.isEmpty()) output.putString(KEY, reverieDreams$receipt);
        if (!reverieDreams$challengeReceipt.isEmpty()) output.putString(CHALLENGE_KEY, reverieDreams$challengeReceipt);
    }
}
