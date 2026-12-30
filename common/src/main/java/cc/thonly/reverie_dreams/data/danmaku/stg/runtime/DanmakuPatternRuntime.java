package cc.thonly.reverie_dreams.data.danmaku.stg.runtime;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuAim;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuFamiliar;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuLaser;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuOp;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuSpawner;
import cc.thonly.reverie_dreams.data.danmaku.stg.SpellTiming;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuFamiliarEntity;
import cc.thonly.reverie_dreams.networking.payload.SpellcardCuePacket;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.SequencedSet;
import java.util.function.Predicate;

/**
 * {@link DanmakuPattern} 的运行时实例。
 *
 * <p>每个图案实例维护自己的 tick 计数与发射器时间线，由 {@link DanmakuDirector} 统一驱动。
 * phaseOwned（阶段持有子弹）的实例还会按时间线应用图案级操作（{@link DanmakuOp}）。
 */
public final class DanmakuPatternRuntime {
    /** Caster policy shared by the main spell and all of its familiar emitters. */
    @FunctionalInterface
    public interface EmitterPlacement {
        EmitterPlacement UNCHANGED = point -> point;
        Vec3 emitterPosition(Vec3 point);
        default void onProjectileSpawned(Entity projectile) {}
    }

    private static final double TARGET_SEARCH_RADIUS = 48.0D;

    private final DanmakuPattern pattern;
    private final ServerLevel world;
    @Nullable
    private final Entity source;
    @Nullable
    private final Entity caster;
    private final EmitterPlacement placement;
    private final SpellCastOrigin origin;
    @Nullable
    private final SpellCastOrigin viewOrigin;
    private final int timelineEnd;
    private SpellTiming timing;
    private final List<DanmakuEmitterRuntime> emitters;
    private final DanmakuLaserRuntime lasers;
    private final DanmakuStrikeRuntime strikes;
    private final PriorityQueue<DanmakuEmitterRuntime> scheduled = new PriorityQueue<>(
            Comparator.comparingInt(DanmakuEmitterRuntime::nextFireTick).thenComparingInt(DanmakuEmitterRuntime::order));
    private boolean targetSampled;
    @Nullable
    private Vec3 sampledTarget;
    @Nullable
    private Entity target;
    @Nullable
    private final SequencedSet<Entity> ownedEntities;
    /** An optional per-cast tally shared with all familiar casts, never with a different session. */
    public static final class Tally {
        private int live, spawned, peak;
        public int spawned() { return spawned; }
        public int peak() { return peak; }
    }
    private Tally tally;
    @Nullable
    private SpellBudget budget;
    @Nullable
    private SpellFormation formation;

    /** One allowance per cast, including familiars and splits. Reserve space for laser cues. */
    static final class SpellBudget {
        private long tick = Long.MIN_VALUE;
        private int fired;
        private int beams;
        private boolean extendedPhase;

        int remaining(long now, int live) {
            if (tick != now) {
                tick = now;
                fired = 0;
            }
            return Math.max(0, Math.min(48 - fired, 384 - (live - beams)));
        }
    }

    public boolean usesSpellFormation() {
        return budget != null;
    }

    public int availableShots() {
        return budget == null ? Integer.MAX_VALUE : budget.remaining(world.getGameTime(), tally.live);
    }

    public boolean canFireBeam() {
        return budget == null || budget.beams < 16;
    }

    public Tally measure() {
        if (tally == null) tally = new Tally();
        return tally;
    }

    private final List<FamiliarInstance> familiars = new ArrayList<>();
    private int tick = -1;
    private int previousAttackTick = -1;
    private boolean canceled = false;
    private Runnable endCue;

    /**
     * 一个待生成/已生成的使魔及其子图案运行时。
     */
    private static final class FamiliarInstance {
        final DanmakuFamiliar spec;
        @Nullable
        DanmakuFamiliarEntity entity;
        @Nullable
        DanmakuPatternRuntime runtime;

        FamiliarInstance(DanmakuFamiliar spec) {
            this.spec = spec;
        }
    }

    public DanmakuPatternRuntime(DanmakuPattern pattern, ServerLevel world, @Nullable Entity source, Vec3 origin) {
        this(pattern, world, source, source, new SpellCastOrigin(world, source, origin), null, null,
                source != null || pattern.requiresOwnership());
    }

