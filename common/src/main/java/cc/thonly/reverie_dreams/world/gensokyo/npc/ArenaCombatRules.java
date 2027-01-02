package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombatRules;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Stateless adapter. Current rounds and their scores are owned by the server's arena. */
public enum ArenaCombatRules implements DanmakuCombatRules {
    INSTANCE;

    @Override
    public Target target(ServerPlayer player, LivingEntity target) {
        if (target instanceof Player && ArenaProtection.isField(player.level())) return Target.DENY;
        if (!ArenaProtection.isArena(player.level()) || target.getType() != RDEntityTypes.NPC_PROTOTYPE_TARGET.get())
            return Target.DEFAULT;
        return target instanceof ArenaOpponent actor && (actor.decoy() || actor.inMatch()) ? Target.DENY : Target.ALLOW;
    }

    @Override
    public boolean allowPlayerHit(Player shooter, ServerPlayer target) {
        return !ArenaProtection.isField(target.level());
    }

    @Override
    public boolean showUnlockedHit(ServerPlayer player, LivingEntity victim) {
        return victim instanceof ArenaOpponent boss && !boss.decoy() && score(player) != null;
    }

    @Override
    public @Nullable SpellScore score(ServerPlayer player) {
        return ResidentPrototype.duelScore(player);
    }

    @Override
    public void damage(LivingEntity victim, DamageSource source, float health, float absorbed) {
        ResidentPrototype.recordCombatDamage(victim, source, health, absorbed);
    }

    @Override
    public void action(ServerPlayer player, Action action) {
        ResidentPrototype.recordCombatAction(player, switch (action) {
            case DASH -> ChallengeStats.Action.DASH;
            case PRECISE -> ChallengeStats.Action.PRECISE;
            case GRAZE -> ChallengeStats.Action.GRAZE;
            case BOMB -> ChallengeStats.Action.BOMB;
        });
    }
}
