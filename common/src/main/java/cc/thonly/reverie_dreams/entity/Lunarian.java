package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.npc.KeepInventoryTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarLife;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarPopulation;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarResident;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarWatch;
import cc.thonly.reverie_dreams.world.settlement.LunarRoutineGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** Civic residents have their own occupations and never inherit the army's targeting or equipment. */
public final class Lunarian extends BaseNPCLikeEntity implements LunarResident {
    public enum Profession {
        CITIZEN, ARCHIVIST, PHYSICIAN, ENGINEER, ASTRONOMER, OFFICIAL;

        public String key() { return name().toLowerCase(Locale.ROOT); }

        public static Profession of(String key) {
            for (var job : values()) if (job.key().equals(key)) return job;
            return CITIZEN;
        }

        ItemStack tool() {
            return switch (this) {
                case CITIZEN -> ItemStack.EMPTY;
                case ARCHIVIST -> new ItemStack(Items.BOOK);
                case PHYSICIAN -> new ItemStack(Items.GLASS_BOTTLE);
                case ENGINEER -> new ItemStack(Items.COPPER_INGOT);
                case ASTRONOMER -> new ItemStack(Items.SPYGLASS);
                case OFFICIAL -> new ItemStack(Items.WRITABLE_BOOK);
            };
        }
    }

    private static final EntityDataAccessor<Integer> OUTFIT =
            SynchedEntityData.defineId(Lunarian.class, EntityDataSerializers.INT);
    private final LunarLife life = new LunarLife(this);
    private @Nullable BlockPos post;
    private Profession profession = Profession.CITIZEN;
    private boolean cityPost;

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                   EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        var result = super.finalizeSpawn(level, difficulty, reason, group);
        if (reason == EntitySpawnReason.SPAWN_ITEM_USE) {
            station(Profession.values()[getRandom().nextInt(Profession.values().length)], blockPosition(),
                    getRandom().nextInt(4), getYRot());
            cityPost = false;
        }
        return result;
    }

    public Lunarian(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level, MobSkinTypes.HUMAN_01);
        setPersistenceRequired();
        xpReward = 0;
        if (!level.isClientSide()) setOutfit(getRandom().nextInt(4));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OUTFIT, 0);
    }

    @Override public LunarLife life() { return life; }
    @Override public @Nullable BlockPos post() { return post; }
    public Profession profession() { return profession; }
    public int outfit() { return entityData.get(OUTFIT); }

    private void setOutfit(int style) {
        entityData.set(OUTFIT, profession.ordinal() * 4 + Math.floorMod(style, 4));
    }

    public void station(Profession job, BlockPos pos, int style, float yaw) {
        cityPost = true;
        profession = job;
        post = pos.immutable();
        setHomeTo(post, job == Profession.CITIZEN ? 12 : 6);
        setOutfit(style);
        snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setItemSlot(EquipmentSlot.MAINHAND, job.tool());
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.35));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(3, new LunarRoutineGoal(this));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, .8));
    }

    @Override public void tick() {
        if (level() instanceof ServerLevel level) life.tick(level);
        super.tick();
    }

    @Override public void setTarget(@Nullable LivingEntity target) { super.setTarget(null); }
    @Override public boolean canAttack(LivingEntity target) { return false; }
    @Override public Boolean canPickItem() { return false; }
    @Override public KeepInventoryTypes getKeepInventoryType() { return KeepInventoryTypes.NOT_DROP_ANY; }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!super.hurtServer(level, source, amount)) return false;
        if (amount > 0) LunarWatch.report(this, source);
        return true;
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (cityPost && isDeadOrDying()) LunarPopulation.vacated(this);
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return life.interact(player, hand, () -> Component.translatable(
                "entity.reverie_dreams.lunarian." + profession.key() + "." + getRandom().nextInt(3)));
    }

    @Override public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        profession = Profession.of(input.getStringOr("Profession", ""));
        input.read("Post", BlockPos.CODEC).ifPresent(p -> {
            post = p;
            setHomeTo(post, profession == Profession.CITIZEN ? 12 : 6);
        });
        setOutfit(input.getIntOr("LunarStyle", getUUID().hashCode()));
        if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, profession.tool());
        cityPost = input.getBooleanOr("LunarCityPost", false);
        life.load(input);
    }

    @Override public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("Profession", profession.key());
        output.putInt("LunarStyle", outfit() % 4);
        if (post != null) output.store("Post", BlockPos.CODEC, post);
        output.putBoolean("LunarCityPost", cityPost);
        life.save(output);
    }
}
