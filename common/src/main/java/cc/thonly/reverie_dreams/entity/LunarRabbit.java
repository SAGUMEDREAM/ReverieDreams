package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.entity.variant.RabbitUnitLoadout;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarLife;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarPopulation;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarResident;
import cc.thonly.reverie_dreams.world.settlement.LunarRoutineGoal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** A moon rabbit with a post in the Lunar Capital. She stays around it, and only the watch takes up a fight. */
public final class LunarRabbit extends RabbitUnit implements LunarResident {
    public enum Duty {
        GUARD(3, "guard"), HONOUR_GUARD(2, "guard"), FARMER(9, "farmer"), VENDOR(3, "vendor"),
        SWEEPER(10, "sweeper"), STROLLER(14, "stroller"), POUNDER(2, "pounder"), HIDER(4, "hider");

        /** How far from her post she wanders, in blocks. */
        private final int range;
        private final String lines;

        Duty(int range, String lines) {
            this.range = range;
            this.lines = lines;
        }

        public static Duty of(String name) {
            for (var duty : values()) if (duty.key().equals(name)) return duty;
            return STROLLER;
        }

        public String key() { return this.name().toLowerCase(Locale.ROOT); }

        public boolean armed() { return this == GUARD || this == HONOUR_GUARD; }
    }

    private static final int LINES = 3;

    private static final EntityDataAccessor<Integer> OUTFIT =
            SynchedEntityData.defineId(LunarRabbit.class, EntityDataSerializers.INT);
    private final LunarLife life = new LunarLife(this);
    private Duty duty = Duty.STROLLER;
    private @Nullable BlockPos post;
    private boolean cityPost;

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                   EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        var result = super.finalizeSpawn(level, difficulty, reason, group);
        if (reason == EntitySpawnReason.SPAWN_ITEM_USE) {
            station(Duty.values()[getRandom().nextInt(Duty.values().length)], blockPosition(), getYRot());
            cityPost = false;
        }
        return result;
    }

    public LunarRabbit(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
        if (!level.isClientSide()) {
            this.setOutfit(getRandom().nextInt(4));
            this.dress();
        }
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OUTFIT, -1);
    }

    @Override public LunarLife life() { return life; }

    /** Negative means keep the soldier's native armour, headgear and weapon animations. */
    public int outfit() { return entityData.get(OUTFIT); }

    private void setOutfit(int style) {
        entityData.set(OUTFIT, duty.armed() ? -1 : (duty.ordinal() - 2) * 4 + Math.floorMod(style, 4));
    }

    @Override public void tick() {
        if (level() instanceof ServerLevel level && !isEvacuating()) life.tick(level);
        super.tick();
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (cityPost && isDeadOrDying()) LunarPopulation.vacated(this);
    }

    public Duty duty() { return this.duty; }

    public @Nullable BlockPos post() { return this.post; }

    /** Takes up a duty at a post, facing the given way. */
    public void station(Duty duty, BlockPos post, float yaw) {
        cityPost = true;
        this.duty = duty;
        this.keepNear(post);
        this.setOutfit(getRandom().nextInt(4));
        this.snapTo(post.getX() + .5, post.getY(), post.getZ() + .5, yaw, 0);
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
        this.dress();
    }

    private void keepNear(BlockPos post) {
        this.post = post.immutable();
        this.setHomeTo(this.post, this.duty.range);
    }

    private void dress() {
        this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        if (!this.duty.armed()) this.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        switch (this.duty) {
            case GUARD -> RabbitUnitLoadout.RIFLE.equip(this);
            case HONOUR_GUARD -> RabbitUnitLoadout.SWORD_SHIELD.equip(this);
            case FARMER -> this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_HOE));
            case VENDOR -> this.setItemSlot(EquipmentSlot.MAINHAND, RDCuisineItems.MOCHI.createStack());
            case SWEEPER -> this.setItemSlot(EquipmentSlot.MAINHAND, RDItems.MAGIC_BROOM.createStack());
            case POUNDER -> this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            case STROLLER, HIDER -> this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        this.updateAttackType();
    }

    @Override
    protected void registerUnitTargets() {
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.3) {
            @Override public boolean canUse() { return !LunarRabbit.this.duty.armed() && super.canUse(); }
        });
        this.goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
        this.goalSelector.addGoal(3, new LunarRoutineGoal(this));
        // The cry for help reaches everyone nearby; setTarget lets only the watch answer it.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target != null && duty != null && duty.armed() && (post == null || post.closerToCenterThan(target.position(), 24))
                && super.canAttack(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target == null || this.duty.armed()) super.setTarget(target);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isEvacuating()) return InteractionResult.PASS;
        return life.interact(player, hand, () -> Component.translatable(
                "entity.reverie_dreams.lunar_rabbit." + duty.lines + "." + getRandom().nextInt(LINES)));
    }

    @Override
    public void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        this.duty = Duty.of(view.getStringOr("Duty", ""));
        view.read("Post", BlockPos.CODEC).ifPresent(this::keepNear);
        setOutfit(view.getIntOr("LunarStyle", getUUID().hashCode()));
        cityPost = view.getBooleanOr("LunarCityPost", post != null);
        life.load(view);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putString("Duty", this.duty.key());
        if (!duty.armed()) view.putInt("LunarStyle", outfit() % 4);
        view.putBoolean("LunarCityPost", cityPost);
        life.save(view);
        if (this.post != null) view.store("Post", BlockPos.CODEC, this.post);
    }
}
