package cc.thonly.reverie_dreams.paper.plate;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemUseAnimation;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.plugin.BukkitCraftEngine;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.block.entity.BlockEntity;
import net.momirealms.craftengine.core.block.entity.BlockEntityController;
import net.momirealms.craftengine.core.entity.player.InteractionHand;
import net.momirealms.craftengine.core.entity.player.InteractionResult;
import net.momirealms.craftengine.libraries.antigrieflib.Flag;
import net.momirealms.craftengine.libraries.nbt.CompoundTag;
import net.momirealms.craftengine.libraries.nbt.Tag;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.UUID;

/** Single servings with independent dish ownership. Real items stay here, never on display entities. */
public final class PlateController extends BlockEntityController {
    public static final String DATA_KEY = Ids.MOD_ID + ":plate";
    private static final int SCHEMA = 1;
    private final PlateBlock type;
    private final PlateDisplays displays = new PlateDisplays();
    private ItemStack dish;
    private ItemStack drink;
    private UUID bell;
    private UUID customer;
    private boolean loaded, removed, busy;
    private Tag unreadable;

    PlateController(BlockEntity entity, PlateBlock type) {
        super(entity);
        this.type = type;
    }

    public Location location() {
        var pos = blockEntity.pos;
        return new Location((World) blockEntity.world.world().platformWorld(), pos.x() + .5, pos.y() + .5, pos.z() + .5);
    }

