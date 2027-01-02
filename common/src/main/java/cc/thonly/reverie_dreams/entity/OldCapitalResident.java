package cc.thonly.reverie_dreams.entity;

import net.minecraft.core.BlockPos;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A local Oni who strolls near a saved address and only retaliates in self-defence. */
public final class OldCapitalResident extends Oni {
    public static final int KIMONO_COUNT = 16;
    private static final EntityDataAccessor<Integer> KIMONO =
            SynchedEntityData.defineId(OldCapitalResident.class, EntityDataSerializers.INT);
    private BlockPos address;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIMONO, -1);
    }

    /** Existing residents and manually summoned ones have a stable UUID on both sides. */
    public int kimono() {
        int selected = getEntityData().get(KIMONO);
        return selected >= 0 && selected < KIMONO_COUNT ? selected : Math.floorMod(getUUID().hashCode(), KIMONO_COUNT);
    }

    public void setKimono(int variant) {
        getEntityData().set(KIMONO, Math.floorMod(variant, KIMONO_COUNT));
    }

    public OldCapitalResident(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        getInventory().setMainHand(ItemStack.EMPTY);
        setPersistenceRequired();
        this.xpReward = 0;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!super.hurtServer(level, source, amount)) return false;
        if (amount > 0) SettlementLife.hurt(this, source);
        return true;
    }

    @Override
    protected void registerOniTargets() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.9));
    }

    public boolean settled() { return address != null; }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer visitor && !ItemUtils.shouldPass(player, hand)
                && ResidentPrototype.talk(visitor, this, Component.translatable("dialog.reverie_dreams.settlement.oni")))
            return InteractionResult.SUCCESS_SERVER;
        return super.mobInteract(player, hand);
    }

    public void settleAt(BlockPos pos) {
        address = pos.immutable();
        setHomeTo(address, 16);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setKimono(input.getIntOr("Kimono", kimono()));
        input.read("CapitalHome", BlockPos.CODEC).ifPresent(this::settleAt);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Kimono", kimono());
        if (address != null) output.store("CapitalHome", BlockPos.CODEC, address);
    }
}
