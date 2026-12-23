package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.entity.variant.RabbitUnitLoadout;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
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
public final class LunarRabbit extends RabbitUnit {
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

    private Duty duty = Duty.STROLLER;
    private @Nullable BlockPos post;

    public LunarRabbit(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
        if (!level.isClientSide()) this.dress();
    }

    public Duty duty() { return this.duty; }

    public @Nullable BlockPos post() { return this.post; }

    /** Takes up a duty at a post, facing the given way. */
    public void station(Duty duty, BlockPos post, float yaw) {
        this.duty = duty;
        this.keepNear(post);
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
        // The cry for help reaches everyone nearby; setTarget lets only the watch answer it.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target == null || this.duty.armed()) super.setTarget(target);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || this.isEvacuating()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer listener && this.getTarget() == null) {
            this.getNavigation().stop();
            this.getLookControl().setLookAt(player, 30, 30);
            NPCSpeech.sayTo(this, listener, Component.translatable(
                    "entity.reverie_dreams.lunar_rabbit." + this.duty.lines + "." + this.getRandom().nextInt(LINES)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        this.duty = Duty.of(view.getStringOr("Duty", ""));
        view.read("Post", BlockPos.CODEC).ifPresent(this::keepNear);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putString("Duty", this.duty.key());
        if (this.post != null) view.store("Post", BlockPos.CODEC, this.post);
    }
}
