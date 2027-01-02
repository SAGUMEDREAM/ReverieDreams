package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.world.settlement.FarmHousehold;
import cc.thonly.reverie_dreams.world.settlement.HumanFamily;
import cc.thonly.reverie_dreams.world.settlement.HumanChildGoal;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.settlement.SettlementDutyGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanResidenceGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanStreetRestGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanVillageShop;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomy;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomyGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanFarmGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanFishingGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanProfessionGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanShepherdGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanWaterEscapeGoal;
import cc.thonly.reverie_dreams.world.settlement.HumanWorkSounds;
import cc.thonly.reverie_dreams.world.settlement.HumanVillageStreet;
import cc.thonly.reverie_dreams.world.settlement.SettlementGroundNavigation;
import cc.thonly.reverie_dreams.world.settlement.SettlementPilotData;
import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomyData;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class HumanEntity extends BaseNPCLikeEntity implements SettlementTradeSession.Merchant {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(HumanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> WORK_TOOL = SynchedEntityData.defineId(HumanEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> CHILD = SynchedEntityData.defineId(HumanEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Identifier CHILD_SCALE = Identifier.parse("reverie_dreams:human_child_scale");
    public static final double CHILD_SCALE_FACTOR = .65;
    private @Nullable HumanFamily family;

    public boolean isChild() { return this.entityData.get(CHILD); }
    public @Nullable HumanFamily family() { return this.family; }
    public void setFamily(HumanFamily family) { this.family = Objects.requireNonNull(family); this.setPersistenceRequired(); }

    /** Independent of vanilla baby age: uniform body/eye/collision scale, permanently a child. */
    public void setChild(boolean child) {
        this.setChildState(child);
        if (child && MobSkinTypes.HUMAN_ELDER_SKINS.contains(MobSkinTypes.HUMAN_VARIANTS.get(this.variant()))) {
            this.applyVariant(this.variant(), true);
        }
    }

    private void setChildState(boolean child) {
        this.entityData.set(CHILD, child);
        if (!this.level().isClientSide()) {
            var scale = this.getAttribute(Attributes.SCALE);
            if (scale != null) {
                scale.removeModifier(CHILD_SCALE);
                if (child) scale.addTransientModifier(new AttributeModifier(CHILD_SCALE, CHILD_SCALE_FACTOR - 1,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            if (child) {
                this.setAge(0);
                this.setTarget(null);
                this.setWorkTool(Items.AIR);
                this.settlementTradeSession.close();
                this.economy.cancelVisit();
            }
        }
        this.refreshDimensions();
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (CHILD.equals(key)) this.refreshDimensions();
    }

    @Override public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(this.isChild() ? null : target);
    }

    private boolean farming;
    private boolean variantInitialized;

    public void showFarmTool(boolean visible) {
        this.farming = visible;
        this.setWorkTool(visible ? HumanEconomy.toolFor(HumanEconomyData.Profession.FARMER, this.getUUID()) : Items.AIR);
    }

    public boolean showsFarmTool() {
        return this.workTool().is(ItemTags.HOES);
    }

    private void setWorkTool(Item item) {
        if (this.entityData.get(WORK_TOOL).getItem() != item)
            this.entityData.set(WORK_TOOL, item == Items.AIR ? ItemStack.EMPTY : item.getDefaultInstance());
    }

    public ItemStack workTool() {
        return this.isSleeping() || !this.getMainHandItem().isEmpty() ? ItemStack.EMPTY : this.entityData.get(WORK_TOOL);
    }
    private @Nullable BlockPos residenceBed;
    private @Nullable BlockPos residencePost;
    private boolean residencePostWorkstation;
    private int farmParcel = -1;
    private @Nullable FarmHousehold farmHousehold;
    public @Nullable FarmHousehold farmHousehold() { return this.farmHousehold; }
    public void setFarmHousehold(FarmHousehold household) {
        this.farmHousehold = household;
        this.setFarmParcel(household.parcel());
        this.setPersistenceRequired();
    }
    private String residenceActivity = "at_home";
    private @Nullable BlockPos residenceLeisure;
    private long residenceLeisureUntil;
    private long residenceNextLeisure;
    private final SettlementTradeSession settlementTradeSession = new SettlementTradeSession();
    private final HumanVillageShop shop = new HumanVillageShop(this);
    private final HumanEconomy economy = new HumanEconomy(this);
    private final HumanWorkSounds workSounds = new HumanWorkSounds(this);
    public HumanWorkSounds workSounds(){return this.workSounds;}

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
        this.applyVariant(variant, false);
    }

    private void applyVariant(int variant, boolean preserveCustomSkin) {
        int normalized = Math.clamp(variant, 0, MobSkinTypes.HUMAN_VARIANTS.size() - 1);
        if (this.isChild()) normalized = MobSkinTypes.childVariant(normalized, this.getUUID());
        this.entityData.set(VARIANT, normalized);
        var skin = MobSkinTypes.HUMAN_VARIANTS.get(normalized);
        if (!preserveCustomSkin || this.getSkinType() == MobSkinTypes.DEFAULT
                || MobSkinTypes.HUMAN_VARIANTS.contains(this.getSkinType())) {
            this.setSkinType(skin);
            this.setDefaultSkinType(skin);
        } else if (this.isChild() && MobSkinTypes.HUMAN_ELDER_SKINS.contains(this.getDefaultSkinType())) {
            this.setDefaultSkinType(skin);
        }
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
        builder.define(WORK_TOOL, ItemStack.EMPTY);
        builder.define(CHILD, false);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                       EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        var result = super.finalizeSpawn(level, difficulty, reason, group);
        if (this.isChild()) this.setAge(0);
        if (!this.variantInitialized) this.setVariant(this.random.nextInt(MobSkinTypes.HUMAN_VARIANTS.size()));
        return result;
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        // A snapshot can replace an existing entity's age and variant together. Ignore its previous index.
        this.setChildState(input.getBooleanOr("HumanChild", false));
        var saved = input.getInt("HumanVariant");
        if (saved.isPresent()) {
            this.applyVariant(saved.get(), true);
        } else {
            var skin = this.getSkinType();
            int index = MobSkinTypes.HUMAN_VARIANTS.indexOf(skin);
            if (index >= 0 || skin == MobSkinTypes.DEFAULT) {
                boolean explicitSkin = input.read("Skin", SkinType.MERGED_CODEC).isPresent();
                this.setVariant(explicitSkin && index >= 0 ? index : Math.floorMod(this.getUUID().hashCode(), MobSkinTypes.HUMAN_VARIANTS.size()));
            } else if (this.isChild() && MobSkinTypes.HUMAN_ELDER_SKINS.contains(this.getDefaultSkinType())) {
                this.applyVariant(MobSkinTypes.HUMAN_VARIANTS.indexOf(this.getDefaultSkinType()), true);
            } else {
                this.variantInitialized = true;
            }
        }
        this.family = input.read("HumanFamily", HumanFamily.CODEC).orElse(null);
        this.residenceBed = input.read("ResidenceBed", BlockPos.CODEC).orElse(null);
        this.residencePost = input.read("ResidencePost", BlockPos.CODEC).orElse(null);
        this.residencePostWorkstation = input.getBooleanOr("ResidencePostWorkstation", false);
        this.farmParcel = input.getIntOr("FarmParcel", -1);
        this.farmHousehold = input.read("FarmHousehold", FarmHousehold.CODEC).orElse(null);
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
        output.putBoolean("HumanChild", this.isChild());
        if (this.family != null) output.store("HumanFamily", HumanFamily.CODEC, this.family);
        if (this.residenceBed != null) output.store("ResidenceBed", BlockPos.CODEC, this.residenceBed);
        if (this.residencePost != null) output.store("ResidencePost", BlockPos.CODEC, this.residencePost);
        output.putBoolean("ResidencePostWorkstation", this.residencePostWorkstation);
        if (this.farmParcel >= 0) output.putInt("FarmParcel", this.farmParcel);
        if (this.farmHousehold != null) output.store("FarmHousehold", FarmHousehold.CODEC, this.farmHousehold);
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
        var navigation = new SettlementGroundNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HumanWaterEscapeGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(2, new HumanChildGoal(this));
        this.goalSelector.addGoal(4, new HumanStreetRestGoal(this));
        this.goalSelector.addGoal(5, new HumanFarmGoal(this));
        this.goalSelector.addGoal(6, new HumanEconomyGoal(this));
        this.goalSelector.addGoal(6, new HumanProfessionGoal(this));
        this.goalSelector.addGoal(6, new HumanFishingGoal(this));
        this.goalSelector.addGoal(6, new HumanShepherdGoal(this));
        this.goalSelector.addGoal(SettlementDutyGoal.PRIORITY, new SettlementDutyGoal(this));
        this.goalSelector.addGoal(SettlementDutyGoal.PRIORITY, new HumanResidenceGoal(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) this.economy.tick();
        if (!this.level().isClientSide()) this.shop.tick();
        if (!this.level().isClientSide() && !this.isChild()) HumanVillageStreet.tick(this);
        if (!this.level().isClientSide()) this.settlementTradeSession.tick(this);
        SettlementDutyGoal.tickSleepingResident(this);
        HumanResidenceGoal.tickSleepingResident(this);
        if (this.getNavigation() instanceof SettlementGroundNavigation navigation) navigation.tickResidenceDoors();
        super.tick();
        if (!this.level().isClientSide()) {
            if (!this.farming) this.setWorkTool(this.economy.workTool());
            this.workSounds.tick();
        }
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
        if (!this.level().isClientSide()) HumanFishingGoal.clearHook(this);
        if (!this.level().isClientSide() && reason == RemovalReason.UNLOADED_TO_CHUNK) {
            SettlementPilotData.noteCarrier(this, "carrier_unloaded_cargo_retained");
        }
        if (this.economy != null) this.economy.unload();
        super.remove(reason);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean damaged = super.hurtServer(level, source, amount);
        if (damaged && amount > 0) SettlementLife.hurt(this, source);
        if (damaged && source.getEntity() instanceof HumanEntity attacker) {
            var data = HumanEconomy.existing(level);
            if (data != null) data.conflict(this.getUUID(), attacker.getUUID(), level.getGameTime());
            this.economy.cancelVisit();
        }
        return damaged;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isChild()) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            this.getLookControl().setLookAt(player, 30, 30);
            return InteractionResult.SUCCESS;
        }
        if (hand == InteractionHand.MAIN_HAND && !ItemUtils.shouldPass(player, hand)
                && player instanceof ServerPlayer customer && ResidentPrototype.talk(customer, this,
                    Component.translatable("dialog.reverie_dreams.settlement.human"))) {
            return InteractionResult.SUCCESS_SERVER;
        }
        return super.mobInteract(player, hand);
    }
}