    private DanmakuPatternRuntime(DanmakuPattern pattern, ServerLevel world, @Nullable Entity source, @Nullable Entity caster,
                                  SpellCastOrigin origin, @Nullable SpellCastOrigin viewOrigin,
                                  @Nullable Entity target, boolean phaseOwned) {
        this.pattern = pattern;
        this.world = world;
        this.source = source;
        this.caster = caster;
        this.placement = caster instanceof EmitterPlacement custom ? custom : EmitterPlacement.UNCHANGED;
        this.origin = origin;
        this.viewOrigin = viewOrigin;
        this.timing = pattern.timing();
        this.timelineEnd = timing.isTimed() ? timing.duration() - 1 : pattern.maxDuration();
        this.target = target;
        this.ownedEntities = phaseOwned ? new LinkedHashSet<>() : null;
        if (phaseOwned) {
            for (DanmakuFamiliar familiar : pattern.familiars()) {
                this.familiars.add(new FamiliarInstance(familiar));
            }
        }
        this.emitters = new ArrayList<>(pattern.emitters().size());
        this.lasers = new DanmakuLaserRuntime(pattern.lasers());
        this.strikes = new DanmakuStrikeRuntime(pattern.strikes());
        for (int index = 0; index < pattern.emitters().size(); index++) {
            this.emitters.add(new DanmakuEmitterRuntime(pattern.emitters().get(index), this, index));
        }
    }

    public static DanmakuPatternRuntime start(ServerLevel world, @Nullable Entity source, Vec3 origin, DanmakuPattern pattern) {
        DanmakuPatternRuntime runtime = new DanmakuPatternRuntime(pattern, world, source, origin);
        DanmakuDirector.add(runtime);
        return runtime;
    }

    public static DanmakuPatternRuntime start(ServerLevel world, Entity source, DanmakuPattern pattern) {
        return start(world, source, source.getEyePosition(), pattern);
    }

    /**
     * Start a held spell at the player's torso, with each volley aimed in view space.
     */
    public static DanmakuPatternRuntime startFromView(ServerLevel world, Player player, DanmakuPattern pattern) {
        return startFromFacing(world, player, pattern);
    }

    /**
     * Local-space moves can use any entity as their source, with no player-dyeItem dependency.
     */
    public static DanmakuPatternRuntime startFromFacing(ServerLevel world, Entity source, DanmakuPattern pattern) {
        SpellCastOrigin origin = SpellCastOrigin.fromBody(world, source);
        DanmakuPatternRuntime runtime = new DanmakuPatternRuntime(pattern, world, source, source, origin, origin, null, true);
        DanmakuDirector.add(runtime);
        return runtime;
    }

    @Nullable
    public static DanmakuPatternRuntime castFromFacing(ServerLevel world, Entity source, Identifier patternId) {
        if (source.level() != world || SpellCastOrigin.wasDefeated(source)) {
            return null;
        }
        DanmakuPattern pattern = BuiltInRegistryProviders.DANMAKU_PATTERN.findValue(patternId).orElse(null);
        return pattern == null ? null : startFromFacing(world, source, pattern);
    }

    @Nullable
    public static DanmakuPatternRuntime cast(ServerLevel world, Entity source, Identifier patternId) {
        DanmakuPattern pattern = BuiltInRegistryProviders.DANMAKU_PATTERN.findValue(patternId).orElse(null);
        if (pattern == null) {
            return null;
        }
        var runtime = source instanceof Player player ? startFromView(world, player, pattern) : start(world, source, pattern);
        runtime.prepareSpell(patternId);
        runtime.announceSpell(source, patternId, 0, 0);
        return runtime;
    }

    private void prepareSpell(Identifier id) {
        if (TouhouSpells.isBuiltin(id, pattern)) {
            budget = new SpellBudget();
            measure();
        }
    }

    // Announce top-level casts only. Combat techniques and familiar sub-patterns share the director.
    private void announceSpell(Entity source, Identifier patternId, int phase, int phaseTicks) {
        if (SokuMoves.find(patternId) == null) {
            int duration = phaseTicks > 0 ? phaseTicks : timelineEnd + 1;
            endCue = SpellcardCuePacket.broadcast(world, source, DanmakuDefaults.displayName(patternId), duration, phase);
        }
    }

    /**
     * 启动由阶段持有的图案。保留返回值，切换阶段时调用 {@link #stopAndClear()}。
     * 未绑定到源实体的发射器可以从与 Boss 高度不同的锚点发射。
     */
    @Nullable
    public static DanmakuPatternRuntime castPhase(ServerLevel world, Entity source, Vec3 origin, Entity target,
                                                  Identifier patternId) {
        return castPhase(world, source, origin, target, patternId, 0, 0);
    }