    static void requireThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Plate interaction requires the Paper main thread");
    }

    public boolean available() { return loaded && !removed && !protectedFromBreak() && PlateModule.enabled(); }
    boolean protectedFromBreak() { return busy || unreadable != null; }

    public ItemStack dish() { requireThread(); return dish == null ? null : dish.clone(); }
    public ItemStack drink() { requireThread(); return drink == null ? null : drink.clone(); }
    public boolean hasRestaurantDish() { return bell != null; }
    public boolean isUnassignedDish(UUID restaurant) { return bell != null && bell.equals(restaurant) && customer == null; }
    public boolean canTakeDish(UUID restaurant, UUID guest) {
        return bell == null || (bell.equals(restaurant) && customer != null && customer.equals(guest));
    }

    /** Caller owns the hand or kitchen withdrawal, and commits it only on success. */
    public boolean serve(ItemStack serving, UUID restaurant, UUID guest) {
        requireThread();
        if (!available() || dish != null || serving == null || serving.isEmpty() || serving.getAmount() != 1
                || (restaurant == null && guest != null)) return false;
        dish = serving.clone();
        bell = restaurant;
        customer = guest;
        changed();
        return true;
    }

    public boolean assign(UUID restaurant, UUID guest) {
        requireThread();
        if (!available() || !isUnassignedDish(restaurant) || guest == null) return false;
        customer = guest;
        dirty();
        return true;
    }

    public void releaseDish(UUID guest) {
        requireThread();
        if (available() && customer != null && customer.equals(guest)) {
            customer = null;
            dirty();
        }
    }

    public ItemStack takeDish(UUID restaurant, UUID guest) {
        requireThread();
        if (!available() || dish == null || !canTakeDish(restaurant, guest)) return null;
        ItemStack result = dish;
        replace(false, null);
        return result;
    }

    private static boolean beverage(ItemStack stack) {
        if (CraftItemStack.asNMSCopy(stack).getUseAnimation() == ItemUseAnimation.DRINK) return true;
        var custom = CraftEngineItems.byItemStack(stack);
        return custom != null && custom.settings().tags().contains(Ids.key("beverage"));
    }

    InteractionResult use(Player player, InteractionHand hand, double localX) {
        requireThread();
        if (!available() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR
                || !BukkitCraftEngine.instance().antiGriefProvider().test(player, Flag.OPEN_CONTAINER, location()))
            return InteractionResult.FAIL;
        var slot = hand == InteractionHand.OFF_HAND ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
        var held = player.getInventory().getItem(slot);
        boolean cup = drink != null && localX >= PlateDisplays.CUP - PlateDisplays.CUP_WIDTH / 2 - 1e-5 / 16;
        busy = true;
        try {
            if (player.isSneaking()) {
                if (slot == EquipmentSlot.OFF_HAND) return InteractionResult.SUCCESS_AND_CANCEL;
                return consume(player, cup);
            }
            if (!((CraftPlayer) player).getHandle().mayBuild()) return InteractionResult.FAIL;
            if (held == null || held.isEmpty()) return eject(cup);
            boolean side = beverage(held);
            if ((side ? drink : dish) != null) return eject(side || cup);
            replace(side, held.asQuantity(1));
            if (player.getGameMode() != GameMode.CREATIVE)
                player.getInventory().setItem(slot, held.getAmount() == 1 ? null : held.asQuantity(held.getAmount() - 1));
            return InteractionResult.SUCCESS_AND_CANCEL;
        } finally {
            busy = false;
            if (removed) recover();
        }
    }

    private InteractionResult eject(boolean cup) {
        var serving = cup ? drink : dish;
        if (serving == null) return InteractionResult.PASS;
        var state = blockEntity.blockState();
        var right = state.get(type.facing).counterClockWise();
        var support = state.get(type.support);
        boolean low = drink == null && support.equals("floor");
        double center = low ? 0 : .5;
        double shift = drink == null ? 0 : cup ? PlateDisplays.CUP : PlateDisplays.DISH;
        var pos = blockEntity.pos;
        var level = ((CraftWorld) location().getWorld()).getHandle();
        var entity = new ItemEntity(level, pos.x() + center + right.stepX() * shift,
                pos.y() + PlateDisplays.offset(support) + (low ? 0 : .15), pos.z() + center + right.stepZ() * shift,
                CraftItemStack.asNMSCopy(serving), 0, .2, 0);
        if (!level.addFreshEntity(entity)) return InteractionResult.FAIL;
        replace(cup, null);
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private InteractionResult consume(Player player, boolean cup) {
        var serving = cup ? drink : dish;
        if (serving == null) return InteractionResult.PASS;
        var eater = ((CraftPlayer) player).getHandle();
        var item = CraftItemStack.asNMSCopy(serving);
        var food = item.get(DataComponents.CONSUMABLE);
        if (food == null || (!cup && !item.has(DataComponents.FOOD)) || !food.canConsume(eater, item))
            return InteractionResult.PASS;
        // finishUsingItem runs vanilla components and remainders. Paper normally fires this event
        // in the active-hand path, which would overwrite the player's unrelated held stack.
        var event = new PlayerItemConsumeEvent(player, serving.clone(), EquipmentSlot.HAND);
        if (!event.callEvent() || removed || !loaded) return InteractionResult.FAIL;
        var actual = event.getItem();
        if (!Objects.equals(actual, serving)) item = CraftItemStack.asNMSCopy(actual);
        var result = item.finishUsingItem(eater.level(), eater);
        var remainder = event.getReplacement() == null ? CraftItemStack.asBukkitCopy(result) : event.getReplacement();
        replace(cup, remainder == null || remainder.isEmpty() ? null : remainder.clone());
        return InteractionResult.SUCCESS_AND_CANCEL;
    }

    private void replace(boolean cup, ItemStack next) {
        if (cup) drink = next;
        else {
            dish = next;
            bell = customer = null;
        }
        if (!removed) changed();
    }

    private void dirty() { blockEntity.world.blockEntityChanged(blockEntity.pos); }
    private void changed() { dirty(); PlateModule.queue(this); }

    @Override public void onLoad() {
        loaded = true;
        removed = false;
        PlateModule.loaded(this);
    }

    @Override public void preBlockStateChange(ImmutableBlockState next) {
        if (loaded) PlateModule.queue(this);
    }

    @Override public void onUnload() {
        loaded = false;
        PlateModule.unloaded(this);
        displays.clear();
    }

    @Override public void onRemove() {
        if (removed) return;
        removed = true;
        onUnload();
        if (!busy) recover();
    }

    private void recover() {
        if (unreadable != null) return;
        var main = dish;
        var side = drink;
        dish = drink = null;
        bell = customer = null;
        var center = location();
        if (main != null) center.getWorld().dropItemNaturally(center, main);
        if (side != null) center.getWorld().dropItemNaturally(center, side);
    }

    boolean missingDisplay() { return available() && displays.missing(dish != null, drink != null); }

    void render() {
        if (!available()) return;
        var center = location();
        var block = center.getBlock();
        if (PlateModule.controllerAt(block) != this) return;
        var state = CraftEngineBlocks.getCustomBlockState(block);
        if (state == null || !state.owner().value().id().equals(Ids.key("plate"))) return;
        // Never touch the world during CE chunk deserialization. Reconcile saved visual flags here.
        if (state.get(type.hasDrink) != (drink != null)) {
            state = state.with(type.hasDrink, drink != null);
            block.setBlockData(CraftEngineBlocks.getBukkitBlockData(state), true);
            if (!available()) return;
        }
        displays.update(center, state.get(type.facing), state.get(type.support), dish, drink);
    }

    @Override public void saveCustomData(CompoundTag outer) {
        if (unreadable != null) {
            outer.put(DATA_KEY, unreadable.copy());
            return;
        }
        var data = new CompoundTag();
        data.putInt("schema", SCHEMA);
        if (dish != null) data.putByteArray("dish", dish.serializeAsBytes());
        if (drink != null) data.putByteArray("drink", drink.serializeAsBytes());
        if (bell != null) data.putString("bell", bell.toString());
        if (customer != null) data.putString("customer", customer.toString());
        outer.put(DATA_KEY, data);
    }

    @Override public void loadCustomData(CompoundTag outer) {
        if (!outer.containsKey(DATA_KEY)) return;
        try {
            var data = outer.getCompound(DATA_KEY);
            if (data == null || data.getInt("schema", -1) != SCHEMA) throw new IllegalArgumentException("Unknown plate schema");
            var main = read(data, "dish");
            var side = read(data, "drink");
            var restaurant = data.containsKey("bell") ? UUID.fromString(data.getString("bell")) : null;
            var guest = data.containsKey("customer") ? UUID.fromString(data.getString("customer")) : null;
            if ((main == null && restaurant != null) || (restaurant == null && guest != null))
                throw new IllegalArgumentException("Inconsistent restaurant dish");
            dish = main;
            drink = side;
            bell = restaurant;
            customer = guest;
            unreadable = null;
        } catch (RuntimeException failure) {
            unreadable = outer.get(DATA_KEY).copy();
            LoggerFactory.getLogger(PlateController.class).error("Preserved unreadable plate at {}", blockEntity.pos, failure);
        }
    }

    private static ItemStack read(CompoundTag data, String slot) {
        if (!data.containsKey(slot)) return null;
        var item = ItemStack.deserializeBytes(data.getByteArray(slot));
        if (item.isEmpty() || item.getAmount() > item.getMaxStackSize()) throw new IllegalArgumentException("Invalid " + slot);
        return item;
    }
}
