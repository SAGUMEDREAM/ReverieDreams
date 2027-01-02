package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuDirector;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.paper.util.Ids;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.resources.Identifier;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.event.world.WorldUnloadEvent;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.block.data.Waterlogged;

/** Real ordinary bullet simulation: one physical hit per logical projectile, no vanilla projectile approximation. */
@SuppressWarnings("UnstableApiUsage")
public final class DanmakuService implements Listener {
    public enum FireStatus { FIRED, COOLDOWN, NOT_DANMAKU, UNSUPPORTED_TRAJECTORY, INVALID_PROPERTIES, DEPLETED }
    public record FireResult(FireStatus status,List<UUID> bullets,int cooldownTicks) {}
    public record BulletSnapshot(UUID id,UUID owner,int age,int duration,int bounces,Location position,Vector velocity,DanmakuRules.Properties properties) {}
    public record Impact(UUID bullet,UUID target,boolean block,Location position,double damage) {}
    /** Straight source entity factory: initial velocity is separate from post-spawn component properties. */
    public record LaunchSpec(DanmakuRules.Properties properties,float initialSpeed,float divergence,float forwardOffset,boolean addOwnerMovement,int lifetimeTicks,boolean velocityFacing) {
        public LaunchSpec(DanmakuRules.Properties properties,float initialSpeed,float divergence,float forwardOffset,boolean addOwnerMovement) {
            this(properties, initialSpeed, divergence, forwardOffset, addOwnerMovement, 200, false);
        }
    }
    private static final NamespacedKey STATE=new NamespacedKey("reverie_dreams","danmaku_projectile");
    private static final NamespacedKey ITEM=new NamespacedKey("reverie_dreams","danmaku_projectile_item");
    private final JavaPlugin plugin;
    private final DanmakuRules rules=new DanmakuRules();
    private final Map<Identifier, DanmakuType> spellTypes = DanmakuTypes.index(rules);
    private final PlayerCasts casts = new PlayerCasts(this);
    private final BoundDanmaku bindings = new BoundDanmaku(this);
    private final Map<UUID,Bullet> bullets=new LinkedHashMap<>();
    private final DanmakuCombat combat = new DanmakuCombat(this);
    private final CombatControls controls = new CombatControls(combat);
    private final GrazeTracker grazes = new GrazeTracker(combat);
    private final ArrayDeque<Impact> impacts=new ArrayDeque<>();
    private final DamageType generic,real,lunar;
    private PendingHit pending;
    private BiPredicate<Entity,Entity> friendly=(owner,target)->false;
    private BukkitTask ticker;