    @Nullable
    public static DanmakuPatternRuntime castPhase(ServerLevel world, Entity source, Vec3 origin, Entity target,
                                                  Identifier patternId, int phase, int phaseTicks) {
        DanmakuPattern pattern = BuiltInRegistryProviders.DANMAKU_PATTERN.findValue(patternId).orElse(null);
        if (pattern == null || !source.isAlive() || source.level() != world || !target.isAlive() || target.level() != world) {
            return null;
        }
        DanmakuPatternRuntime runtime = new DanmakuPatternRuntime(pattern, world, source, source,
                new SpellCastOrigin(world, source, origin), null, target, true);
        runtime.prepareSpell(patternId);
        // Extend this built-in cast only. Keep its intro and loop, or replay the full
        // score for a finite card. Player casts and data pack replacements keep their own clocks.
        runtime.extendPhaseTo(phaseTicks);
        DanmakuDirector.add(runtime);
        runtime.announceSpell(source, patternId, phase, phaseTicks);
        return runtime;
    }

    /** Extend an owned built-in cast without restarting its emitters or replaying the cue. */
    public void extendPhaseTo(int ticks) {
        if (!usesSpellFormation() || !timing.isTimed() || ticks <= timing.duration()) return;
        budget.extendedPhase = true;
        timing = timing.loopLength() > 0
                ? new SpellTiming(ticks, timing.loopStart(), timing.loopLength())
                : new SpellTiming(ticks, 0, timing.duration());
    }

    /** Keep the phase timeline and familiar emitters when the focused participant leaves. */
    public void retargetPhase(Entity previous, Entity replacement) {
        if (target != previous || ownedEntities == null || replacement.level() != world || !replacement.isAlive()) return;
        target = replacement;
        targetSampled = false;
        formation = null;
        for (var familiar : familiars)
            if (familiar.runtime != null) familiar.runtime.retargetPhase(previous, replacement);
    }

    public void tick() {
        if (this.canceled) {
            return;
        }
        if (!this.refreshOrigin()) {
            this.stopAndClear();
            return;
        }
        if (this.target != null && (!this.target.isAlive() || this.target.level() != this.world)) {
            this.stopAndClear();
            return;
        }
        this.targetSampled = false;
        this.formation = null;
        this.tick++;
        if (this.timing.hasExpired(this.tick)) {
            this.stopAndClear();
            return;
        }
        if (budget != null && budget.extendedPhase && tick % 10 == 0) {
            releaseInactiveProjectiles();
        }
        int attackTick = this.timing.attackTick(this.tick);
        if (this.previousAttackTick < 0 || attackTick <= this.previousAttackTick) {
            this.scheduled.clear();
            this.lasers.seek(attackTick);
            this.strikes.reset();
            for (DanmakuEmitterRuntime emitter : this.emitters) {
                this.schedule(emitter, attackTick);
            }
        }
        this.previousAttackTick = attackTick;
        while (!this.scheduled.isEmpty() && this.scheduled.peek().nextFireTick() <= attackTick) {
            DanmakuEmitterRuntime emitter = this.scheduled.remove();
            emitter.fire(attackTick);
            this.schedule(emitter, attackTick + 1);
        }
        this.tickFamiliars(attackTick);
        this.applyDueOps(attackTick);
        this.lasers.fire(attackTick, this::spawnLaser);
        this.strikes.fire(attackTick, this, this.origin);
        if (!this.timing.isTimed() && attackTick >= this.timelineEnd
                && (this.ownedEntities == null || this.ownedEntities.isEmpty())
                && this.familiars.stream().noneMatch(f -> f.runtime != null && !f.runtime.isDone())) {
            this.stopEmitting();
        }
    }

    // Outside entity-ticking chunks, shots no longer age and can starve later loops
    // of the shared allowance. Snapshot first because discard calls untrack.
    private void releaseInactiveProjectiles() {
        if (ownedEntities == null || ownedEntities.isEmpty()) return;
        var inactive = ownedEntities.stream()
                .filter(entity -> entity.isRemoved() || !world.isPositionEntityTicking(entity.blockPosition()))
                .toList();
        for (var entity : inactive) {
            untrack(entity);
            if (!entity.isRemoved()) entity.discard();
        }
    }

    private void schedule(DanmakuEmitterRuntime emitter, int fromTick) {
        if (emitter.scheduleFrom(fromTick)) {
            this.scheduled.add(emitter);
        }
    }

    Vec3 emitterPosition(Vec3 position) {
        return placement.emitterPosition(position);
    }

