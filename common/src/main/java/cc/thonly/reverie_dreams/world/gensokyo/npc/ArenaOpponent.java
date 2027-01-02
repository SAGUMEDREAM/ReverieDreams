package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The existing unsaved trial target, with optional duel-only appearance and health gates. */
public final class ArenaOpponent extends LivingEntity implements DanmakuPatternRuntime.EmitterPlacement {
    private static final EntityDataAccessor<SkinType> SKIN =
            SynchedEntityData.defineId(ArenaOpponent.class, SkinType.SERIALIZER);
    // Vanilla only synchronizes current absorption for players. The client lock also needs it here.
    private static final EntityDataAccessor<Float> ABSORPTION =
            SynchedEntityData.defineId(ArenaOpponent.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> VEIL =
            SynchedEntityData.defineId(ArenaOpponent.class, EntityDataSerializers.BOOLEAN);
    private int damagingHits;
    private ServerPlayer challenger;
    private ArenaOpponent rival;
    private BossArtFrame matchArt;
    private boolean broken;
    private BossAbilities abilities;

    void bindAbilities(BossAbilities abilities) { this.abilities = abilities; }
    void unbindAbilities(BossAbilities owner) {
        if (abilities == owner) abilities = null;
    }
    private AABB field;

    void fieldBounds(AABB arena) {
        field = arena == null ? null : arena.deflate(.6, .8, .6);
    }

    /** Fit remote spell emitters before solving aim. Only GM duels install a limit. */
    @Override
    public Vec3 emitterPosition(Vec3 point) {
        if (field == null || field.contains(point)) return point;
        Vec3 fitted = new Vec3(Math.clamp(point.x, field.minX, field.maxX),
                Math.clamp(point.y, field.minY, field.maxY),
                Math.clamp(point.z, field.minZ, field.maxZ));
        // Do not turn an off-stage source into an unavoidable shot on a player hugging the wall.
        if (challenger != null && fitted.distanceToSqr(challenger.getBoundingBox().getCenter()) < 4) {
            return getEyePosition();
        }
        return fitted;
    }
    private ArenaOpponent summoner;
    private ServerPlayer breaker;

    ServerPlayer breaker() { return breaker; }

    void summon(ArenaOpponent parent, BossRoster.Entry role, int skinIndex) {
        prepare(parent.challenger, role);
        rival = parent.rival;
        summoner = parent;
        setNoGravity(true);
        setGlowingTag(true);
        setCustomName(Component.literal("分身"));
        setCustomNameVisible(true);
        openBar(role.skin(skinIndex), 1);
    }

    boolean summonedBy(ArenaOpponent parent) {
        return summoner != null && summoner == parent && !broken && !isRemoved();
    }

    public boolean decoy() { return summoner != null; }

    public ArenaOpponent(EntityType<? extends ArenaOpponent> type, Level level) {
        super(type, level);
    }

    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }

