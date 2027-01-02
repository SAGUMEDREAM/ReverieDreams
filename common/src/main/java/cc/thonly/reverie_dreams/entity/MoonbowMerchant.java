package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.npc.KeepInventoryTypes;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.MoonbowMarket;
import cc.thonly.reverie_dreams.world.settlement.MoonbowShop;
import cc.thonly.reverie_dreams.world.settlement.MoonbowShop.Stall;
import cc.thonly.reverie_dreams.world.settlement.SettlementTradeSession;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** A counter attendant has no village, tame, work, equipment or wandering AI. */
public final class MoonbowMerchant extends BaseNPCLikeEntity implements SettlementTradeSession.Merchant {
    // Keep faces above the lanterns while still fitting under the lintel during takeoff.
    private static final double COUNTER_SCALE = 1.18;
    private static final int RISE = 6;
    private static final int DEPLOY = RISE + 14;
    private static final int[] SPECTRUM = {0xf44e67, 0xff9c49, 0xffdf62, 0x75e689, 0x55dded, 0x659aff, 0xd58cff};

    private final SettlementTradeSession session = new SettlementTradeSession();
    private final MoonbowShop shop = new MoonbowShop();
    private Stall stall = Stall.RED;
    private boolean bookseller;
    private BlockPos post;
    private Direction facing = Direction.EAST;
    private int flight;
    private int volley;
    private long ceaseFire;

