package cc.thonly.reverie_dreams.data.danmaku;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Optional server combat policies. The engine always checks visibility, life and range before lock-on. */
public interface DanmakuCombatRules {
    DanmakuCombatRules DEFAULT = new DanmakuCombatRules() {};

    enum Target { DEFAULT, ALLOW, DENY }
    enum Action { DASH, PRECISE, GRAZE, BOMB }

    default Target target(ServerPlayer player, LivingEntity target) { return Target.DEFAULT; }
    default boolean allowPlayerHit(Player shooter, ServerPlayer target) { return true; }
    default boolean showUnlockedHit(ServerPlayer player, LivingEntity victim) { return false; }
    default @Nullable SpellScore score(ServerPlayer player) { return null; }
    default void damage(LivingEntity victim, DamageSource source, float health, float absorbed) {}
    default void action(ServerPlayer player, Action action) {}
}