    // BossFlight owns movement. Neither contact nor knockback may move a target out of its lease.
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public void travel(Vec3 input) { setDeltaMovement(Vec3.ZERO); }
    @Override public boolean isAffectedByPotions() { return false; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, MobSkinTypes.DEFAULT);
        builder.define(ABSORPTION, 0f);
        builder.define(VEIL, false);
    }

    public SkinType skin() { return entityData.get(SKIN); }
    // A disappearing act must not invalidate targeting or the challenger's movement controls.
    public boolean veiled() { return entityData.get(VEIL); }
    void setVeiled(boolean value) { entityData.set(VEIL, value); }
    public boolean isDuel() { return skin() != MobSkinTypes.DEFAULT; }

    // This entity type hosts several opponents. Inspectors compare the type name with the displayed name.
    @Override protected Component getTypeName() {
        var name = getCustomName();
        return name != null ? name : super.getTypeName();
    }

    void prepare(@Nullable ServerPlayer player, BossRoster.Entry entry) {
        challenger = player;
        setInvulnerable(true);
        setCustomName(entry.name());
        setCustomNameVisible(false);
        entityData.set(SKIN, entry.skin(0));
    }

    void focus(ServerPlayer player) { challenger = player; }

    void pairWith(ArenaOpponent opponent, BossRoster.Entry entry) {
        prepare(null, entry);
        rival = opponent;
    }

    public boolean inMatch() { return rival != null; }
    boolean fights(Entity actor) { return rival != null && rival == actor && !rival.isRemoved() && !broken; }
    void matchArt(@Nullable BossArtFrame art) { matchArt = art; }

    void setDuelSkin(SkinType skin) { entityData.set(SKIN, skin); }

    @Override public float getAbsorptionAmount() { return entityData.get(ABSORPTION); }

    @Override protected void internalSetAbsorptionAmount(float amount) { entityData.set(ABSORPTION, amount); }

    int damagingHits() { return damagingHits; }

    float barHealth() { return getHealth() + getAbsorptionAmount(); }

    int barMaximum() { return Math.round(getMaxHealth() + getMaxAbsorption()); }

    public float barFraction() { return Math.clamp(barHealth() / barMaximum(), 0f, 1f); }

    // Health caps at 1024. Native absorption takes the excess first, including on a hit crossing the cap.
    void resizeBar(int maximum, float remaining) {
        int hearts = Math.min(maximum, 1024);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(hearts);
        getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(maximum - hearts);
        setHealth(Math.min(hearts, remaining));
        setAbsorptionAmount(Math.max(0, remaining - hearts));
    }

    void openBar(SkinType skin, int health) {
        nextHitSound = nextShieldSound = 0;
        nextShot = nextBurst = 0;
        setDuelSkin(skin);
        resizeBar(health, health);
        invulnerableTime = 0;
        broken = false;
        setInvulnerable(false);
    }

    boolean broken() { return broken; }

    private int protectedUntil;

    void guardOpening(int now, int ticks) {
        // A newly ticketed field may start ticking its entities after the duel clock starts.
        protectedUntil = now + ticks;
    }

    private int nextHitSound;
    private long nextShot, nextBurst;

    // One positional sound per attack, shared by the boss and all familiar emitters.
    void fireSound(DuelSound sound) {
        long tick = level().getGameTime();
        if (tick < nextShot) return;
        if (sound == DuelSound.BURST) {
            if (tick < nextBurst) sound = DuelSound.FAN;
            else nextBurst = tick + 20;
        }
        sound.play(this);
        nextShot = tick + 2;
    }

    @Override public void onProjectileSpawned(Entity projectile) {
        if (challenger == null && !inMatch() || broken || level().getGameTime() < nextShot) return;
        if (projectile instanceof DanmakuLaserEntity) fireSound(DuelSound.BEAM);
        else if (projectile instanceof BaseDanmakuEntity bullet) {
            String item = BuiltInRegistries.ITEM.getKey(bullet.getItemStack().getItem()).getPath();
            fireSound(DuelSound.projectile(item.substring(item.lastIndexOf('/') + 1)));
        }
    }
    private int nextShieldSound;

    // Client handleDamageEvent calls this directly, bypassing playHurtSound.
    // Duel feedback is emitted once on the server after absorption and health settle.
    @Override protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return isDuel() ? null : super.getHurtSound(source);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (challenger == null && !inMatch()) return !isInvulnerable() && super.hurtServer(level, source, amount);
        var attacker = source.getEntity();
        if (!ResidentPrototype.get(level.getServer()).arena().canDamageTarget(attacker, this)) return false;
        ServerPlayer player = attacker instanceof ServerPlayer owner ? owner : null;
        int now = level.getServer().getTickCount();
        if (isInvulnerable() || broken || now < protectedUntil && barHealth() <= 1) {
            if (now >= nextShieldSound) {
                DuelSound.BLOCK.play(this);
                nextShieldSound = now + 6;
            }
            return false;
        }
        if (matchArt != null && amount > 0 && matchArt.absorbs()) return false;
        if (abilities != null) amount = abilities.incoming(source, amount);
        if (amount <= 0) return false;
        // Let the first telegraph and volley play. Excess damage never carries into another bar.
        if (now < protectedUntil && amount >= barHealth()) {
            amount = barHealth() - 1;
            if (amount <= 0) return false;
        }
        int hits = damagingHits;
        float before = barHealth();
        boolean wasLow = barFraction() <= .25f;
        boolean accepted = super.hurtServer(level, source, amount);
        if (broken && decoy()) breaker = player;
        if (damagingHits > hits && !broken) {
            if (abilities != null) abilities.damaged(player, source, before - barHealth());
            boolean critical = barFraction() <= .25f;
            if (now >= nextHitSound || critical && !wasLow) {
                (critical ? DuelSound.LOW : DuelSound.HIT).play(this);
                nextHitSound = now + 3;
            }
        }
        return accepted;
    }

    @Override protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        float before = barHealth();
        super.actuallyHurt(level, source, amount);
        if (barHealth() < before) damagingHits++;
        // After real damage accounting, before LivingEntity checks death. Keep the same lock across bars.
        if ((challenger != null || inMatch()) && getHealth() <= 0) {
            broken = true;
            setInvulnerable(true);
            setHealth(1);
        }
    }
}