    DanmakuService(JavaPlugin plugin) {
        this.plugin=plugin;
        var registry=RegistryAccess.registryAccess().getRegistry(RegistryKey.DAMAGE_TYPE);
        generic=registry.get(NamespacedKey.fromString(Ids.MOD_ID + ":danmaku_generic"));
        real=registry.get(NamespacedKey.fromString(Ids.MOD_ID + ":danmaku_real"));
        lunar=registry.get(Ids.namespacedKey("lunar_bullet"));
        if(generic==null||real==null||lunar==null) throw new IllegalStateException("Call DanmakuBootstrap.configure from the plugin bootstrap before enabling danmaku");
    }
    void enable() {
        Bukkit.getPluginManager().registerEvents(this,plugin);
        Bukkit.getPluginManager().registerEvents(bindings, plugin);
        Bukkit.getPluginManager().registerEvents(combat, plugin);
        Bukkit.getPluginManager().registerEvents(controls, plugin);
        for(World world:Bukkit.getWorlds()) for(Entity entity:world.getEntities()) if(entity instanceof ItemDisplay display) restore(display);
        ticker=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1,1);
    }
    void disable() {
        if(ticker!=null) ticker.cancel();
        HandlerList.unregisterAll(this);
        HandlerList.unregisterAll(bindings);
        HandlerList.unregisterAll(controls);
        HandlerList.unregisterAll(combat);
        combat.clear();
        casts.clear();
        DanmakuDirector.cancelAll();
        for (Bullet bullet : bullets.values()) {
            if (bullet.flight == null) persist(bullet);
            else bullet.display.remove();
        }
        bullets.clear();grazes.clear();impacts.clear();
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unloadWorld(WorldUnloadEvent event) {
        DanmakuDirector.unload(((CraftWorld) event.getWorld()).getHandle());
    }

    public DanmakuType spellType(Identifier id) { return spellTypes.get(id); }

    public void trackSpell(BaseDanmakuEntity shot, boolean interceptable, int lifetime) {
        thread();
        var owner = shot.getOwner();
        var display = shot.display();
        var velocity = shot.getDanmakuMotion().velocity();
        var bullet = new Bullet(display, owner == null ? null : canonical(owner.getBukkitEntity()).getUniqueId(),
                display.getItemStack(), shot.properties(), new Vector(velocity.x, velocity.y, velocity.z),
                shot.bulletType().id().toString(), 0, 0);
        bullet.flight = new SpellFlight(shot, lifetime);
        bullet.interceptable = interceptable;
        faceVelocity(bullet);
        render(bullet);
        if (bullets.putIfAbsent(display.getUniqueId(), bullet) != null)
            throw new IllegalStateException("Duplicate STG display " + display.getUniqueId());
    }

    public int butterflies(Player caster) {
        thread();
        return PapilioFlight.cast(this, caster);
    }

    public DanmakuCombat combat() { return combat; }
    public CombatControls controls() { return controls; }
    public DanmakuRules rules() { return rules; }
    /** Hook for the future source NPC faction/direct-target implementation; owner exclusion always applies. */
    public void setFriendlyPredicate(BiPredicate<Entity,Entity> predicate) { thread();friendly=Objects.requireNonNull(predicate); }
    public int activeCount() { return bullets.size(); }
    public List<Impact> recentImpacts() { return List.copyOf(impacts); }
    public List<BulletSnapshot> snapshots() {
        thread();
        return bullets.values().stream().map(b -> snapshot(b, b.display.getLocation())).toList();
    }

    private static BulletSnapshot snapshot(Bullet b, Location at) {
        return new BulletSnapshot(b.display.getUniqueId(), b.owner, b.age, b.lifetime(), b.bounces, at, b.base.clone(), b.properties);
    }

    /** Displays have no physical bounds. Use the projectile's scaled collision dimensions from Common. */
    public List<BulletSnapshot> nearby(World world, BoundingBox area) {
        thread();
        var result = new ArrayList<BulletSnapshot>();
        for (var b : bullets.values()) {
            if (b.display.getWorld() != world || !b.display.isValid()) continue;
            var at = b.display.getLocation();
            double radius = .25 * b.properties.collisionScale();
            if (area.overlaps(new BoundingBox(at.getX() - radius, at.getY(), at.getZ() - radius,
                    at.getX() + radius, at.getY() + 2 * radius, at.getZ() + radius)))
                result.add(snapshot(b, at));
        }
        return List.copyOf(result);
    }

    /** Recompute lead at every wave, including the player's current eye height and line of sight. */
    public Location projectileAim(Player player, float speed) {
        return projectileAim(player, player.getEyeLocation(), speed);
    }

    public Location projectileAim(Player player, Location muzzle, float speed) {
        thread();
        return muzzle.clone().setDirection(TrajectoryAim.resolve(this, player, muzzle, null, speed, 1));
    }

    /** The scoped sniper ignores even a direct target. Other firearms use no movement prediction. */
    public Location firearmAim(LivingEntity owner, boolean manual) {
        thread();
        var eye = owner.getEyeLocation();
        if (manual || !(owner instanceof Player player)) return eye;
        return eye.setDirection(TrajectoryAim.firearm(this, player, eye));
    }

    public FireResult fire(Player player, EquipmentSlot hand) {
        thread();
        return fireStack(player, hand, player.getInventory().getItem(hand), null);
    }

    FireResult fireBound(Player player, EquipmentSlot hand, ItemStack host, ItemStack ammo) {
        thread();
        return fireStack(player, hand, ammo, host.clone());
    }

    private FireResult fireStack(Player player, EquipmentSlot hand, ItemStack held, ItemStack host) {
        var type = rules.type(held);
        if (type == null) return new FireResult(FireStatus.NOT_DANMAKU, List.of(), 0);
        DanmakuRules.Properties properties;
        List<UUID> spawned;
        int cooldown;
        try {
            var ranks = rules.upgrades(held);
            cooldown = ranks.cooldown(type.cooldownTicks());
            if (player.hasCooldown(held)) return new FireResult(FireStatus.COOLDOWN, List.of(), cooldown);
            properties = rules.properties(held);
            if (rules.depleted(held, properties)) return new FireResult(FireStatus.DEPLETED, List.of(), 0);
            var trajectory = PlayerTrajectoryType.fromId(properties.templateId());
            var source = trajectory == null ? player.getEyeLocation() : TrajectoryAim.body(player);
            var direction = TrajectoryAim.resolve(this, player, source, trajectory, properties.actualSpeed(), ranks.spreadFactor());
            source.setDirection(direction);
            spawned = launch(player, hand, held, source, source.getPitch(), source.getYaw());
        } catch (RuntimeException malformed) {
            if (!(malformed instanceof IllegalArgumentException || malformed instanceof JsonParseException
                    || malformed instanceof IllegalStateException)) throw malformed;
            return new FireResult(malformed.getMessage() != null && malformed.getMessage().startsWith("Trajectory")
                    ? FireStatus.UNSUPPORTED_TRAJECTORY : FireStatus.INVALID_PROPERTIES, List.of(), 0);
        }
        player.setCooldown(held, cooldown);
        if (!properties.infinite()) wear(player, hand, held, host);
        casts.afterWear(player, hand);
        player.getWorld().playSound(player.getLocation(), Ids.MOD_ID + ":fire", SoundCategory.NEUTRAL, 1, 1);
        if (hand == EquipmentSlot.HAND) player.swingMainHand(); else player.swingOffHand();
        return new FireResult(FireStatus.FIRED, spawned, cooldown);
    }

    /** Trusted launcher for NPC/source integrations and server QA. It does not debit a player's inventory/cooldown. */
    public List<UUID> launch(LivingEntity owner,ItemStack item,Location origin,float pitch,float yaw) {
        return launch(owner, null, item, origin, pitch, yaw);
    }

    private List<UUID> launch(LivingEntity owner, EquipmentSlot hand, ItemStack item, Location origin, float pitch, float yaw) {
        thread();DanmakuRules.Type type=rules.type(item);if(type==null) throw new IllegalArgumentException("Not an ordinary danmaku");
        DanmakuRules.Properties p=rules.properties(item);
        if(!Float.isFinite(p.actualSpeed())||!Float.isFinite(p.damage())||!Float.isFinite(p.scale())||p.damage()<0
                ||damageType(p.damageType())==null) throw new IllegalArgumentException("Invalid danmaku properties");
        var ranks = rules.upgrades(item);
        var trajectory = PlayerTrajectoryType.fromId(p.templateId());
        if (trajectory != null)
            return casts.launch(owner, hand, item, origin, pitch, yaw, trajectory, p, ranks.cooldown(type.cooldownTicks()));
        var config = rules.trajectory(item);
        List<DanmakuMath.Shot> shots = new ArrayList<>();
        for (int i = 0; i < Math.min(64, p.count()) && shots.size() < 64; i++) {
            float angle = yaw + (ranks.split() > 0 && p.count() > 1 ? ranks.yawOffset(i) : 0);
            var lane = DanmakuMath.volley(p.templateId(), pitch, angle, config, 1);
            shots.addAll(lane.subList(0, Math.min(64 - shots.size(), lane.size())));
        }
        List<UUID> ids=new ArrayList<>();List<Bullet> created=new ArrayList<>();
        try {
            for(var shot:shots) {
                Vector offset=new Vector(shot.offset().x(),shot.offset().y(),shot.offset().z());
                Location position=origin.clone().add(offset);World world=position.getWorld();
                if(!world.isChunkLoaded(position.getBlockX()>>4,position.getBlockZ()>>4)) continue;
                var v=DanmakuMath.velocity(shot,p.actualSpeed(),ThreadLocalRandom.current(),ranks.spreadFactor());
                // Preserve default DanmakuMotionState's zero/near-zero velocity fallback to the projectile look vector.
                if(v.length()<.0001) {double n=v.length();v=n<1e-8?new DanmakuMath.V(0,0,1):new DanmakuMath.V(-v.x()/n,-v.y()/n,v.z()/n);}
                ItemDisplay display=world.spawn(position,ItemDisplay.class,entity->{entity.setPersistent(true);entity.setGravity(false);entity.setInvulnerable(true);entity.setItemStack(item.asOne());entity.setTeleportDuration(1);entity.setInterpolationDuration(1);entity.setViewRange(2);entity.setBrightness(new Display.Brightness(15,15));});
                Bullet bullet=new Bullet(display,owner==null?null:canonical(owner).getUniqueId(),item.asOne(),p,new Vector(v.x(),v.y(),v.z()),type.id(),shot.pitch(),shot.yaw());
                created.add(bullet);render(bullet);persist(bullet);ids.add(display.getUniqueId());
            }
        } catch(RuntimeException failure) { for(Bullet bullet:created) bullet.display.remove();throw failure; }
        for(Bullet bullet:created) bullets.put(bullet.display.getUniqueId(),bullet);
        return List.copyOf(ids);
    }

    /**
     * Trusted single-entity source integration. Keeps the same default motion, zero gravity and source lifetime.
     * Vanilla visual items are allowed: WeaponOfTheMoon actually uses a copper nugget, not a registered bullet item.
     * Does not use an item template, debit inventory, set cooldown or invent acceleration from property metadata.
     */
    public UUID launchOne(LivingEntity owner,ItemStack item,Location origin,float pitch,float yaw,LaunchSpec spec) {
        return launchOne(owner, item, origin, pitch, yaw, spec, ShotEffect.Basic.ORDINARY);
    }

    public UUID launchOne(LivingEntity owner, ItemStack item, Location origin, float pitch, float yaw,
                          LaunchSpec spec, ShotEffect effect) {
        thread();Objects.requireNonNull(spec);Objects.requireNonNull(item);Objects.requireNonNull(effect);var p=spec.properties();
        validateSpec(spec);if(!Float.isFinite(pitch)||!Float.isFinite(yaw))throw new IllegalArgumentException("Invalid source angles");
        var direction = DanmakuMath.direction(pitch, yaw);
        var world = origin.getWorld();
        if (!TrajectoryAim.loaded(origin)) return null;
        var position = origin.clone().add(direction.x() * spec.forwardOffset(), direction.y() * spec.forwardOffset(),
                direction.z() * spec.forwardOffset());
        if (spec.forwardOffset() != 0 && owner instanceof Player) {
            // SpellCover.muzzle clips the forward offset to 0.2 blocks in front of the first solid face.
            if (!TrajectoryAim.loaded(origin, position.toVector())) position = origin.clone();
            else {
                Vector ray = position.toVector().subtract(origin.toVector());
                double length = ray.length();
                if (length > 1e-4) {
                    var wall = world.rayTraceBlocks(origin, ray.normalize(), length, FluidCollisionMode.NEVER, true);
                    if (wall != null) {
                        double distance = wall.getHitPosition().distance(origin.toVector());
                        if (distance < length) position = origin.clone().add(ray.multiply(Math.max(0, distance - .2)));
                    }
                }
            }
        }
        if (!TrajectoryAim.loaded(position)) return null;
        var random=ThreadLocalRandom.current();double spread=.0172275*spec.divergence();var v=direction.normal().add(new DanmakuMath.V((random.nextDouble()-random.nextDouble())*spread,(random.nextDouble()-random.nextDouble())*spread,(random.nextDouble()-random.nextDouble())*spread)).scale(spec.initialSpeed());
        Vector velocity=new Vector(v.x(),v.y(),v.z());if(spec.addOwnerMovement()&&owner!=null){var moving=owner.getVelocity();velocity.add(new Vector(moving.getX(),owner.isOnGround()?0:moving.getY(),moving.getZ()));}
        // Default MotionState clamps displacement to16 per tick; retain this without changing the old11-type path.
        if(velocity.lengthSquared()>256)velocity.normalize().multiply(16);
        // Projectile sets its initial look BEFORE shootFromRotation adds owner movement.
        // If those vectors cancel, MotionState falls back to that original look, not the owner's residual vector.
        if(velocity.length()<.0001){double n=v.length();velocity=n<1e-8?new Vector(0,0,1):new Vector(-v.x()/n,-v.y()/n,v.z()/n);}
        // Source bullet updateRotation derives the display look from the final delta, including owner movement.
        float facingPitch=pitch,facingYaw=yaw;
        if(spec.velocityFacing()){double horizontal=Math.hypot(velocity.getX(),velocity.getZ());if(horizontal>1.0E-8D)facingYaw=(float)Math.toDegrees(Math.atan2(-velocity.getX(),velocity.getZ()));facingPitch=(float)Math.toDegrees(Math.atan2(-velocity.getY(),horizontal));}
        var display=world.spawn(position,ItemDisplay.class,entity->{entity.setPersistent(true);entity.setGravity(false);entity.setInvulnerable(true);entity.setItemStack(item.asOne());entity.setTeleportDuration(1);entity.setInterpolationDuration(1);entity.setViewRange(2);entity.setBrightness(new Display.Brightness(15,15));});
        if(!display.isValid())return null;
        var type=rules.type(item);var custom=CraftEngineItems.getCustomItemId(item);String identity=type!=null?type.id():custom==null?item.getType().getKey().asString():custom.asString();
        var bullet=new Bullet(display,owner==null?null:canonical(owner).getUniqueId(),item.asOne(),p,velocity,identity,facingPitch,facingYaw,spec);
        bullet.effect = effect;
        try{render(bullet);persist(bullet);bullets.put(display.getUniqueId(),bullet);return display.getUniqueId();}catch(RuntimeException failure){display.remove();throw failure;}
    }
    /** Explicit opt-in for the source spawner's interceptable flag. Gun rounds and other shots stay protected. */
    public UUID launchInterceptable(LivingEntity owner, ItemStack item, Location origin, float pitch, float yaw,
                                    LaunchSpec spec) {
        if (rules.type(item) == null) throw new IllegalArgumentException("Expected ordinary danmaku");
        UUID id = launchOne(owner, item, origin, pitch, yaw, spec);
        if (id != null) {
            var bullet = bullets.get(id);
            bullet.interceptable = true;
            persist(bullet);
        }
        return id;
    }

    UUID spawnPlayerShot(Entity owner, ItemStack item, Location start, DanmakuRules.Properties properties,
                         DanmakuMath.V velocity, ShotFlight flight) {
        if (!TrajectoryAim.loaded(start)) return null;
        var type = Objects.requireNonNull(rules.type(item));
        var vector = PlayerFlight.vector(velocity);
        vector.checkFinite();
        if (!Float.isFinite(properties.damage()) || properties.damage() < 0)
            throw new IllegalArgumentException("Invalid trajectory damage");
        var display = start.getWorld().spawn(start, ItemDisplay.class, entity -> {
            entity.setPersistent(false);
            entity.setGravity(false);
            entity.setInvulnerable(true);
            entity.setItemStack(item.asOne());
            entity.setTeleportDuration(1);
            entity.setInterpolationDuration(1);
            entity.setViewRange(2);
            entity.setBrightness(new Display.Brightness(15, 15));
        });
        if (!display.isValid()) return null;
        var bullet = new Bullet(display, owner == null ? null : canonical(owner).getUniqueId(), item.asOne(),
                properties, vector, type.id(), 0, 0);
        bullet.flight = flight;
        try {
            faceVelocity(bullet);
            render(bullet);
            bullets.put(display.getUniqueId(), bullet);
            return display.getUniqueId();
        } catch (RuntimeException failure) {
            display.remove();
            throw failure;
        }
    }

    private static void faceVelocity(Bullet bullet) {
        var velocity = bullet.base;
        if (velocity.lengthSquared() < 1e-8) return;
        double horizontal = Math.hypot(velocity.getX(), velocity.getZ());
        if (horizontal > 1e-8) bullet.yaw = (float) Math.toDegrees(Math.atan2(-velocity.getX(), velocity.getZ()));
        bullet.pitch = (float) Math.toDegrees(Math.atan2(-velocity.getY(), horizontal));
    }

    private void validateSpec(LaunchSpec spec){var p=Objects.requireNonNull(spec.properties());if(!Float.isFinite(spec.initialSpeed())||spec.initialSpeed()<0||spec.initialSpeed()>16||!Float.isFinite(spec.divergence())||spec.divergence()<0||spec.divergence()>180||!Float.isFinite(spec.forwardOffset())||Math.abs(spec.forwardOffset())>16||spec.lifetimeTicks()<1||spec.lifetimeTicks()>72000
            ||!Float.isFinite(p.actualSpeed())||!Float.isFinite(p.damage())||p.damage()<0||!Float.isFinite(p.scale())||!Float.isFinite(p.acceleration())||!Float.isFinite(p.hitboxScale())||damageType(p.damageType())==null)throw new IllegalArgumentException("Invalid explicit source launch properties");}

    private void wear(Player player, EquipmentSlot hand, ItemStack item, ItemStack host) {
        if (player.getGameMode() == GameMode.CREATIVE || item.getItemMeta().isUnbreakable()) return;
        if (ThreadLocalRandom.current().nextInt(item.getEnchantmentLevel(Enchantment.UNBREAKING) + 1) != 0) return;
        var before = item.clone();
        var event = new PlayerItemDamageEvent(player, item.clone(), 1, 1);
        Bukkit.getPluginManager().callEvent(event);
        var expected = host == null ? before : host;
        if (event.isCancelled() || event.getDamage() <= 0 || !expected.equals(player.getInventory().getItem(hand))) return;
        ItemStack result = rules.afterWear(before, event.getDamage());
        player.getInventory().setItem(hand, host == null ? result : BoundDanmaku.with(host, result, rules));
        if (result == null) Bukkit.getPluginManager().callEvent(new PlayerItemBreakEvent(player, before));
    }

    private void tick() {
        var active = List.copyOf(bullets.values());
        casts.tick();
        DanmakuDirector.tick();
        for (Bullet bullet : active) {
            if (!bullet.display.isValid() || bullet.display.isDead()) {
                bullets.remove(bullet.display.getUniqueId());
                casts.forget(bullet.owner, bullet.display.getUniqueId());
                continue;
            }
            if(Bukkit.getServer().getServerTickManager().isFrozen(bullet.display)) continue;
            Location start=bullet.display.getLocation();
            Entity owner = bullet.owner == null ? null : Bukkit.getEntity(bullet.owner);
            if (bullet.flight != null) {
                if (!bullet.flight.advance(this, bullet, owner, start)) { remove(bullet, false); continue; }
                faceVelocity(bullet);
            }
            boolean water=start.getBlock().getType()==Material.WATER||start.getBlock().getType()==Material.BUBBLE_COLUMN
                    ||start.getBlock().getBlockData() instanceof Waterlogged wet&&wet.isWaterlogged();
            Vector delta=bullet.base.clone().multiply(water?.8f:.99f);
            Location end=start.clone().add(delta);
            if (!TrajectoryAim.loaded(start, end.toVector())) {
                if (bullet.flight != null) remove(bullet, false);
                else persist(bullet);
                continue;
            }
            if(owner instanceof LivingEntity living&&living.isDead()) { if(++bullet.ownerDeadTicks>=20) {remove(bullet,true);continue;} }
            else bullet.ownerDeadTicks=0;
            double length=delta.length();RayTraceResult block=null,entity=null;
            if(length>1e-8) {
                Vector direction=delta.clone().normalize();
                block=start.getWorld().rayTraceBlocks(start,direction,length,FluidCollisionMode.NEVER,true);
                double bound=block==null?length:block.getHitPosition().distance(start.toVector());
                // Entity.baseTick increments tickCount before vanilla ProjectileUtil performs this scan.
                entity=start.getWorld().rayTraceEntities(start,direction,bound,DanmakuMath.hitMargin(bullet.age+1,bullet.properties.collisionScale()),target->canHit(bullet,owner,target,start,delta));
            }
            if (bullet.flight != null && length > 1e-8) {
                var obstruction = entity != null ? entity : block;
                double bound = obstruction == null ? length : obstruction.getHitPosition().distance(start.toVector());
                var intercepted = bullet.flight.intercept(this, bullets.values(), owner, start, delta.clone().normalize(), bound);
                if (intercepted != null) {
                    cancel(intercepted);
                    remove(bullet, false);
                    continue;
                }
            }
            var obstruction = entity != null ? entity : block;
            var stop = obstruction == null ? end : obstruction.getHitPosition().toLocation(start.getWorld());
            grazes.scan(bullet, owner, start, stop, entity == null ? null : entity.getHitEntity());
            if(entity!=null&&entity.getHitEntity()!=null) { hitEntity(bullet,owner,entity,delta);continue; }
            if(block!=null&&block.getHitBlock()!=null) { hitBlock(bullet,block,delta);continue; }
            bullet.display.teleport(end);bullet.age++;
            bullet.roll += bullet.flight == null ? -Math.toRadians(15) * delta.lengthSquared() : bullet.flight.rollChange(delta);
            if(bullet.age>=bullet.lifetime()) {remove(bullet,true);continue;}
            if (bullet.flight != null) bullet.flight.trail(bullet, end, delta);
            else if (bullet.age % 3 == 0) ShotFlight.snow(end, delta);
            render(bullet);persist(bullet);
        }
        combat.tick();
    }
    private boolean canHit(Bullet bullet,Entity owner,Entity target,Location start,Vector delta) {
        if(!(target instanceof LivingEntity)||target.isDead()||!target.isValid()||target instanceof Player player&&player.getGameMode()==GameMode.SPECTATOR) return false;
        Entity normalized=canonical(target);
        if (!(normalized instanceof LivingEntity living) || normalized.getUniqueId().equals(bullet.owner)) return false;
        if (!bullet.effect.accepts(living)) return false;
        if (living instanceof Player player && !combat.canHit(player, start, delta, .25 * bullet.properties.collisionScale()))
            return false;
        return bullet.flight != null ? bullet.flight.canHit(this, owner, living) : owner == null || !friendly.test(owner, normalized);
    }

    public boolean allied(Entity owner, Entity target) {
        if (owner == null) return false;
        if (owner == target || friendly.test(owner, target)) return true;
        var scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        var team = scoreboard.getEntryTeam(owner instanceof Player player ? player.getName() : owner.getUniqueId().toString());
        return team != null && team.hasEntry(target instanceof Player player ? player.getName() : target.getUniqueId().toString());
    }
    static Entity canonical(Entity entity) {
        var mod=ReverieDreamsPlugin.getMod();
        if(mod!=null) {
            try { var id=mod.getNPC().service().canonicalId(entity);if(id.isPresent()) {Entity carrier=Bukkit.getEntity(id.get());if(carrier!=null)return carrier;} }
            catch(IllegalStateException notEnabled) { /* Explicit NPC module shutdown; the original entity remains usable. */ }
        }
        return entity;
    }
    private void hitEntity(Bullet bullet, Entity owner, RayTraceResult result, Vector delta) {
        var target = canonical(result.getHitEntity());
        var at = result.getHitPosition().toLocation(bullet.display.getWorld());
        if (!(target instanceof LivingEntity living)) { remove(bullet, false); return; }
        var damageType = switch (bullet.type) {
            case Ids.MOD_ID + ":lunar_bullet_standard", Ids.MOD_ID + ":lunar_bullet_sniper",
                    Ids.MOD_ID + ":lunar_bullet_pellet" -> lunar;
            default -> damageType(bullet.properties.damageType());
        };
        if (damageType == null) { remove(bullet, false); return; }
        boolean pierce = bullet.flight != null && bullet.flight.mayPierce(this, owner, living);
        float amount = bullet.effect.damage(bullet.properties.damage(), living, owner instanceof Player, bullet.type);
        var source = DamageSource.builder(damageType).withDirectEntity(bullet.display);
        if (owner != null) source.withCausingEntity(owner);
        double dealt = damage(living, bullet, source.build(), amount);
        record(new Impact(bullet.display.getUniqueId(), target.getUniqueId(), false, at, dealt));
        if (dealt > 0) bullet.effect.hit(living);
        if (pierce && bullet.display.isValid() && (dealt > 0 || bullet.flight instanceof SpellFlight) && ++bullet.age < bullet.lifetime()) {
            bullet.flight.pierce(bullet, living, at, delta);
        } else remove(bullet, false);
    }

    // Observe only the synchronous native hit for this projectile. Damage handlers may cause nested hits.
    private static final class PendingHit {
        final LivingEntity victim;
        final Entity projectile;
        EntityDamageEvent event;

        PendingHit(LivingEntity victim, Entity projectile) {
            this.victim = victim;
            this.projectile = projectile;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void observeDamage(EntityDamageEvent event) {
        if (pending != null && pending.victim.equals(event.getEntity())
                && pending.projectile.equals(event.getDamageSource().getDirectEntity())) pending.event = event;
    }

    private double damage(LivingEntity target, Bullet bullet, DamageSource source, float amount) {
        if (!(amount > 0) || !Float.isFinite(amount)) return 0;
        double health = target.getHealth(), absorption = target.getAbsorptionAmount();
        var outer = pending;
        pending = new PendingHit(target, bullet.display);
        try {
            target.damage(amount, source);
            var hit = pending.event;
            if (hit != null && hit.isCancelled()) return 0;
            // A totem or death protection may already have restored health before damage() returns.
            double lost = hit != null && hit.getFinalDamage() >= health ? health : Math.max(0, health - target.getHealth());
            return lost + Math.max(0, absorption - target.getAbsorptionAmount());
        } finally {
            pending = outer;
        }
    }

    private void hitBlock(Bullet bullet,RayTraceResult result,Vector velocity) {
        Location at=result.getHitPosition().toLocation(bullet.display.getWorld());
        record(new Impact(bullet.display.getUniqueId(),null,true,at,0));
        if (bullet.flight != null) {
            if (!bullet.flight.hitBlock(bullet, result, velocity) || ++bullet.age >= bullet.lifetime()) remove(bullet, false);
            else { faceVelocity(bullet); render(bullet); }
            return;
        }
        boolean note=bullet.type.equals(Ids.MOD_ID + ":note");
        if(note)at.getWorld().playSound(at,Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.BLOCKS,1,1);
        if(note&&++bullet.bounces<=5&&result.getHitBlockFace()!=null) {
            Vector normal=result.getHitBlockFace().getDirection();Vector reflection=velocity.clone().subtract(normal.clone().multiply(2*velocity.dot(normal))).multiply(.8);
            // The source constructs a fresh reflected entity: its per-entity graze/death-observation state resets too.
            bullet.base=reflection;bullet.age=0;bullet.roll=0;bullet.grazers=null;bullet.ownerDeadTicks=0;
            bullet.yaw=(float)Math.toDegrees(Math.atan2(reflection.getX(),reflection.getZ()));
            bullet.pitch=(float)Math.toDegrees(Math.atan2(reflection.getY(),Math.hypot(reflection.getX(),reflection.getZ())));
            bullet.display.teleport(at.clone().add(normal.multiply(.35)));
            render(bullet);persist(bullet);
        } else remove(bullet,false);
        int particles=Math.min(64,(int)(bullet.properties.damage()*velocity.length())*4);
        if(particles>0)at.getWorld().spawnParticle(Particle.BLOCK,at,particles,1,1,1,.25,result.getHitBlock().getBlockData());
    }
    private void record(Impact impact) { impacts.addLast(impact);while(impacts.size()>128)impacts.removeFirst(); }
    private DamageType damageType(String id) {
        if(id.equals(Ids.MOD_ID + ":danmaku_generic"))return generic;
        if(id.equals(Ids.MOD_ID + ":danmaku_real"))return real;
        NamespacedKey key=NamespacedKey.fromString(id);
        return key==null?null:RegistryAccess.registryAccess().getRegistry(RegistryKey.DAMAGE_TYPE).get(key);
    }
    /** Item displays carry no native velocity. Resolve one tracked round without scanning every world. */
    public boolean dispel(UUID id, UUID defender, Predicate<Vector> incoming) {
        thread();
        Bullet bullet = bullets.get(id);
        if (bullet == null || defender.equals(bullet.owner) || !incoming.test(bullet.base.clone())) return false;
        remove(bullet, false);
        return true;
    }

    public boolean cancel(UUID id) { thread();Bullet bullet=bullets.get(id);if(bullet==null)return false;remove(bullet,true);return true; }
    private void remove(Bullet bullet,boolean particle) {
        if(bullets.remove(bullet.display.getUniqueId())==null)return;
        casts.forget(bullet.owner, bullet.display.getUniqueId());
        if(particle)bullet.display.getWorld().spawnParticle(Particle.SNOWFLAKE,bullet.display.getLocation(),1,0,0,0,0);
        bullet.display.remove();
    }
    private void render(Bullet bullet) {
        float scale=bullet.properties.scale()*.85f;Quaternionf rotation=new Quaternionf();
        if(bullet.properties.tile()) {
            bullet.display.setBillboard(Display.Billboard.CENTER);bullet.display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);rotation.rotateY((float)Math.PI);
            if(bullet.type.equals(Ids.MOD_ID + ":star")||bullet.properties.templateId().equals(Ids.MOD_ID + ":star"))rotation.rotateZ((float)bullet.roll);
        } else {
            bullet.display.setBillboard(Display.Billboard.FIXED);bullet.display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            rotation.rotateY((float)Math.toRadians(bullet.yaw-90)).rotateZ((float)Math.toRadians(bullet.pitch)).rotateX((float)Math.PI/2).rotateZ(-(float)Math.PI/2);
            if(bullet.explicit!=null&&bullet.explicit.velocityFacing()){bullet.display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);rotation=new Quaternionf().rotateY((float)Math.toRadians(-bullet.yaw)).rotateX((float)Math.toRadians(bullet.pitch));}
        }
        bullet.display.setTransformation(new Transformation(new Vector3f(0,bullet.properties.tile()?.25f*scale:0,0),rotation,new Vector3f(scale),new Quaternionf()));
    }
    public record Graze(UUID projectile, UUID viewer, int tick, double x, double y, double z, boolean audible) {}
    public List<Graze> recentGrazes() { thread(); return grazes.recent(); }
    private void persist(Bullet bullet) {
        if (bullet.flight != null) return;
        JsonObject data=new JsonObject();data.addProperty("schema",1);if(bullet.owner!=null)data.addProperty("owner",bullet.owner.toString());
        data.add("properties",DanmakuRules.encode(bullet.properties));data.addProperty("type",bullet.type);data.addProperty("x",bullet.base.getX());data.addProperty("y",bullet.base.getY());data.addProperty("z",bullet.base.getZ());
        data.addProperty("age",bullet.age);data.addProperty("bounces",bullet.bounces);data.addProperty("roll",bullet.roll);data.addProperty("pitch",bullet.pitch);data.addProperty("yaw",bullet.yaw);data.addProperty("ownerDeadTicks",bullet.ownerDeadTicks);
        bullet.effect.save(data);
        if (bullet.interceptable) data.addProperty("interceptable", true);
        if(bullet.explicit!=null){var extra=new JsonObject();extra.addProperty("schema",1);extra.addProperty("initial_speed",bullet.explicit.initialSpeed());extra.addProperty("divergence",bullet.explicit.divergence());extra.addProperty("forward_offset",bullet.explicit.forwardOffset());extra.addProperty("owner_movement",bullet.explicit.addOwnerMovement());extra.addProperty("lifetime",bullet.explicit.lifetimeTicks());extra.addProperty("velocity_facing",bullet.explicit.velocityFacing());data.add("launch_spec",extra);}
        bullet.display.getPersistentDataContainer().set(STATE,PersistentDataType.STRING,data.toString());
        if(!bullet.display.getPersistentDataContainer().has(ITEM,PersistentDataType.BYTE_ARRAY))bullet.display.getPersistentDataContainer().set(ITEM,PersistentDataType.BYTE_ARRAY,bullet.item.serializeAsBytes());
    }
    private void restore(ItemDisplay display) {
        String encoded=display.getPersistentDataContainer().get(STATE,PersistentDataType.STRING);if(encoded==null||bullets.containsKey(display.getUniqueId()))return;
        try {
            JsonObject data=JsonParser.parseString(encoded).getAsJsonObject();if(data.get("schema").getAsInt()!=1)throw new IllegalArgumentException("Unknown projectile schema");
            ItemStack item=ItemStack.deserializeBytes(Objects.requireNonNull(display.getPersistentDataContainer().get(ITEM,PersistentDataType.BYTE_ARRAY)));
            LaunchSpec explicit=null;DanmakuRules.Properties properties;
            if(data.has("launch_spec")){var extra=data.getAsJsonObject("launch_spec");if(extra.get("schema").getAsInt()!=1)throw new IllegalArgumentException("Unknown explicit launch schema");var value=data.getAsJsonObject("properties");
                properties=new DanmakuRules.Properties(value.get("templateId").getAsString(),value.get("count").getAsInt(),value.get("damage").getAsFloat(),value.has("damage_type")?value.get("damage_type").getAsString():"reverie_dreams:danmaku_generic",value.get("scale").getAsFloat(),value.get("speed").getAsFloat(),value.get("acceleration").getAsFloat(),value.get("tile").getAsBoolean(),value.get("infinite").getAsBoolean(),value.has("speed_version")?value.get("speed_version").getAsInt():0,value.has("hitbox_scale")?value.get("hitbox_scale").getAsFloat():-1);
                explicit=new LaunchSpec(properties,extra.get("initial_speed").getAsFloat(),extra.get("divergence").getAsFloat(),extra.get("forward_offset").getAsFloat(),extra.get("owner_movement").getAsBoolean(),extra.has("lifetime")?extra.get("lifetime").getAsInt():200,extra.has("velocity_facing")&&extra.get("velocity_facing").getAsBoolean());validateSpec(explicit);
                var type=rules.type(item);var custom=CraftEngineItems.getCustomItemId(item);String identity=type!=null?type.id():custom==null?item.getType().getKey().asString():custom.asString();if(!identity.equals(data.get("type").getAsString()))throw new IllegalArgumentException("Saved visual identity mismatch");
            }else{item.editMeta(meta->meta.getPersistentDataContainer().set(DanmakuRules.PROPERTIES,PersistentDataType.STRING,data.getAsJsonObject("properties").toString()));properties=rules.properties(item);}
            Bullet bullet=new Bullet(display,data.has("owner")?UUID.fromString(data.get("owner").getAsString()):null,item,properties,new Vector(data.get("x").getAsDouble(),data.get("y").getAsDouble(),data.get("z").getAsDouble()),data.get("type").getAsString(),data.get("pitch").getAsFloat(),data.get("yaw").getAsFloat(),explicit);
            bullet.interceptable = data.has("interceptable") && data.get("interceptable").getAsBoolean();
            bullet.age=data.get("age").getAsInt();bullet.bounces=data.get("bounces").getAsInt();bullet.roll=data.get("roll").getAsDouble();
            bullet.ownerDeadTicks=data.has("ownerDeadTicks")?data.get("ownerDeadTicks").getAsInt():0;
            if(bullet.age<0||bullet.age>=bullet.lifetime()||bullet.bounces<0||bullet.bounces>5||!Double.isFinite(bullet.base.lengthSquared())
                    ||!Float.isFinite(bullet.properties.actualSpeed())||!Float.isFinite(bullet.properties.damage())||bullet.properties.damage()<0
                    ||!Float.isFinite(bullet.properties.scale())||!Double.isFinite(bullet.roll)||!Float.isFinite(bullet.pitch)||!Float.isFinite(bullet.yaw)
                    ||damageType(bullet.properties.damageType())==null)throw new IllegalArgumentException("Invalid saved projectile state");
            bullet.effect = ShotEffect.restore(data, bullets.values());
            render(bullet);bullets.put(display.getUniqueId(),bullet);
        } catch(RuntimeException bad) {plugin.getSLF4JLogger().error("Danmaku projectile {} preserved without activation",display.getUniqueId(),bad);}
    }
    @EventHandler public void load(EntitiesLoadEvent event) {for(Entity entity:event.getEntities())if(entity instanceof ItemDisplay display)restore(display);}
    @EventHandler public void unload(EntitiesUnloadEvent event) {
        for (var entity : event.getEntities()) {
            var bullet = bullets.remove(entity.getUniqueId());
            if (bullet == null) continue;
            casts.forget(bullet.owner, entity.getUniqueId());
            if (bullet.flight == null) persist(bullet);
            else bullet.display.remove();
        }
    }
    @EventHandler public void quit(PlayerQuitEvent event) {
        casts.cancel(event.getPlayer().getUniqueId());
        grazes.quit(event.getPlayer().getUniqueId());
        combat.quit(event.getPlayer());
    }
    @EventHandler(ignoreCancelled = true) public void switchSlot(PlayerItemHeldEvent event) {
        casts.cancel(event.getPlayer().getUniqueId());
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void swap(PlayerSwapHandItemsEvent event) {
        casts.cancel(event.getPlayer().getUniqueId());
    }
    private static void thread() {if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Danmaku requires the Paper main thread");}
    static final class Bullet {
        final ItemDisplay display;final UUID owner;final ItemStack item;DanmakuRules.Properties properties;String type;
        ShotFlight flight;
        ShotEffect effect = ShotEffect.Basic.ORDINARY;
        boolean interceptable;
        final LaunchSpec explicit;
        Vector base;int age,bounces,ownerDeadTicks;double roll;float pitch,yaw;
        // Common stores graze marks on the living projectile only, never in its serialized state.
        Set<UUID> grazers;

        boolean markGrazed(UUID viewer) {
            if (grazers == null) grazers = new HashSet<>();
            return grazers.add(viewer);
        }

        int lifetime(){return flight != null ? flight.lifetime() : explicit==null?200:explicit.lifetimeTicks();}
        Bullet(ItemDisplay display,UUID owner,ItemStack item,DanmakuRules.Properties properties,Vector base,String type,float pitch,float yaw){this(display,owner,item,properties,base,type,pitch,yaw,null);}
        Bullet(ItemDisplay display,UUID owner,ItemStack item,DanmakuRules.Properties properties,Vector base,String type,float pitch,float yaw,LaunchSpec explicit){this.display=display;this.owner=owner;this.item=item;this.properties=properties;this.base=base;this.type=type;this.pitch=pitch;this.yaw=yaw;this.explicit=explicit;}
    }
}
