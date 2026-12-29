package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.world.settlement.LunarRoutineGoal;
import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/** Time follows the overworld clock even under the stationary lunar sky. */
public final class LunarLife {
    public enum Shift { WORK, LEISURE, REST }

    private final Mob resident;
    private final SettlementTradeSession session = new SettlementTradeSession();
    private final LunarMarket market = new LunarMarket();
    private long alarmUntil;
    private long listeningUntil;
    private long sharedPeach = Long.MIN_VALUE;
    private @Nullable LivingEntity danger;

    public <T extends Mob & LunarResident> LunarLife(T resident) { this.resident = resident; }

    public SettlementTradeSession session() { return session; }
    public LunarMarket market() { return market; }
    public LunarMarket.@Nullable Stall stall() { return LunarMarket.stall(resident); }
    public long day() { return Math.floorDiv(((ServerLevel) resident.level()).getOverworldClockTime(), 24000L); }

    static Shift shift(long time, boolean sentry) {
        int hour = Math.floorMod(time, 24000);
        if (sentry) return Shift.WORK;
        if (hour >= 14000 || hour < 500) return Shift.REST;
        return hour < 11000 ? Shift.WORK : Shift.LEISURE;
    }

    public Shift shift() {
        return shift(((ServerLevel) resident.level()).getOverworldClockTime(),
                resident instanceof LunarRabbit rabbit && rabbit.duty().armed());
    }

    void alarm(LivingEntity culprit, long now) {
        danger = culprit;
        alarmUntil = now + 200;
        listeningUntil = 0;
        session.close();
    }

    public boolean listening() { return session.isActive() || resident.level().getGameTime() < listeningUntil; }
    public boolean alarmed() { return resident.level().getGameTime() < alarmUntil; }
    public @Nullable LivingEntity danger() { return alarmed() ? danger : null; }

    public void tick(ServerLevel level) {
        if (danger != null && (!alarmed() || !danger.isAlive() || danger.level() != level)) danger = null;
        if (resident.isSleeping()) LunarRoutineGoal.checkSleep(resident, level, this);
        session.tick(resident);
    }

    public SettlementTradeSession.Status status(ServerPlayer player) {
        if (!(resident.level() instanceof ServerLevel level) || !level.getServer().isSameThread()
                || !player.isAlive() || player.isSpectator() || player.level() != level || !resident.isAlive()
                || resident.distanceToSqr(player) > 36 || resident.isSleeping() || resident.isOnFire()
                || resident.hurtTime > 0 || resident.getTarget() != null || alarmed() || stall() == null
                || shift() != Shift.WORK) return SettlementTradeSession.Status.CLOSED;
        var post = ((LunarResident) resident).post();
        return post != null && !post.closerToCenterThan(resident.position(), 7)
                ? SettlementTradeSession.Status.AWAY : SettlementTradeSession.Status.OPEN;
    }

    public InteractionResult interact(Player player, InteractionHand hand, Supplier<Component> greeting) {
        if (hand != InteractionHand.MAIN_HAND || !resident.isAlive() || player.isSpectator()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer listener)) return InteractionResult.SUCCESS;
        if (resident.isSleeping() || resident.getTarget() != null || alarmed()) return InteractionResult.SUCCESS;
        resident.getNavigation().stop();
        resident.getLookControl().setLookAt(player, 30, 30);
        listeningUntil = resident.level().getGameTime() + 50;
        if (resident instanceof LunarRabbit rabbit && rabbit.duty() == LunarRabbit.Duty.HIDER
                && player.getMainHandItem().is(RDIngredientItems.PEACH.asItem())) {
            if (day() > sharedPeach) {
                player.getMainHandItem().consume(1, player);
                sharedPeach = day();
            }
            int hint = Math.floorMod(sharedPeach + rabbit.getUUID().hashCode(), 3);
            NPCSpeech.sayTo(resident, listener, Component.translatable("entity.reverie_dreams.lunar_rabbit.secret." + hint));
        } else {
            var line = greeting.get();
            if (player.isShiftKeyDown() || !cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype.talk(listener, resident, line))
                NPCSpeech.sayTo(resident, listener, line);
        }
        return InteractionResult.SUCCESS;
    }

    public void load(ValueInput input) {
        market.load(input);
        sharedPeach = input.getLongOr("PeachDay", Long.MIN_VALUE);
    }

    public void save(ValueOutput output) {
        market.save(output);
        if (sharedPeach != Long.MIN_VALUE) output.putLong("PeachDay", sharedPeach);
    }
}
