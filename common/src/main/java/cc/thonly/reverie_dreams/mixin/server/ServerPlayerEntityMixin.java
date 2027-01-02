package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.api.entity.LivingEntityDataModifier;
import cc.thonly.reverie_dreams.data.accessory.KeepsakeTimers;
import cc.thonly.reverie_dreams.restaurant.Settlement;
import cc.thonly.reverie_dreams.restaurant.SettlementParty;
import cc.thonly.reverie_dreams.restaurant.SettlementRewards;
import cc.thonly.reverie_dreams.server.player.SpiritComponent;
import cc.thonly.reverie_dreams.world.dream.DreamSleepAnchor;
import cc.thonly.reverie_dreams.world.dream.DreamStepState;
import cc.thonly.reverie_dreams.item.prop.DreamStepItem;
import cc.thonly.reverie_dreams.world.trading_card.ITradingCardPlayer;
import cc.thonly.reverie_dreams.world.trading_card.TradingCardManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityMixin extends Player implements ITradingCardPlayer, DreamSleepAnchor, DreamStepState, SettlementParty {
    @Unique
    private TradingCardManager reverie_dreams$tradingCardManager;
    @Unique
    private BlockPos reverie_dreams$dreamSleepAnchor;
    @Unique
    private GlobalPos reverie_dreams$dreamEntryBed;
    @Unique
    private boolean reverie_dreams$loadingSleepData;
    @Unique
    private boolean reverie_dreams$usedDreamStep;

    public ServerPlayerEntityMixin(Level world, GameProfile profile) {
        super(world, profile);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    public void onInit(MinecraftServer server, ServerLevel world, GameProfile profile, ClientInformation clientOptions, CallbackInfo ci) {
        ServerPlayer serverPlayer = (ServerPlayer) (Object) this;
        this.reverie_dreams$tradingCardManager = new TradingCardManager(serverPlayer);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void reverie_dreams$beginReadSleepData(ValueInput view, CallbackInfo ci) {
        // Vanilla wakes a saved sleeper during this read; that must not start another trip.
        this.reverie_dreams$loadingSleepData = true;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    public void read(ValueInput view, CallbackInfo ci) {
        KeepsakeTimers.of((ServerPlayer) (Object) this).read(view);
        this.reverie_dreams$tradingCardManager.read(view);
        this.reverie_dreams$dreamSleepAnchor = view.read("ReverieDreamSleepAnchor", BlockPos.CODEC).orElse(null);
        this.reverie_dreams$dreamEntryBed = view.read("ReverieDreamEntryBed", GlobalPos.CODEC).orElse(null);
        this.reverie_dreams$usedDreamStep = view.getBooleanOr("ReverieDreamStepUsed", false);
        this.reverie_dreams$loadingSleepData = false;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    public void write(ValueOutput view, CallbackInfo ci) {
        KeepsakeTimers.of((ServerPlayer) (Object) this).write(view);
        this.reverie_dreams$tradingCardManager.write(view);
        view.storeNullable("ReverieDreamSleepAnchor", BlockPos.CODEC, this.reverie_dreams$dreamSleepAnchor);
        view.storeNullable("ReverieDreamEntryBed", GlobalPos.CODEC, this.reverie_dreams$dreamEntryBed);
        view.putBoolean("ReverieDreamStepUsed", this.reverie_dreams$usedDreamStep);
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void reverieDreams$reserveExperience(DamageSource source, CallbackInfo ci) {
        var player = (ServerPlayer) (Object) this;
        KeepsakeTimers.of(player).beforeDeath(player);
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void reverie_dreams$restoreSleepAnchor(ServerPlayer previous, boolean keepEverything, CallbackInfo ci) {
        var oldGrowth = (LivingEntityDataModifier) previous;
        float earned = Math.max(0F, oldGrowth.reverie_dreams$getMaxHealthModifier());
        float lost = keepEverything ? 0F : Math.min(2F, earned);
        ((LivingEntityDataModifier) this).reverie_dreams$setMaxHealthModifier(earned - lost);
        var self = (ServerPlayer) (Object) this;
        KeepsakeTimers.of(previous).restore(self, keepEverything);
        if (!keepEverything) SpiritComponent.of(self).afterDeath();
        var health = self.getAttribute(Attributes.MAX_HEALTH);
        if (lost > 0 && health != null) {
            health.setBaseValue(Math.max(1, health.getBaseValue() - lost));
            self.setHealth(Math.min(self.getHealth(), self.getMaxHealth()));
        }
        this.reverie_dreams$dreamSleepAnchor = ((DreamSleepAnchor) previous).reverie_dreams$getDreamSleepAnchor();
        this.reverie_dreams$dreamEntryBed = ((DreamSleepAnchor) previous).reverie_dreams$getDreamEntryBed();
        this.reverie_dreams$usedDreamStep = ((DreamStepState) previous).reverie_dreams$hasUsedDreamStep();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void reverie_dreams$recoverDreamStep(CallbackInfo ci) {
        DreamStepItem.recoverOnLanding((ServerPlayer) (Object) this);
    }

    @Override
    public boolean reverie_dreams$hasUsedDreamStep() {
        return this.reverie_dreams$usedDreamStep;
    }

    @Override
    public void reverie_dreams$setUsedDreamStep(boolean used) {
        this.reverie_dreams$usedDreamStep = used;
    }

    @Override
    public BlockPos reverie_dreams$getDreamSleepAnchor() {
        return this.reverie_dreams$dreamSleepAnchor;
    }

    @Override
    public void reverie_dreams$setDreamSleepAnchor(BlockPos pos) {
        this.reverie_dreams$dreamSleepAnchor = pos == null ? null : pos.immutable();
    }

    @Override
    public GlobalPos reverie_dreams$getDreamEntryBed() {
        return this.reverie_dreams$dreamEntryBed;
    }

    @Override
    public void reverie_dreams$setDreamEntryBed(GlobalPos pos) {
        this.reverie_dreams$dreamEntryBed = pos == null ? null : GlobalPos.of(pos.dimension(), pos.pos().immutable());
    }

    @Override
    public boolean reverie_dreams$isLoadingSleepData() {
        return this.reverie_dreams$loadingSleepData;
    }

    @Override
    public TradingCardManager getReverie_dreams$tradingCardManager() {
        return this.reverie_dreams$tradingCardManager;
    }

    @Override
    public LivingEntity getBaseEntity() {
        return (ServerPlayer) (Object) this;
    }

    @Override
    public void settle(Entity source, Settlement settlement) {
        SettlementRewards.grant(source, (ServerPlayer) (Object) this, settlement);
    }
}
