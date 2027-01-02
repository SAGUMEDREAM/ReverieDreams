package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.phys.AABB;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.craftbukkit.entity.CraftPig;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

import java.util.UUID;

import static org.bukkit.persistence.PersistentDataType.BYTE_ARRAY;
import static org.bukkit.persistence.PersistentDataType.INTEGER;
import static org.bukkit.persistence.PersistentDataType.STRING;

/** The carrier owns the original stack. The visible holder is disposable and never contains the stack. */
final class BroomRide {
    private static final NamespacedKey OWNER = Ids.namespacedKey("broom_owner");
    private static final NamespacedKey STACK = Ids.namespacedKey("broom_item");
    private static final NamespacedKey DAMAGE_TICK = Ids.namespacedKey("broom_damage_tick");
    private static final int WEAR_INTERVAL = 40;
    private final UUID owner;
    private final Pig pig;
    private final BroomFlight flight = new BroomFlight();
    private final net.minecraft.world.item.ItemStack stack;
    private ItemDisplay display;
    private boolean mounted, returning;
    private float lastYaw = Float.NaN;
    private int damageTick;

    static BroomRide create(Pig body, Player owner, ItemStack item) {
        var data = body.getPersistentDataContainer();
        data.set(OWNER, STRING, owner.getUniqueId().toString());
        data.set(STACK, BYTE_ARRAY, item.serializeAsBytes());
        data.set(DAMAGE_TICK, INTEGER, 0);
        var ride = new BroomRide(body, owner.getUniqueId(), item);
        body.setHealth(40);
        return ride;
    }

    static boolean marked(Pig pig) {
        return pig.getPersistentDataContainer().has(STACK);
    }

    static BroomRide restore(Pig pig) {
        var data = pig.getPersistentDataContainer();
        var item = ItemStack.deserializeBytes(data.get(STACK, BYTE_ARRAY));
        if (item.getAmount() != 1 || !MagicBrooms.ID.equals(SpecialWeaponsModule.id(item)))
            throw new IllegalArgumentException("Invalid broom stack");
        return new BroomRide(pig, UUID.fromString(data.get(OWNER, STRING)), item);
    }

    private BroomRide(Pig body, UUID owner, ItemStack item) {
        pig = body;
        this.owner = owner;
        stack = CraftItemStack.asNMSCopy(item);
        damageTick = Math.clamp(pig.getPersistentDataContainer().getOrDefault(DAMAGE_TICK, INTEGER, 0), 0, WEAR_INTERVAL - 1);
        pig.setAdult();
        pig.setAgeLock(true);
        pig.setBreed(false);
        pig.setInvisible(true);
        pig.setSilent(true);
        pig.setPersistent(true);
        pig.setRemoveWhenFarAway(false);
        pig.setCanPickupItems(false);
        pig.setGravity(true);
        pig.setAI(true);
        pig.setAware(true);
        var handle = ((CraftPig) pig).getHandle();
        handle.goalSelector.removeAllGoals(goal -> !(goal instanceof FloatGoal));
        pig.getAttribute(Attribute.SCALE).setBaseValue(.8 / .9);
        pig.getAttribute(Attribute.MAX_HEALTH).setBaseValue(40);
        pig.getAttribute(Attribute.KNOCKBACK_RESISTANCE).setBaseValue(1);
        pig.getAttribute(Attribute.MOVEMENT_SPEED).setBaseValue(.25);
        if (pig.getAttribute(Attribute.FLYING_SPEED) == null) pig.registerAttribute(Attribute.FLYING_SPEED);
        pig.getAttribute(Attribute.FLYING_SPEED).setBaseValue(.15);
        handle.setBoundingBox(bounds(pig.getLocation()));
    }

    private static AABB bounds(Location at) {
        return new AABB(at.getX() - .4, at.getY(), at.getZ() - .4, at.getX() + .4, at.getY() + 1, at.getZ() + .4);
    }

    boolean permits(Player player) { return owner.equals(player.getUniqueId()); }

    boolean tick() {
        if (!pig.isValid() || pig.isDead()) return false;
        if (!pig.isTicking()) return true;
        if (stack.isEmpty() || stack.isBroken()) {
            pig.remove();
            return false;
        }
        if (!pig.isInvisible()) pig.setInvisible(true);
        var body = ((CraftPig) pig).getHandle();
        body.fallDistance = 0;
        body.setBoundingBox(bounds(pig.getLocation()));
        var passengers = pig.getPassengers();
        if (passengers.size() == 1 && passengers.getFirst() instanceof Player player && permits(player)
                && player.isOnline() && !player.isDead()) {
            if (!mounted) {
                mounted = true;
                pig.setGravity(false);
                pig.setAI(false);
            }
            var rider = ((CraftPlayer) player).getHandle();
            flight.ride(body, rider);
            if (!pig.isValid()) return false;
            if (rider.getVehicle() == body && !rider.hasInfiniteMaterials() && stack.isDamageableItem()) {
                if (++damageTick >= WEAR_INTERVAL) {
                    damageTick = 0;
                    stack.hurtAndBreak(1, (ServerLevel) body.level(), null, unused ->
                            pig.getWorld().playSound(pig, Sound.ENTITY_ITEM_BREAK, 1, 1));
                    if (stack.isEmpty() || stack.isBroken()) {
                        pig.remove();
                        return false;
                    }
                    pig.getPersistentDataContainer().set(STACK, BYTE_ARRAY, item().serializeAsBytes());
                }
                pig.getPersistentDataContainer().set(DAMAGE_TICK, INTEGER, damageTick);
            }
        } else {
            if (!passengers.isEmpty()) pig.eject();
            dismount();
        }
        updateDisplay();
        return true;
    }

    void dismount() {
        if (!mounted) return;
        mounted = false;
        pig.setGravity(true);
        pig.setAI(true);
        flight.dismount(((CraftPig) pig).getHandle());
    }

    boolean updateDisplay() {
        var at = pig.getLocation();
        float yaw = at.getYaw();
        at.setYaw(0);
        at.setPitch(0);
        // Match the existing vanilla-client HEAD holder at the passenger attachment.
        at.add(0, pig.getHeight() * .75, 0);
        if (display == null || !display.isValid() || !display.getWorld().equals(pig.getWorld())) {
            clear();
            var model = SpecialWeaponsModule.service().create(MagicBrooms.DISPLAY);
            if (model == null) return false;
            if (stack.hasFoil()) model.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            display = pig.getWorld().spawn(at, ItemDisplay.class, visual -> {
                visual.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);
                visual.setItemStack(model);
                visual.setPersistent(false);
                visual.setTeleportDuration(3);
                visual.setInterpolationDuration(1);
            });
            if (!display.isValid()) return false;
        } else if (display.getLocation().distanceSquared(at) > 1e-8) display.teleport(at);
        if (lastYaw != yaw) {
            display.setTransformationMatrix(new Matrix4f().translate(0, -.5f, 0).rotateY((float) Math.toRadians(-yaw)));
            display.setInterpolationDelay(0);
            lastYaw = yaw;
        }
        return true;
    }

    ItemStack item() { return CraftItemStack.asBukkitCopy(stack); }

    void recover() {
        if (returning || pig.isDead() || !pig.isValid() || stack.isEmpty()) return;
        returning = true;
        try {
            var dropped = pig.getWorld().dropItem(pig.getLocation(), item());
            if (!dropped.isValid()) return;
            pig.remove();
            clear();
        } finally {
            returning = false;
        }
    }

    boolean returning() { return returning; }

    void clear() {
        if (display != null) display.remove();
        display = null;
        lastYaw = Float.NaN;
    }
}