    public MoonbowMerchant(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level, MobSkinTypes.HUMAN_01);
        getAttribute(Attributes.SCALE).setBaseValue(COUNTER_SCALE);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return BaseNPCLikeEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 240)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 96);
    }

    @Override protected void registerGoals() {}
    @Override protected void updateAttackType() {}
    @Override public Boolean canPickItem() { return false; }
    @Override public KeepInventoryTypes getKeepInventoryType() { return KeepInventoryTypes.NOT_DROP_ANY; }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }

    public void bind(Stall stall, BlockPos post, Direction facing, boolean bookseller) {
        this.stall = stall;
        this.bookseller = bookseller;
        this.post = post.immutable();
        this.facing = facing;
        // Use the same synced, persistent Skin and DefaultSkinType as ordinary human residents.
        var skin = bookseller ? switch (stall) {
            case RED -> MobSkinTypes.HUMAN_RESIDENT_09_SCRIBE_MAN;
            case BLUE -> MobSkinTypes.HUMAN_RESIDENT_18_FRINGE_SEAMSTRESS;
            case PURPLE -> MobSkinTypes.HUMAN_RESIDENT_35_MIDDLEPART_SCRIBE;
            case GREEN -> MobSkinTypes.HUMAN_RESIDENT_34_SIDEPONY_HERBALIST;
        } : switch (stall) {
            case RED -> MobSkinTypes.HUMAN_RESIDENT_25_SHOULDER_BOOKSHOP;
            case BLUE -> MobSkinTypes.HUMAN_RESIDENT_36_BAND_DYER;
            case PURPLE -> MobSkinTypes.HUMAN_RESIDENT_17_HEADBAND_CARPENTER;
            case GREEN -> MobSkinTypes.HUMAN_RESIDENT_07_TEA_HOUSE_WOMAN;
        };
        setVariant(MobSkinTypes.HUMAN_VARIANTS.indexOf(skin));
        if (bookseller) setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK));
        snapTo(post, facing.toYRot(), 0);
        faceCounter();
    }

    public int variant() { return MobSkinTypes.HUMAN_VARIANTS.indexOf(getSkinType()); }

    public void setVariant(int index) {
        var skins = MobSkinTypes.HUMAN_VARIANTS;
        var skin = skins.get(Math.clamp(index, 0, skins.size() - 1));
        setSkinType(skin);
        setDefaultSkinType(skin);
    }

    public Stall stall() { return stall; }
    public boolean isBookseller() { return bookseller; }
    public MoonbowShop shop() { return shop; }
    public long day() { return Math.floorDiv(((ServerLevel) level()).getOverworldClockTime(), 24000L); }
    @Override public SettlementTradeSession settlementTradeSession() { return session; }

    public boolean atCounter(ServerPlayer player) {
        return post != null && isAlive() && getTarget() == null && flight == 0 && hurtTime == 0
                && player.level() == level() && player.isAlive() && !player.isSpectator()
                && player.level().isPositionEntityTicking(post) && position().distanceToSqr(post.getBottomCenter()) < 0.01
                && distanceToSqr(player) <= 36 && hasLineOfSight(player);
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer customer) session.interact(this, customer);
        return InteractionResult.SUCCESS;
    }

    @Override public void remove(RemovalReason reason) {
        session.close();
        super.remove(reason);
    }

    @Override public void die(DamageSource source) {
        session.close();
        super.die(source);
        if (level() instanceof ServerLevel level && isDeadOrDying()) MoonbowMarket.onDeath(level, this);
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // /kill goes through genericKill, including vanilla death bookkeeping. Do not cap it.
        if (source.is(DamageTypes.GENERIC_KILL)) return super.hurtServer(level, source, amount);
        if (!(amount > 0) || source.getEntity() instanceof MoonbowMerchant) return false;
        if (!super.hurtServer(level, source, 1)) return false;
        session.close();
        // DamageSource resolves the shooter for arrows, spell cards and other indirect attacks.
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && attacker.isAlive()) {
            for (var guard : level.getEntitiesOfClass(MoonbowMerchant.class, getBoundingBox().inflate(40),
                    guard -> guard.isAlive() && guard.post != null)) {
                guard.session.close();
                if (guard.getTarget() != attacker) {
                    guard.setTarget(attacker);
                    guard.volley = -guard.stall.ordinal() * 4 - (guard.bookseller ? 2 : 0);
                }
                guard.ceaseFire = level.getGameTime() + 20 * 45;
            }
        }
        return true;
    }

    @Override protected float getDamageAfterMagicAbsorb(DamageSource source, float damage) {
        // Normalize after modifiers such as freezing and armor, before vanilla records the hit.
        return source.is(DamageTypes.GENERIC_KILL) ? super.getDamageAfterMagicAbsorb(source, damage) : 1;
    }

    @Override public void tick() {
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        if (post == null) bind(stall, blockPosition(), getDirection(), bookseller);
        var target = getTarget();
        // Mob.getTarget() hides invalid targets without clearing the stored reference.
        // Otherwise switching back from spectator can restart an already finished fight.
        if (getTargetUnchecked() != null && (target == null || !target.isAlive() || target.level() != level
                || target.distanceToSqr(post.getCenter()) > 96 * 96 || level.getGameTime() >= ceaseFire)) {
            setTarget(null);
            target = null;
        }
        // Climb behind the counter before crossing the flower pot, return through the same curtain gap.
        flight = Math.clamp(flight + (target == null ? -1 : 1), 0, DEPLOY);
        double rise = Math.min(flight, RISE) * 0.28;
        double forward = Math.max(0, flight - RISE) * 5.0 / (DEPLOY - RISE);
        Vec3 home = post.getBottomCenter();
        Vec3 desired = home.add(forward * facing.getStepX(), rise, forward * facing.getStepZ());
        if (position().distanceToSqr(desired) > 1.0e-8) setPos(desired);
        setDeltaMovement(Vec3.ZERO);
        if (target == null) {
            faceCounter();
            session.tick(this);
        } else {
            lookAt(target, 45, 45);
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            if (flight == DEPLOY) {
                if (volley >= 0 && volley % 18 == 0) fire(level, target);
                volley++;
            }
        }
    }

    private void faceCounter() {
        float yaw = facing.toYRot();
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot(0);
    }

    private void fire(ServerLevel level, LivingEntity target) {
        var type = switch (stall) {
            case RED -> DanmakuTypes.STAR;
            case BLUE -> DanmakuTypes.BUTTERFLY;
            case PURPLE -> DanmakuTypes.KUNAI;
            case GREEN -> DanmakuTypes.LEAF;
        };
        int wave = volley / 18;
        Vec3 origin = getEyePosition();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(origin);
        if ((wave & 1) != 0) aim = aim.add(target.getDeltaMovement().scale(Math.min(10, aim.length())));
        Vec3 direction = aim.normalize();
        Vec3 right = direction.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(direction);
        // Alternate tilted seven-colour fans with a ring around one aimed shot.
        boolean ring = wave % 3 == 2;
        double tilt = (wave + stall.ordinal()) * Math.PI / 5 + (bookseller ? Math.PI / 2 : 0);
        for (int i = -3; i <= 3; i++) {
            double angle = ring ? tilt + (i > 0 ? i - 1 : i) * Math.PI / 3 : tilt;
            double spread = ring ? (i == 0 ? 0 : 0.16) : i * 0.067;
            Vec3 shot = direction.add(right.scale(Math.cos(angle) * spread)).add(up.scale(Math.sin(angle) * spread));
            ItemStack bullet = type.getItemHolder().createStack();
            var properties = type.createDanmakuProperties().withDamage(12).withSpeed(ring ? 0.72f : 0.94f);
            bullet.set(DataComponents.DYED_COLOR, new DyedItemColor(SPECTRUM[(i + 3 + wave) % 7]));
            bullet.set(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), properties);
            var projectile = new DanmakuEntity(this, origin.x, origin.y, origin.z, level, bullet);
            projectile.shoot(shot.x, shot.y, shot.z, properties.actualSpeed(), 0);
            projectile.setDuration(110);
            level.addFreshEntity(projectile);
        }
    }

    @Override public void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        int variant = variant();
        if (variant >= 0) out.putInt("HumanVariant", variant);
        out.putString("MoonbowStall", stall.name().toLowerCase(Locale.ROOT));
        out.putBoolean("MoonbowBookseller", bookseller);
        if (post != null) out.store("MoonbowPost", BlockPos.CODEC, post);
        out.store("MoonbowFacing", Direction.CODEC, facing);
        shop.save(out);
    }

    @Override public void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        var savedRole = in.read("MoonbowBookseller", Codec.BOOL);
        bookseller = savedRole.orElse(false);
        if (savedRole.isEmpty()) getAttribute(Attributes.SCALE).setBaseValue(COUNTER_SCALE);
        in.getInt("HumanVariant").ifPresent(this::setVariant);
        String key = in.getStringOr("MoonbowStall", "red");
        for (Stall value : Stall.values()) if (value.name().equalsIgnoreCase(key)) stall = value;
        post = in.read("MoonbowPost", BlockPos.CODEC).orElse(blockPosition());
        facing = in.read("MoonbowFacing", Direction.CODEC).filter(d -> d.getAxis().isHorizontal()).orElse(Direction.EAST);
        shop.load(in);
    }
}
