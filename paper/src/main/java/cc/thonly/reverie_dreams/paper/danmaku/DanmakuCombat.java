package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.data.danmaku.CombatAttempt;
import cc.thonly.reverie_dreams.data.danmaku.CombatAttempt.Direction;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuResources;
import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.specialitems2.SpecialItemsExpansion;
import cc.thonly.reverie_dreams.paper.wardrobe.CombatCharm;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A lock belongs to a connected player. Projectile contacts are processed before the next dash impulse. */
public final class DanmakuCombat implements Listener {
    public record Status(UUID selected, int blocked, int cooldown, int spirit, int grazes, int precise,
                         int hits, int bombs, int points, int remaining, int flight) {}

    private static final class Session {
        final CombatAttempt attempt = new CombatAttempt();
        LivingEntity target;
        Vector dash;
        BossBar bar;
        int blocked, search, change, nextHit, nextHurt, nextHud;

        void show(Player player, int tick) {
            if (target == null) return;
            var score = attempt.score();
            var title = Component.text(blocked == 0 ? "" : "遮挡  ", NamedTextColor.RED)
                    .append(target.name().color(NamedTextColor.WHITE))
                    .append(Component.text("  灵力 " + attempt.spirit() + "  擦弹 " + attempt.grazes()
                            + "  冲刺 " + (attempt.cooldown(tick) == 0 ? "就绪" : attempt.cooldown(tick) + "t")
                            + (cape(player) == CombatCharm.RIBBON ? "  飞行 " + attempt.flight() + "t" : "")
                            + "  " + score.points(false) + " 分", NamedTextColor.AQUA));
            var color = blocked > 0 ? BossBar.Color.RED : BossBar.Color.BLUE;
            if (bar == null) {
                bar = BossBar.bossBar(title, attempt.spirit() / 100f, color, BossBar.Overlay.PROGRESS);
                player.showBossBar(bar);
            } else {
                bar.name(title).progress(attempt.spirit() / 100f).color(color);
            }
            nextHud = tick + 4;
        }

        void end(Player player) {
            if (bar != null) player.hideBossBar(bar);
            bar = null;
            target = null;
            blocked = 0;
            attempt.end();
            stop(player);
        }

        void stop(Player player) {
            attempt.stop();
            if (dash == null) return;
            dash = null;
            horizontal(player, new Vector());
        }
    }

    private final DanmakuService service;
    private final CombatLoadout items = new CombatLoadout();
    private final Map<UUID, Session> sessions = new HashMap<>();

    DanmakuCombat(DanmakuService service) {
        this.service = service;
    }

    private static CombatCharm cape(Player player) {
        return ReverieDreamsPlugin.getMod().getWardrobe().activeCape(player);
    }

    public boolean armed(Player player) { return items.armed(player); }

    public Status status(Player player) {
        var state = sessions.get(player.getUniqueId());
        if (state == null) return new Status(null, 0, 0, 100, 0, 0, 0, 0, 0, 0, 60);
        var a = state.attempt;
        var score = a.score();
        return new Status(state.target == null ? null : state.target.getUniqueId(), state.blocked,
                a.cooldown(Bukkit.getCurrentTick()), a.spirit(), a.grazes(), score == null ? 0 : score.preciseCount(),
                score == null ? 0 : score.hits(), score == null ? 0 : score.bombs(),
                score == null ? 0 : score.points(false), a.remaining(), a.flight());
    }

    public boolean hasSelection(Player player) {
        var state = sessions.get(player.getUniqueId());
        return state != null && state.target != null;
    }

    private boolean valid(Player player, Session state) {
        return state != null && state.target != null && armed(player) && TrajectoryAim.eligible(service, player, state.target);
    }

    public LivingEntity target(Player player) {
        var state = sessions.get(player.getUniqueId());
        return state != null && state.blocked == 0 && valid(player, state) ? state.target : null;
    }

