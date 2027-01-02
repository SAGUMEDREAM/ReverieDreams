package cc.thonly.reverie_dreams.entity.villager;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.proxy.SafeClientAccess;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import com.google.common.collect.ImmutableList;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.illager.Illusioner;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;

@SuppressWarnings("resource")
@Slf4j
@Getter
public abstract class AbstractSeller extends WanderingTrader {
    private static final EntityDataAccessor<VillagerData> DATA_VILLAGER_DATA = SynchedEntityData.defineId(AbstractSeller.class, EntityDataSerializers.VILLAGER_DATA);
    private static final ImmutableList<MemoryModuleType<?>> MEMORY_MODULES = ImmutableList.of(MemoryModuleType.DOORS_TO_CLOSE);
    public static final int MAX_LEVEL = 5;
    public static final int[] EXPS = {50, 100, 150, 200, 250};
    @Setter
    @Getter
    private @Nullable VillagerData villagerDataCache = null;
    protected VillagerData prev;
    private @Nullable CompoundTag originalVillager;
    protected final Set<SellerGui> sessions = new HashSet<>();
    protected SellInfo sellInfo = new SellInfo();
    protected int level = 0;
    protected int exp = 0;

    public AbstractSeller(EntityType<? extends WanderingTrader> entityType, Level world) {
        super(entityType, world);
        this.getNavigation().setCanOpenDoors(true);
        this.getNavigation().setCanFloat(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VILLAGER_DATA, Villager.createDefaultVillagerData());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
//        this.goalSelector.add(0, new HoldInHandsGoal<WanderingTraderEntity>(this, PotionContentsComponent.createStack(Items.POTION, Potions.INVISIBILITY), SoundEvents.ENTITY_WANDERING_TRADER_DISAPPEARED, wanderingTrader -> this.getWorld().isNight() && !wanderingTrader.isInvisible()));
//        this.goalSelector.add(0, new HoldInHandsGoal<WanderingTraderEntity>(this, new ItemStack(Items.MILK_BUCKET), SoundEvents.ENTITY_WANDERING_TRADER_REAPPEARED, wanderingTrader -> this.getWorld().isDay() && wanderingTrader.isInvisible()));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Zombie>(this, Zombie.class, 8.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Evoker>(this, Evoker.class, 12.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Vindicator>(this, Vindicator.class, 8.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Vex>(this, Vex.class, 8.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Pillager>(this, Pillager.class, 15.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Illusioner>(this, Illusioner.class, 12.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new AvoidEntityGoal<Zoglin>(this, Zoglin.class, 10.0f, 0.5, 0.5));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.5));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(2, new WanderToPositionGoal(this, 2.0, 0.35));
        this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.35));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.35));
        this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0f, 1.0f));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0f));
    }

    @Deprecated
    public void setVillagerData(VillagerData p_479728_) {
        VillagerData villagerdata = this.getVillagerData();
        if (!villagerdata.profession().equals(p_479728_.profession())) {
            this.offers = null;
        }

        this.entityData.set(DATA_VILLAGER_DATA, p_479728_);
    }

    @Deprecated
    public VillagerData getVillagerData() {
        return this.entityData.get(DATA_VILLAGER_DATA);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level > MAX_LEVEL) {
            this.level = MAX_LEVEL;
        }
    }

    public void trade(IngredientStack wrapper) {
        this.exp += ReverieDreams.RD.nextInt(9, 25);
        this.makeSound(SoundEvents.EXPERIENCE_ORB_PICKUP);
        this.sellInfo.sell(this.getVillagerSeed(), wrapper);
        this.tryLevelUp();
    }

    public void tryLevelUp() {
        while (this.level < MAX_LEVEL && this.exp >= EXPS[this.level]) {
            this.exp -= EXPS[this.level];
            this.level++;

            this.makeSound(SoundEvents.PLAYER_LEVELUP);
        }

        if (this.level >= MAX_LEVEL) {
            this.level = MAX_LEVEL;
            this.exp = Math.min(this.exp, EXPS[MAX_LEVEL - 1]);
        }
    }

    public @Nullable VillagerData tryGetModifyVillagerData() {
        if (this.villagerDataCache != null) {
            return this.villagerDataCache;
        }
        try {
            MinecraftServer server = ReverieDreams.getServer();
            if (server != null) {
                VillagerData modifyVillagerData = this.getModifyVillagerData(server.registryAccess());
                this.villagerDataCache = modifyVillagerData;
                return modifyVillagerData;
            }

            SafeClientAccess safeClientAccess = SafeClientAccess.safeClientAccess();
            Player clientPlayer = safeClientAccess.getClientPlayer();
            if (clientPlayer != null) {
                RegistryAccess registryAccess = clientPlayer.registryAccess();
                VillagerData modifyVillagerData = this.getModifyVillagerData(registryAccess);
                this.villagerDataCache = modifyVillagerData;
                return modifyVillagerData;
            }
        } catch (Exception e) {
            log.error("Error: ", e);
        }
        return null;
    }

    public abstract VillagerData getModifyVillagerData(RegistryAccess registryManager);

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        Level baseWorld = player.level();
        ItemStack stack = player.getItemInHand(hand);
        if (ItemUtils.shouldPass(player, hand)) {
            return InteractionResult.PASS;
        }
        if (baseWorld instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            if (stack.getItem() instanceof ShovelItem && player.isShiftKeyDown() && this.canReset()) {
                if (!this.cancel()) return InteractionResult.FAIL;
                stack.hurtAndBreak(1, player, hand);
                player.swing(hand);
                return InteractionResult.SUCCESS_SERVER;
            }
            if (!this.sessions.isEmpty()) return InteractionResult.FAIL;
            this.lookAt(EntityAnchorArgument.Anchor.EYES, player.position().add(0, 1, 0));
            this.getNavigation().stop();

            SellerGui sellerGui = new SellerGui(serverPlayer, this);
            sellerGui.open();
            player.swing(hand);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    public static AttributeSupplier.Builder createLivingAttributes() {
        return Mob.createMobAttributes();
    }

    @Override
    public void aiStep() {
        super.aiStep();
    }

    private static boolean available(Mob mob) {
        return mob.isAlive() && !mob.isBaby() && !mob.isSleeping() && !mob.isVehicle()
                && !mob.isPassenger() && !mob.isLeashed();
    }

    public static InteractionResult convert(Villager villager, Player player, InteractionHand hand, ItemStack cost,
                                            BiFunction<VillagerData, Level, AbstractSeller> factory) {
        if (villager.getType() != EntityType.VILLAGER || !available(villager) || villager.isTrading()
                || player.level() != villager.level() || player.isSpectator() || cost.isEmpty()) return InteractionResult.FAIL;
        if (!(villager.level() instanceof ServerLevel world)) return InteractionResult.SUCCESS;

        // Preserve vanilla data, including the UUID, gossip, offers, experience and inventory.
        var problems = new ProblemReporter.Collector(villager.problemPath());
        var output = TagValueOutput.createWithContext(problems, world.registryAccess());
        villager.saveWithoutId(output);
        if (!problems.isEmpty()) {
            log.error("Cannot preserve villager {}: {}", villager.getUUID(), problems.getReport());
            return InteractionResult.FAIL;
        }
        AbstractSeller seller = factory.apply(villager.getVillagerData(), world);
        seller.originalVillager = output.buildResult();
        copyState(villager, seller);
        if (!world.addFreshEntity(seller)) return InteractionResult.FAIL;
        villager.discard();
        cost.consume(1, player);
        world.playSound(null, seller.blockPosition(), SoundEvents.ANVIL_FALL, SoundSource.PLAYERS);
        player.swing(hand);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void copyState(Mob from, Mob to) {
        to.copyPosition(from);
        to.setCustomName(from.getCustomName());
        to.setCustomNameVisible(from.isCustomNameVisible());
        to.setHealth(Math.min(from.getHealth(), to.getMaxHealth()));
        to.setNoAi(from.isNoAi());
        to.setSilent(from.isSilent());
        to.setInvulnerable(from.isInvulnerable());
        if (from.isPersistenceRequired()) to.setPersistenceRequired();
    }

    public boolean cancel() {
        if (!(level() instanceof ServerLevel world) || !available(this) || isTrading() || !sessions.isEmpty()
                || !canReset() || prev == null) return false;
        Villager villager = new Villager(EntityType.VILLAGER, world);
        if (originalVillager == null) {
            // Before snapshots were introduced, only type, profession and level were saved.
            villager.setVillagerData(prev);
        } else {
            var problems = new ProblemReporter.Collector(problemPath());
            villager.load(TagValueInput.create(problems, world.registryAccess(), originalVillager));
            if (!problems.isEmpty()) {
                log.error("Cannot restore original villager for seller {}: {}", getUUID(), problems.getReport());
                return false;
            }
        }
        copyState(this, villager);
        if (!world.addFreshEntity(villager)) return false;
        this.makeSound(SoundEvents.BOOK_PAGE_TURN);
        this.discard();
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        this.prev = view.read("PrevVillagerData", VillagerData.CODEC).orElse(null);
        this.originalVillager = view.read("OriginalVillager", CompoundTag.CODEC).orElse(null);
        this.level = Math.clamp(view.getIntOr("Level", 0), 0, MAX_LEVEL);
        this.exp = Math.clamp(view.getIntOr("SellerExp", 0), 0, EXPS[MAX_LEVEL - 1]);
        this.sellInfo = view.read("SellInfoData", SellInfo.CODEC).orElseGet(SellInfo::new);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.storeNullable("PrevVillagerData", VillagerData.CODEC, this.prev);
        view.storeNullable("OriginalVillager", CompoundTag.CODEC, this.originalVillager);
        view.putInt("Level", this.level);
        view.putInt("SellerExp", this.exp);
        view.storeNullable("SellInfoData", SellInfo.CODEC, this.sellInfo);
    }

    public abstract List<MerchantOffer> getVillagerOffers();

    public long getVillagerSeed() {
        UUID uuid = this.getUUID();
        Level world = this.level();
        long day = world.getGameTime() / 24000L;
        long mostSigBits = uuid.getMostSignificantBits();
        long leastSigBits = uuid.getLeastSignificantBits();
        return mostSigBits + leastSigBits + day;
    }

    public abstract boolean canReset();
}