    private void spawnLaser(DanmakuLaser laser) {
        if (!canFireBeam()) return;
        SpellFormation field = formation();
        Vec3 start;
        DanmakuLaser cue;
        if (field == null) {
            var placement = DanmakuLaserRuntime.place(laser, this.getOrigin(), this.origin.yaw(), this.viewFrame());
            start = emitterPosition(placement.origin());
            cue = placement.cue();
        } else {
            start = spellMuzzle(getOrigin(), field.offset(laser.offset()));
            cue = field.beam(laser);
        }
        DanmakuLaserEntity beam = DanmakuSpawner.spawnBeam(this.world, this.getCaster(), start,
                cue, DanmakuTypes.LASER);
        if (beam != null) {
            if (field == null) beam.setCastOffset(start.subtract(this.getOrigin()));
            else if (cue.sweepPerTick() != 0) beam.setSpellSweepAxis(field.frame().toWorld(new Vec3(0, 1, 0)));
            this.track(beam);
        }
    }

    /**
     * 在本轮图案达到使魔的发射时刻时生成实体，
     * 并以其为发射源、同一目标启动 phaseOwned 子图案运行时。
     */
    private void tickFamiliars(int attackTick) {
        for (FamiliarInstance instance : this.familiars) {
            if (instance.entity != null && instance.entity.isAlive()) {
                continue;
            }
            DanmakuFamiliar spec = instance.spec;
            if (attackTick != spec.delay()) {
                continue;
            }
            DanmakuFamiliarEntity entity = DanmakuFamiliarEntity.spawn(this.world, this.origin, spec,
                    this.viewOrigin != null || usesSpellFormation());
            if (entity == null) {
                continue;
            }
            DanmakuPatternRuntime subRuntime = new DanmakuPatternRuntime(
                    spec.pattern(), this.world, entity, this.caster,
                    new SpellCastOrigin(this.world, entity, entity.position()), this.viewOrigin, this.target, true);
            subRuntime.tally = tally;
            subRuntime.budget = budget;
            DanmakuDirector.add(subRuntime);
            instance.entity = entity;
            instance.runtime = subRuntime;
        }
    }

    /**
     * phaseOwned 时按 at 应用图案级操作；每个操作只应用一次。非 phaseOwned 忽略。
     */
    private void applyDueOps(int attackTick) {
        for (DanmakuOp op : this.pattern.ops()) {
            if (op.at() == attackTick) {
                this.applyOp(op);
            }
        }
    }

    private void applyOp(DanmakuOp op) {
        if (this.ownedEntities == null || this.ownedEntities.isEmpty()) {
            return;
        }
        Vec3 redirectTarget = op.is(DanmakuOp.REDIRECT) ? this.targetPosition() : null;
        DanmakuPatternOperations.apply(op, this.ownedEntities, this.world, redirectTarget);
    }

    public boolean isDone() {
        return this.canceled;
    }

    /**
     * Stops this cast's emitter schedule; already spawned entities keep their own lifetime.
     */
    public void stopEmitting() {
        this.canceled = true;
        if (endCue != null) {
            endCue.run();
            endCue = null;
        }
    }

    /**
     * @deprecated Use {@link #stopEmitting()} to make projectile retention explicit.
     */
    @Deprecated
    public void cancel() {
        this.stopEmitting();
    }

    /**
     * @deprecated Use {@link #stopAndClear()}.
     */
    @Deprecated
    public void cancelAndClear() {
        this.stopAndClear();
    }

    public void track(@Nullable Entity entity) {
        if (entity == null || this.ownedEntities == null || entity.isRemoved()) {
            return;
        }
        if (entity instanceof BaseDanmakuEntity bullet) {
            bullet.setSpellRuntime(this);
        } else if (entity instanceof DanmakuLaserEntity laser) {
            laser.setSpellRuntime(this);
        } else {
            return;
        }
        if (this.ownedEntities.add(entity) && tally != null) {
            placement.onProjectileSpawned(entity);
            if (budget != null) {
                if (entity instanceof DanmakuLaserEntity) budget.beams++;
                else budget.fired++;
            }
            tally.spawned++;
            tally.peak = Math.max(tally.peak, ++tally.live);
        }
    }

    public void untrack(Entity entity) {
        if (this.ownedEntities != null) {
            if (this.ownedEntities.remove(entity) && tally != null) {
                tally.live--;
                if (budget != null && entity instanceof DanmakuLaserEntity) budget.beams--;
            }
        }
    }