    /** Knife and instrument volleys use Aim.from: no automatic assistance or lead. */
    public Location directAim(Player player) {
        var eye = player.getEyeLocation();
        var target = target(player);
        if (target != null) {
            var delta = target.getBoundingBox().getCenter().subtract(eye.toVector());
            if (delta.lengthSquared() > 1e-8) eye.setDirection(delta);
        }
        return eye;
    }

    public boolean toggle(Player player) {
        if (!armed(player)) return false;
        int now = Bukkit.getCurrentTick();
        var state = sessions.computeIfAbsent(player.getUniqueId(), ignored -> new Session());
        if (state.target != null) {
            if (now < state.change) return false;
            state.change = now + 1;
            var other = TrajectoryAim.pick(service, player, TrajectoryAim.Search.SWITCH);
            if (other == null || other == state.target) {
                state.end(player);
                return true;
            }
            state.target = other;
            state.blocked = 0;
        } else {
            if (now < state.search) return false;
            state.search = now + 4;
            state.target = TrajectoryAim.pick(service, player, TrajectoryAim.Search.LOCK);
            if (state.target == null) {
                hint(player, "未锁定目标，请对准视野内的敌人");
                return false;
            }
            state.attempt.begin();
        }
        state.show(player, now);
        return true;
    }

    public void unlock(Player player) {
        var state = sessions.get(player.getUniqueId());
        if (state != null) state.end(player);
    }

    public boolean bomb(Player player) {
        return target(player) != null && SpecialItemsExpansion.service().bombs().quickRelease(player);
    }

    public void usedBomb(Player player) {
        var state = sessions.get(player.getUniqueId());
        if (valid(player, state)) state.attempt.score().bomb();
    }

    public boolean dash(Player player, Direction input) {
        var state = sessions.get(player.getUniqueId());
        if (target(player) == null || !mobile(player) || !player.isOnGround() && state.attempt.airSpent(cape(player) == CombatCharm.TENGU))
            return false;
        int now = Bukkit.getCurrentTick();
        if (!state.attempt.offer(input, now)) return false;
        beginDash(player, state, now);
        return true;
    }

    private static boolean mobile(Player player) {
        return !player.isInsideVehicle() && !player.isFlying() && !player.isGliding() && !player.isSwimming()
                && !player.isClimbing() && !player.isSleeping();
    }

    private void beginDash(Player player, Session state, int now) {
        var input = state.attempt.poll(now, player.isOnGround(), state.blocked == 0 && mobile(player),
                cape(player) == CombatCharm.TENGU);
        if (input == null) return;
        state.dash = direction(input, player.getYaw());
        state.show(player, now);
    }

    static Vector direction(Direction input, float yaw) {
        return new Vector(-input.right(), 0, input.forward()).normalize().rotateAroundY(-Math.toRadians(yaw));
    }

    private static void horizontal(Player player, Vector motion) {
        player.setVelocity(motion.clone().setY(player.getVelocity().getY()));
    }

    static void hint(Player player, String message) {
        player.sendActionBar(Component.text(message, NamedTextColor.GOLD));
    }

    void graze(Player player) {
        if (target(player) == null) return;
        var state = sessions.get(player.getUniqueId());
        boolean bell = cape(player) == CombatCharm.BELL;
        if (state.attempt.graze(bell)) hint(player, "精准冲刺  +" + (bell ? 15 : 10));
    }

    public AABB hitbox(Player player) {
        var body = ((CraftPlayer) player).getHandle().getBoundingBox();
        if (!player.isSneaking() || target(player) == null) return body;
        return AABB.ofSize(body.getCenter(), .24, .24, .24);
    }

    boolean canHit(Player player, Location start, Vector delta, double radius) {
        if (!player.isSneaking()) return true;
        var box = hitbox(player);
        if (box == ((CraftPlayer) player).getHandle().getBoundingBox()) return true;
        var from = new Vec3(start.getX(), start.getY(), start.getZ());
        var bounds = box.inflate(radius);
        return bounds.contains(from) || bounds.clip(from, from.add(delta.getX(), delta.getY(), delta.getZ())).isPresent();
    }

