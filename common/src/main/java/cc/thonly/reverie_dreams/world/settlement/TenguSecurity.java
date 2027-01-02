package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.world.settlement.tengu.Newsroom;
import dev.architectury.event.EventResult;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Actual accepted damage is the only source of alarms. No chunk is requested to find an attacker. */
public final class TenguSecurity {
    /** Leave braking room inside the navigator's ten-block return leg. */
    public static final int DEFENSE_RADIUS = 8;
    private TenguSecurity() {}
    static TenguRelationsData data(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TenguRelationsData.TYPE); }
    static LivingEntity attacker(DamageSource source) {
        return source.getEntity() instanceof LivingEntity living ? living : null;
    }
    public static void hurt(Tengu victim, TenguResidentData.Resident resident, DamageSource source) {
        if (victim.isTame() || !(victim.level() instanceof ServerLevel level)) return;
        if (resident == null) return;
        var attacker = attacker(source);
        if (attacker == null || attacker == victim || attacker instanceof Tengu) return;
        if (attacker instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        var state = data(level);
        state.report(attacker.getUUID(), victim.blockPosition(), level.getGameTime());
        var player = attacker instanceof ServerPlayer p ? p
                : attacker instanceof TamableAnimal tame && tame.getOwner() instanceof ServerPlayer p ? p : null;
        if (player != null) {
            state.report(player.getUUID(), victim.blockPosition(), level.getGameTime());
            if (state.hurt(player.getUUID(), level.getGameTime(), !victim.isAlive()))
                feedback(player, "standing", state.standing(player.getUUID()).value());
        }
        victim.settlementTradeSession().close();
    }
    public static boolean refuses(Tengu tengu, ServerPlayer player) {
        if (tengu.isTame() || TenguResidents.resident(tengu) == null || !(tengu.level() instanceof ServerLevel level)) return false;
        var state = level.getDataStorage().get(TenguRelationsData.TYPE);
        return state != null && (state.refuses(player.getUUID()) || state.active(player.getUUID(), level.getGameTime()));
    }
    /** Distrust closes retail, but peaceful visitors can still complete help requests to recover. */
    public static boolean canTalk(Tengu tengu, ServerPlayer player) {
        if (!(tengu.level() instanceof ServerLevel level)) return false;
        var state = level.getDataStorage().get(TenguRelationsData.TYPE);
        return state == null || !state.active(player.getUUID(), level.getGameTime());
    }
    public static void helped(ServerPlayer player) {
        var state = data(player.level());
        if (!state.active(player.getUUID(), player.level().getGameTime())
                && state.helped(player.getUUID(), Math.floorDiv(player.level().getOverworldClockTime(), 24000)))
            feedback(player, "standing", state.standing(player.getUUID()).value());
    }
    public static EventResult killed(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) return EventResult.pass();
        if (victim instanceof Enemy && source.getEntity() instanceof ServerPlayer
                && level.getDataStorage().get(TenguResidentData.TYPE) != null)
            Newsroom.record(level, victim.blockPosition(),
                    Newsroom.Event.BATTLE, 1);
        var state = level.getDataStorage().get(TenguRelationsData.TYPE);
        if (state == null) return EventResult.pass();
        // Reward only resolving a live, previously reported non-player threat, never friendly kills.
        if (!(victim instanceof Player) && !(victim instanceof Tengu) && !(victim instanceof TamableAnimal tame && tame.isTame())
                && state.active(victim.getUUID(), level.getGameTime()) && source.getEntity() instanceof ServerPlayer player
                && state.alerts().get(victim.getUUID()).origin().distSqr(victim.blockPosition()) <= 32 * 32) {
            helped(player);
        }
        state.clear(victim.getUUID());
        return EventResult.pass();
    }
    static boolean threatening(Tengu tengu, LivingEntity target, TenguRelationsData.Alert alert) {
        if (target == null || !target.isAlive() || target.level() != tengu.level() || target instanceof Tengu
                || target instanceof Player p && (p.isCreative() || p.isSpectator()) || tengu.isAlliedTo(target)) return false;
        var resident = TenguResidents.resident(tengu);
        return resident != null && withinDefense(resident.slot().post(), tengu.blockPosition(), target.blockPosition(), alert.origin());
    }
    public static boolean withinDefense(BlockPos post, BlockPos guard, BlockPos target, BlockPos incident) {
        return post.distSqr(guard) <= DEFENSE_RADIUS * DEFENSE_RADIUS
                && post.distSqr(target) <= DEFENSE_RADIUS * DEFENSE_RADIUS && post.distSqr(incident) <= 24 * 24;
    }
    static void tick(Tengu tengu, TenguResidentData.Resident resident) {
        if (!(tengu.level() instanceof ServerLevel level) || level.getGameTime() % 20 != 0) return;
        if (resident.slot().role() != TenguResidentData.Role.GUARD && tengu.getTarget() != null) {
            tengu.setTarget(null); tengu.getNavigation().stop();
        }
        if (nearbyAlert(tengu)) {
            SettlementBed.wake(tengu, level);
            tengu.settlementTradeSession().close();
        }
    }
    public static boolean nearbyAlert(Tengu tengu) {
        if (!(tengu.level() instanceof ServerLevel level)) return false;
        var state = level.getDataStorage().get(TenguRelationsData.TYPE);
        return state != null && state.alerts().entrySet().stream().anyMatch(e -> state.active(e.getKey(), level.getGameTime())
                && e.getValue().origin().distSqr(tengu.blockPosition()) <= 16 * 16
                && level.getEntity(e.getKey()) instanceof LivingEntity living && living.isAlive()
                && living.blockPosition().distSqr(e.getValue().origin()) <= 24 * 24);
    }
    static void feedback(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("reverie_dreams.tengu." + key, args), true);
    }
}