    /**
     * 停止发射，并移除仍在本世界中的本阶段子弹与使魔；可在发射自然结束后调用。
     */
    public void stopAndClear() {
        this.stopEmitting();
        // 先递归取消子图案（含各自子弹与嵌套使魔），再移除本层的使魔实体
        for (FamiliarInstance instance : this.familiars) {
            if (instance.runtime != null) {
                instance.runtime.stopAndClear();
            }
            if (instance.entity != null && instance.entity.isAlive()) {
                instance.entity.discard();
            }
        }
        if (this.ownedEntities == null) {
            return;
        }
        while (!this.ownedEntities.isEmpty()) {
            Entity entity = this.ownedEntities.getFirst();
            untrack(entity);
            entity.discard();
        }
    }

    public boolean refreshOrigin() {
        return this.origin.update() && (this.source == this.caster
                || this.origin.entity() != null && !this.isCasterDefeated());
    }

    public Vec3 anchorPosition() {
        return this.origin.position();
    }

    @Nullable
    SpellFormation formation() {
        if (budget == null) return null;
        if (formation == null) {
            Vec3 focus = targetPosition();
            SpellCastOrigin pose = viewOrigin != null ? viewOrigin : origin;
            if (focus == null && source == caster && caster instanceof ServerPlayer player
                    && !DanmakuCombat.hasSelection(player)) {
                // Rotate the whole free-aim plane once. Sub-emitters retain their authored offsets.
                var aim = DanmakuAim.projectile(player, pose.position(), 0);
                focus = pose.position().add(Vec3.directionFromRotation(aim.pitch(), aim.yaw())
                        .scale(SpellFormation.FREE_AIM_RANGE));
            }
            if (focus == null) {
                focus = pose.position().add(pose.aimFrame().toWorld(new Vec3(0, 0, SpellFormation.FREE_AIM_RANGE)));
            }
            formation = SpellFormation.towards(getOrigin(), focus, pose.yaw());
        }
        return formation;
    }

    Vec3 spellMuzzle(Vec3 anchor, Vec3 offset) {
        Vec3 point = emitterPosition(anchor.add(offset));
        return SpellCover.muzzle(world, anchor, point);
    }

    @Nullable
    public Vec3 targetPosition() {
        if (!this.targetSampled) {
            Entity target = usesSpellFormation() && hasPlayerCaster() && this.target == null
                    ? DanmakuCombat.target(this.caster) : this.findTarget();
            this.sampledTarget = target == null ? null : usesSpellFormation()
                    ? target.getBoundingBox().getCenter() : target.getEyePosition();
            this.targetSampled = true;
        }
        return this.sampledTarget;
    }

    @Nullable
    private Entity findTarget() {
        if (this.target != null) {
            return this.target.isAlive() && this.target.level() == this.world ? this.target : null;
        }
        if (this.origin.entity() instanceof Mob mob && mob.getTarget() != null && mob.getTarget().isAlive()) {
            return mob.getTarget();
        }
        Predicate<Entity> predicate = entity -> entity instanceof Player player
                && entity != this.caster
                && !player.isSpectator()
                && !player.isCreative();
        Vec3 position = this.origin.position();
        return this.world.getNearestPlayer(position.x, position.y, position.z, TARGET_SEARCH_RADIUS, predicate);
    }

    public DanmakuPattern getPattern() {
        return this.pattern;
    }

    public ServerLevel getWorld() {
        return this.world;
    }

    @Nullable
    public Entity getSource() {
        return this.origin.entity();
    }

    @Nullable
    public Entity getCaster() {
        return this.caster != null && !this.caster.isRemoved() && this.caster.level() == this.world ? this.caster : null;
    }

    public boolean hasPlayerCaster() {
        return this.caster instanceof Player;
    }

    public boolean isCasterDefeated() {
        return SpellCastOrigin.wasDefeated(this.caster);
    }

    public Vec3 getOrigin() {
        return this.origin.position();
    }

    Vec3 sourceMuzzlePosition() {
        return this.origin.sourcePosition();
    }

    float sourcePitch(float fallback) {
        return this.origin.hasEntityPose() ? this.origin.pitch() : fallback;
    }

    float sourceYaw(float fallback) {
        return this.origin.hasEntityPose() ? this.origin.yaw() : fallback;
    }

    @Nullable
    SpellAimFrame viewFrame() {
        return this.viewOrigin == null ? null : this.viewOrigin.aimFrame();
    }

    public int getTick() {
        return this.tick;
    }
}
