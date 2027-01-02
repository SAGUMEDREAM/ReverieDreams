package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.world.gensokyo.gen.MineSurvey;
import cc.thonly.reverie_dreams.world.moon.travel.LaunchResearch;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class ResidentEntity extends PathfinderMob {
    private static final EntityDataAccessor<SkinType> SKIN = SynchedEntityData.defineId(ResidentEntity.class, SkinType.SERIALIZER);
    private static final EntityDataAccessor<Boolean> CHARACTER = SynchedEntityData.defineId(ResidentEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> YSM_MODEL = SynchedEntityData.defineId(ResidentEntity.class, EntityDataSerializers.STRING);
    private Identifier stationId;

    public ResidentEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SKIN, MobSkinTypes.DEFAULT);
        builder.define(CHARACTER, false);
        builder.define(YSM_MODEL, "");
    }

    public String ysmModel() { return entityData.get(YSM_MODEL); }

    public boolean isCharacter() { return entityData.get(CHARACTER); }
    public SkinType characterSkin() { return entityData.get(SKIN); }

    void bindCharacter(UUID id, Identifier site, ResidentCharacter character) {
        stationId = site;
        setUUID(id);
        setPersistenceRequired();
        updateCharacter(character);
    }

    private void updateCharacter(ResidentCharacter character) {
        setNoGravity(ResidentWaterSites.matches(character.anchor()));
        entityData.set(CHARACTER, true);
        entityData.set(YSM_MODEL, character.ysmModel());
        entityData.set(SKIN, character.role().getSkinType());
        Component name = Component.translatable(character.role().translateKey());
        if (!name.equals(getCustomName())) setCustomName(name);
        setCustomNameVisible(true);
    }

    void bind(UUID id, ResidentDefinition definition) {
        bind(id, ResidentDefinition.PROTOTYPE, definition);
    }

    void bind(UUID id, Identifier site, ResidentDefinition definition) {
        stationId = site;
        setUUID(id);
        setPersistenceRequired();
        updateName(definition);
    }

    public Identifier stationId() { return stationId; }

    @Override
    public boolean shouldBeSaved() {
        // The station recreates temporary visitors. Never serialize a second copy at the hut.
        return super.shouldBeSaved() && !(level() instanceof ServerLevel level && stationId != null
                && ResidentStation.visiting(level, stationId));
    }

    public Identifier roleId() {
        if (!(level() instanceof ServerLevel level) || stationId == null) return null;
        var site = ResidentStation.activeSite(level, stationId);
        return site == null ? null : site.role();
    }
    ResidentDefinition definition() {
        return level() instanceof ServerLevel level && stationId != null ? ResidentStation.definition(level, stationId) : null;
    }

    private void updateName(ResidentDefinition definition) {
        entityData.set(YSM_MODEL, definition.ysmModel());
        if (getCustomName() == null || !getCustomName().getString().equals(definition.name())) {
            setCustomName(Component.literal(definition.name()));
            setCustomNameVisible(true);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new LookAtPlayerGoal(this, Player.class, 6.0F));
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level) {
            if (!level.getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())) {
                // Pause without discarding the station UUID or any entity state.
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            BlockPos home = stationId == null ? null : ResidentStation.site(level, stationId);
            if (home == null || !getUUID().equals(ResidentStation.instanceId(level, stationId))) {
                discard();
                return;
            }
            ResidentDefinition definition = definition();
            ResidentCharacter character = ResidentCharacters.get(roleId());
            if (character != null) {
                // An old entity chunk can load after its station has moved. Never load the new
                // district from here. The station recreates the same UUID once it is active.
                if (!ResidentCharacters.belongsTo(level, character)
                        || !character.availability().active(level)
                        || (!ResidentStation.contains(home, blockPosition(), character.walkRadius())
                        && !ResidentCharacters.loaded(level, home, character.walkRadius() + 1))) {
                    discard();
                    return;
                }
                if (tickCount % 20 == 0 || !isCharacter()) updateCharacter(character);
                moveWithin(level, home, ResidentStation.visiting(level, stationId) ? 0 : character.walkRadius());
                if (isRemoved()) return;
            } else if (definition == null) {
                getNavigation().stop();
                return;
            } else {
                moveWithin(level, home, definition.walkRadius());
                if (isRemoved()) return;
                if (tickCount % 20 == 0) updateName(definition);
            }
        }
        super.tick();
    }

    private void moveWithin(ServerLevel level, BlockPos home, int radius) {
        var character = isCharacter() ? ResidentCharacters.get(roleId()) : null;
        if (character != null && ResidentWaterSites.matches(character.anchor())) {
            getNavigation().stop();
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
            if (!ResidentCharacters.safe(level, character, home, this)) {
                discard();
            } else {
                var position = ResidentCharacters.position(character, home);
                if (distanceToSqr(position) > .0001) setPos(position);
                fallDistance = 0;
            }
            return;
        }
        var extent = character != null ? ResidentCharacters.extent(level, character) : new BlockPos(radius, 0, radius);
        if (!(character != null ? ResidentCharacters.contains(level, character, home, blockPosition()) : ResidentStation.contains(home, blockPosition(), radius)) || radius == 0
                || (isCharacter() && !ResidentCharacters.safe(level, blockPosition()))) {
            getNavigation().stop();
            Vec3 landing = isCharacter() ? (ResidentCharacters.safe(level, home) ? Vec3.atBottomCenterOf(home) : null)
                    : ResidentStation.landing(level, home);
            if (landing == null) {
                discard();
            } else if (distanceToSqr(landing) > 0.01) {
                setDeltaMovement(Vec3.ZERO);
                setPos(landing);
                fallDistance = 0;
            }
            return;
        }
        if (tickCount % 40 != 0 || !getNavigation().isDone()) return;
        BlockPos dest = home.offset(random.nextInt(-extent.getX(), extent.getX() + 1), 0, random.nextInt(-extent.getZ(), extent.getZ() + 1));
        if (level.getChunkSource().getChunkNow(dest.getX() >> 4, dest.getZ() >> 4) == null) return;
        var path = getNavigation().createPath(dest, 0);
        if (path == null || !path.canReach()) return;
        for (int i = 0; i < path.getNodeCount(); i++) {
            if (!(character != null ? ResidentCharacters.contains(level, character, home, path.getNodePos(i)) : ResidentStation.contains(home, path.getNodePos(i), radius))
                    || (isCharacter() && !ResidentCharacters.safe(level, path.getNodePos(i)))) return;
        }
        getNavigation().moveTo(path, 0.65);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer && !serverPlayer.level().getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())) return InteractionResult.PASS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (isCharacter()) {
            if (player instanceof ServerPlayer visitor) {
                ResidentPrototype.get(visitor.level().getServer()).questBook().recordMeeting(visitor, roleId());
                if (MuenzukaVisits.interact(visitor, this)) return InteractionResult.SUCCESS;
                if (MineSurvey.appraise(visitor, stationId)) return InteractionResult.SUCCESS;
                var role = ResidentCharacters.get(roleId());
                if (role != null && !LaunchResearch
                        .interact(visitor, role.character().identifier(), role.anchor())) {
                    var lines = role.role().getCustomer().chats();
                    boolean social = ResidentBonds.profile(this) != null;
                    BossMenu.openNpc(visitor, this, !social && lines.isEmpty() ? null : () -> {
                        if (social) ResidentPrototype.get(visitor.level().getServer()).bondDialog().open(visitor, this);
                        else NPCSpeech.sayTo(this, visitor,
                                lines.get(getRandom().nextInt(lines.size())));
                    });
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ResidentPrototype.get(serverPlayer.level().getServer()).interact(serverPlayer, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!source.is(DamageTypes.GENERIC_KILL) || isRemoved()) return false;
        // Keep the station and player records; its next tick recreates a fresh entity.
        discard();
        return true;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public void push(Entity other) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        stationId = input.read("station", Identifier.CODEC).orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (stationId != null) output.store("station", Identifier.CODEC, stationId);
    }
}