    @SuppressWarnings({"deprecation", "removal"})
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void damage(EntityDamageEvent event) {
        if (sessions.isEmpty()) return;
        var absorption = EntityDamageEvent.DamageModifier.ABSORPTION;
        double lost = Math.max(0, event.getFinalDamage());
        if (event.isApplicable(absorption)) lost += Math.max(0, -event.getDamage(absorption));
        if (!(lost > 0) || !Double.isFinite(lost)) return;
        int now = Bukkit.getCurrentTick();
        if (event.getEntity() instanceof Player player) {
            var state = sessions.get(player.getUniqueId());
            if (valid(player, state)) {
                state.attempt.score().hit();
                if (now >= state.nextHurt) {
                    state.nextHurt = now + 3;
                    player.sendActionBar(Component.text("受击  " + state.attempt.score().hits(), NamedTextColor.RED));
                }
            }
        }
        if (event.getDamageSource().getCausingEntity() instanceof Player player) {
            var state = sessions.get(player.getUniqueId());
            if (state == null || state.target == null || state.blocked > 0 || now < state.nextHit
                    || !armed(player) || state.target != DanmakuService.canonical(event.getEntity())) return;
            state.nextHit = now + 2;
            boolean heavy = lost >= 4;
            player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS,
                    heavy ? .46f : .25f, heavy ? .95f : 1.65f);
            if (heavy) player.spawnParticle(Particle.ELECTRIC_SPARK,
                    state.target.getBoundingBox().getCenter().toLocation(player.getWorld()), 7, .15, .15, .15, .12);
        }
    }

    private static void tickResources(Player player, Session state) {
        var body = ((CraftPlayer) player).getHandle();
        var input = player.getCurrentInput();
        boolean allowed = state.target != null && state.blocked == 0 && cape(player) == CombatCharm.RIBBON
                && state.dash == null && mobile(player) && !body.noPhysics
                && !body.isInWater() && !body.isInLava() && !player.isOnGround();
        boolean landed = player.isOnGround() && state.attempt.flight() < DanmakuResources.FLIGHT_TICKS && mobile(player)
                && !body.level().noBlockCollision(body, body.getBoundingBox().move(0, -.05, 0));
        if (state.attempt.tick(landed, allowed, input.isJump())) {
            int forward = Boolean.compare(input.isForward(), input.isBackward());
            int right = Boolean.compare(input.isRight(), input.isLeft());
            var velocity = forward == 0 && right == 0 ? new Vector()
                    : direction(new Direction(forward, right), player.getYaw()).multiply(input.isSneak() ? .10 : .23);
            player.setVelocity(velocity.setY(input.isSneak() ? -.08 : .12));
        }
    }

    void tick() {
        int now = Bukkit.getCurrentTick();
        sessions.entrySet().removeIf(entry -> {
            var player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) return true;
            var state = entry.getValue();
            var attempt = state.attempt;
            if (player.isOnGround()) attempt.landed();
            if (state.target != null) {
                if (!valid(player, state)) state.end(player);
                else {
                    int previous = state.blocked;
                    state.blocked = player.hasLineOfSight(state.target) ? 0 : state.blocked + 1;
                    if (state.blocked >= 10) state.end(player);
                    else if ((previous == 0) != (state.blocked == 0)) state.show(player, now);
                }
            }
            if (state.target != null) beginDash(player, state, now);
            if (state.dash != null) {
                if (attempt.remaining() == 0 || !mobile(player) || state.blocked > 0) state.stop(player);
                else horizontal(player, state.dash.clone().multiply(attempt.impulse()));
            }
            tickResources(player, state);
            if (state.target != null && now >= state.nextHud) state.show(player, now);
            return attempt.restored(now) && now >= state.search && now >= state.nextHit && now >= state.nextHurt;
        });
    }

    void quit(Player player) {
        var state = sessions.remove(player.getUniqueId());
        if (state != null) state.end(player);
    }

    void clear() {
        for (var player : Bukkit.getOnlinePlayers()) quit(player);
        sessions.clear();
    }
}
