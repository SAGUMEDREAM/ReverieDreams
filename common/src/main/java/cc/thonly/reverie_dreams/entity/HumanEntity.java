package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.settlement.SettlementDutyGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanResidenceGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanVillageShop;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomy;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomyGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanFarmGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanVillageStreet;
import cc.thonly.reverie_dreams.world.settlement.SettlementGroundNavigation;
import cc.thonly.reverie_dreams.world.settlement.SettlementPilotData;
import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public final class HumanEntity extends BaseNPCLikeEntity {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(HumanEntity.class, EntityDataSerializers.INT);
    private boolean variantInitialized;
    private @Nullable BlockPos residenceBed;
    private @Nullable BlockPos residencePost;
    private boolean residencePostWorkstation;
    private int farmParcel = -1;
    private String residenceActivity = "at_home";
    private @Nullable BlockPos residenceLeisure;
    private long residenceLeisureUntil;
    private long residenceNextLeisure;
    private final SettlementTradeSession settlementTradeSession = new SettlementTradeSession();
    private final HumanVillageShop shop = new HumanVillageShop(this);
    private final HumanEconomy economy = new HumanEconomy(this);

    public HumanEconomy economy() { return this.economy; }

    @Override public Boolean consumeHunger() {
        return this.economy != null && !this.isTame() && this.economy.enrolled();
    }

    public SettlementTradeSession settlementTradeSession() {
        return this.settlementTradeSession;
    }
    public HumanEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level, MobSkinTypes.HUMAN_01);
    }

    public int variant() { return this.entityData.get(VARIANT); }

    public void setVariant(int variant) {
        int normalized = Math.clamp(variant, 0, MobSkinTypes.HUMAN_VARIANTS.size() - 1);
        this.entityData.set(VARIANT, normalized);
        this.setSkinType(MobSkinTypes.HUMAN_VARIANTS.get(normalized));
        this.setDefaultSkinType(this.getSkinType());
        this.variantInitialized = true;
    }

    public @Nullable BlockPos residenceBed() { return this.residenceBed; }

    public void setResidenceBed(BlockPos head) {
        this.residenceBed = head.immutable();
        this.setPersistenceRequired();
    }

    public @Nullable BlockPos residencePost() { return this.residencePost; }
    public boolean residencePostIsWorkstation() { return this.residencePostWorkstation; }
    public int farmParcel() { return this.farmParcel; }
    public void setFarmParcel(int parcel) { this.farmParcel = parcel; }
    public String residenceActivity() { return this.residenceActivity; }
    public void setResidenceActivity(String activity) { this.residenceActivity = activity; }
    public void setResidencePost(BlockPos post, boolean workstation) {
        this.residencePost = post.immutable();
        this.residencePostWorkstation = workstation;
    }
    public void clearResidencePost() { this.residencePost = null; }
    public @Nullable BlockPos residenceLeisure() { return this.residenceLeisure; }
    public long residenceLeisureUntil() { return this.residenceLeisureUntil; }
    public long residenceNextLeisure() { return this.residenceNextLeisure; }
    public void planResidenceLeisure(@Nullable BlockPos target, long until, long next) {
        this.residenceLeisure = target == null ? null : target.immutable();
        this.residenceLeisureUntil = until;
        this.residenceNextLeisure = next;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                       EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        var result = super.finalizeSpawn(level, difficulty, reason, group);
        if (!this.variantInitialized) this.setVariant(this.random.nextInt(MobSkinTypes.HUMAN_VARIANTS.size()));
        return result;
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        var saved = input.getInt("HumanVariant");
        if (saved.isPresent()) {
            // Keep an explicitly customized Skin while restoring the appearance index.
            var skin = this.getSkinType();
            var defaultSkin = this.getDefaultSkinType();
            this.setVariant(saved.get());
            if (!MobSkinTypes.HUMAN_VARIANTS.contains(skin) && skin != MobSkinTypes.DEFAULT) {
                this.setSkinType(skin);
                this.setDefaultSkinType(defaultSkin);
            }
        } else {
            int index = MobSkinTypes.HUMAN_VARIANTS.indexOf(this.getSkinType());
            if (index >= 0 || this.getSkinType() == MobSkinTypes.DEFAULT) {
                boolean explicitSkin = input.read("Skin", cc.thonly.reverie_dreams.data.skin.SkinType.MERGED_CODEC).isPresent();
                this.setVariant(explicitSkin && index >= 0 ? index : Math.floorMod(this.getUUID().hashCode(), MobSkinTypes.HUMAN_VARIANTS.size()));
            } else {
                this.variantInitialized = true;
            }
        }
        this.residenceBed = input.read("ResidenceBed", BlockPos.CODEC).orElse(null);
        this.residencePost = input.read("ResidencePost", BlockPos.CODEC).orElse(null);
        this.residencePostWorkstation = input.getBooleanOr("ResidencePostWorkstation", false);
        this.farmParcel = input.getIntOr("FarmParcel", -1);
        this.residenceActivity = input.getStringOr("ResidenceActivity", "at_home");
        this.residenceLeisure = input.read("ResidenceLeisure", BlockPos.CODEC).orElse(null);
        this.residenceLeisureUntil = input.getLongOr("ResidenceLeisureUntil", 0);
        this.residenceNextLeisure = input.getLongOr("ResidenceNextLeisure", 0);
        if (this.residenceBed != null) this.setPersistenceRequired();
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("HumanVariant", this.variant());
        if (this.residenceBed != null) output.store("ResidenceBed", BlockPos.CODEC, this.residenceBed);
        if (this.residencePost != null) output.store("ResidencePost", BlockPos.CODEC, this.residencePost);
        output.putBoolean("ResidencePostWorkstation", this.residencePostWorkstation);
        if (this.farmParcel >= 0) output.putInt("FarmParcel", this.farmParcel);
        output.putString("ResidenceActivity", this.residenceActivity);
        if (this.residenceLeisure != null) output.store("ResidenceLeisure", BlockPos.CODEC, this.residenceLeisure);
        output.putLong("ResidenceLeisureUntil", this.residenceLeisureUntil);
        output.putLong("ResidenceNextLeisure", this.residenceNextLeisure);
    }

    @Override
    public void init() {
        super.init();
        var scale = this.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(1.0);
        }
    }

    @Override
    public Boolean canPickItem() {
        return false;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new SettlementGroundNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(5, new HumanFarmGoal(this));
        this.goalSelector.addGoal(6, new HumanEconomyGoal(this));
        this.goalSelector.addGoal(SettlementDutyGoal.PRIORITY, new SettlementDutyGoal(this));
        this.goalSelector.addGoal(SettlementDutyGoal.PRIORITY, new HumanResidenceGoal(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) this.economy.tick();
        if (!this.level().isClientSide()) this.shop.tick();
        if (!this.level().isClientSide()) HumanVillageStreet.tick(this);
        if (!this.level().isClientSide()) this.settlementTradeSession.tick(this);
        SettlementDutyGoal.tickSleepingResident(this);
        HumanResidenceGoal.tickSleepingResident(this);
        if (this.getNavigation() instanceof SettlementGroundNavigation navigation) navigation.tickResidenceDoors();
        super.tick();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.dead) {
            HumanVillageStreet.died(this);
            SettlementPilotData.noteCarrier(this, "carrier_died");
            this.economy.die();
            this.settlementTradeSession.close();
            SettlementPilotData.unassign(this);
        }
    }

    @Override public void remove(RemovalReason reason) {
        if (!this.level().isClientSide() && reason == RemovalReason.UNLOADED_TO_CHUNK) {
            SettlementPilotData.noteCarrier(this, "carrier_unloaded_cargo_retained");
        }
        if (this.economy != null) this.economy.unload();
        super.remove(reason);
    }

    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
        boolean damaged = super.hurtServer(level, source, amount);
        if (damaged && source.getEntity() instanceof HumanEntity attacker) {
            var data = HumanEconomy.existing(level);
            if (data != null) data.conflict(this.getUUID(), attacker.getUUID(), level.getGameTime());
            this.economy.cancelVisit();
        }
        return damaged;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !ItemUtils.shouldPass(player, hand)
                && player instanceof ServerPlayer customer && this.settlementTradeSession.interact(this, customer)) {
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.mobInteract(player, hand);
    }
}
