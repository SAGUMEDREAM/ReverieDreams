package cc.thonly.reverie_dreams.paper.workshop;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.momirealms.craftengine.core.block.ImmutableBlockState;
import net.momirealms.craftengine.core.block.entity.BlockEntity;
import net.momirealms.craftengine.core.block.entity.BlockEntityController;
import net.momirealms.craftengine.core.block.entity.tick.BlockEntityTicker;
import net.momirealms.craftengine.core.world.CEWorld;
import net.momirealms.craftengine.libraries.nbt.CompoundTag;
import net.momirealms.craftengine.libraries.nbt.Tag;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.inventory.ItemStack;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/** Five private slots per block. Only the tray ticks. Display entities and menus never own stock. */
public final class WorkshopController extends BlockEntityController {
    public enum Conditions { SUNNY, RAIN, COVERED, LOW_LIGHT }

    public static final String DATA_KEY = Ids.MOD_ID + ":workshop";
    private static final int SCHEMA = 1;
    private final WorkshopKind kind;
    private final ItemStack[] slots = new ItemStack[5];
    private final int[] work = new int[4];
    private final String[] active = {"", "", "", ""};
    private final WorkshopDisplays displays = new WorkshopDisplays();
    private long lastGrind = Long.MIN_VALUE;
    private int angle;
    private boolean loaded;
    private boolean removed;
    private Tag unreadable;

    WorkshopController(BlockEntity entity, WorkshopKind kind) {
        super(entity);
        this.kind = kind;
    }

    public WorkshopKind kind() { return kind; }
    public boolean available() { return loaded && !removed && !quarantined() && WorkshopModule.enabled(); }
    public boolean quarantined() { return unreadable != null; }
    public int angle() { return angle; }
    public int progress(int slot) { return work[slot]; }

    public ItemStack item(int slot) {
        requireThread();
        return slots[slot] == null ? null : slots[slot].clone();
    }

    public Location location() {
        var pos = blockEntity.pos;
        return new Location((World) blockEntity.world.world().platformWorld(), pos.x() + .5, pos.y() + .5, pos.z() + .5);
    }

    private ServerLevel level() { return ((CraftWorld) location().getWorld()).getHandle(); }

    /** Clone one input. The caller commits the corresponding hand remainder in the same event. */
    public boolean insert(ItemStack offered) {
        requireThread();
        if (!available() || slots[4] != null || WorkshopModule.recipe(kind, offered) == null) return false;
        for (int i = 0; i < kind.capacity(); i++) {
            if (slots[i] != null) continue;
            slots[i] = offered.asQuantity(1);
            reset(i);
            changed();
            return true;
        }
        return false;
    }

    public ItemStack take() {
        requireThread();
        if (!available()) return null;
        for (int i = slots[4] == null ? kind.capacity() - 1 : 4; i >= 0; i--) {
            if (slots[i] == null) continue;
            ItemStack item = slots[i];
            slots[i] = null;
            if (i < 4) reset(i);
            changed();
            return item;
        }
        return null;
    }

    private void reset(int i) {
        active[i] = "";
        work[i] = 0;
    }

    WorkshopRecipes.Recipe processing(int i) {
        return slots[i] == null || slots[i].getAmount() != 1 ? null : WorkshopModule.recipe(kind, slots[i]);
    }

    int currentWork(int i, WorkshopRecipes.Recipe recipe) {
        return active[i].equals(recipe.signature()) ? work[i] : 0;
    }

    public boolean grind() {
        requireThread();
        if (!available() || kind.tray() || slots[4] != null) return false;
        long now = level().getGameTime();
        if (lastGrind != Long.MIN_VALUE && now - lastGrind < 4) return false;
        var recipe = processing(0);
        if (recipe == null) return false;
        int next = currentWork(0, recipe) + 1;
        if (next >= recipe.work()) {
            var output = WorkshopModule.build(recipe.output(), recipe.count());
            if (output == null) return false;
            slots[0] = null;
            slots[4] = output;
            reset(0);
        } else {
            active[0] = recipe.signature();
            work[0] = next;
        }
        lastGrind = now;
        angle = (angle + 1) % 16;
        changed();
        boolean mill = kind == WorkshopKind.STONE_MILL;
        sound(Sound.BLOCK_GRINDSTONE_USE, mill ? .65f : .55f, mill ? .65f : .9f);
        return true;
    }

    public Conditions conditions() {
        requireThread();
        ServerLevel level = level();
        if (!level.dimensionType().hasSkyLight()) return Conditions.LOW_LIGHT;
        if (level.isRaining()) return Conditions.RAIN;
        var pos = blockEntity.pos;
        if (!level.canSeeSky(new BlockPos(pos.x(), pos.y() + 1, pos.z()))) return Conditions.COVERED;
        return level.isBrightOutside() ? Conditions.SUNNY : Conditions.LOW_LIGHT;
    }

    private void tick() {
        if (!available() || !Bukkit.getServer().getServerTickManager().isRunningNormally()
                || level().getGameTime() % 20 != 0 || conditions() != Conditions.SUNNY) return;
        boolean dirty = false;
        boolean visible = false;
        for (int slot = 0; slot < 4; slot++) {
            var recipe = processing(slot);
            if (recipe == null) {
                if (!active[slot].isEmpty()) {
                    reset(slot);
                    dirty = true;
                }
                continue;
            }
            int next = currentWork(slot, recipe) + 20;
            if (next >= recipe.work()) {
                ItemStack output = WorkshopModule.build(recipe.output(), recipe.count());
                if (output == null) continue;
                slots[slot] = output;
                reset(slot);
                visible = true;
            } else {
                work[slot] = next;
                active[slot] = recipe.signature();
            }
            dirty = true;
        }
        if (dirty) dirty();
        if (visible) WorkshopModule.queueRender(this);
    }

    void sound(Sound sound, float volume, float pitch) {
        Location center = location();
        center.getWorld().playSound(center, sound, SoundCategory.BLOCKS, volume, pitch);
    }

    @Override
    public <C extends BlockEntityController> BlockEntityTicker<C> createBlockEntityTicker(CEWorld world, ImmutableBlockState state) {
        if (!kind.tray()) return null;
        return createTickerHelper((BlockEntityTicker<WorkshopController>) (w, p, s, controller) -> controller.tick());
    }

    @Override public void onLoad() {
        loaded = true;
        removed = false;
        WorkshopModule.loaded(this);
    }

    @Override public void onUnload() {
        loaded = false;
        WorkshopModule.unloaded(this);
        displays.clear();
    }

    @Override public void onRemove() {
        if (removed) return;
        removed = true;
        onUnload();
        if (quarantined()) return;
        var recovery = slots.clone();
        Arrays.fill(slots, null);
        for (int i = 0; i < work.length; i++) reset(i);
        Location center = location();
        for (ItemStack item : recovery) if (item != null) center.getWorld().dropItemNaturally(center, item);
    }

    void render() { if (available()) displays.update(this); }

    private void changed() {
        dirty();
        WorkshopModule.queueRender(this);
    }

    private void dirty() { blockEntity.world.blockEntityChanged(blockEntity.pos); }

    @Override public void saveCustomData(CompoundTag outer) {
        if (unreadable != null) {
            outer.put(DATA_KEY, unreadable.copy());
            return;
        }
        var data = new CompoundTag();
        data.putInt("schema", SCHEMA);
        data.putString("kind", kind.id());
        data.putLong("lastGrind", lastGrind);
        data.putInt("angle", angle);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null) data.putByteArray("item" + i, slots[i].serializeAsBytes());
            if (i < 4 && work[i] > 0) {
                data.putInt("work" + i, work[i]);
                data.putString("active" + i, active[i]);
            }
        }
        outer.put(DATA_KEY, data);
    }

    @Override public void loadCustomData(CompoundTag outer) {
        if (!outer.containsKey(DATA_KEY)) return;
        try {
            var data = outer.getCompound(DATA_KEY);
            if (data == null || data.getInt("schema", -1) != SCHEMA || !kind.id().equals(data.getString("kind"))) {
                throw new IllegalArgumentException("Unknown workshop schema or station");
            }
            ItemStack[] stored = new ItemStack[5];
            int[] progress = new int[4];
            String[] signatures = new String[4];
            for (int i = 0; i < stored.length; i++) {
                if (data.containsKey("item" + i)) {
                    stored[i] = ItemStack.deserializeBytes(data.getByteArray("item" + i));
                    if (stored[i].isEmpty() || stored[i].getAmount() > 64
                            || kind.tray() && i == 4 || !kind.tray() && i != 4 && (i != 0 || stored[i].getAmount() != 1)) {
                        throw new IllegalArgumentException("Invalid workshop slot " + i);
                    }
                }
                if (i == 4) break;
                progress[i] = data.getInt("work" + i, 0);
                signatures[i] = data.getString("active" + i, "");
                if (progress[i] < 0 || progress[i] >= 72000 || progress[i] > 0
                        && (stored[i] == null || stored[i].getAmount() != 1 || signatures[i].isEmpty())) {
                    throw new IllegalArgumentException("Invalid workshop progress " + i);
                }
            }
            if (stored[4] != null && stored[0] != null) throw new IllegalArgumentException("Conflicting mill slots");
            System.arraycopy(stored, 0, slots, 0, slots.length);
            System.arraycopy(progress, 0, work, 0, work.length);
            System.arraycopy(signatures, 0, active, 0, active.length);
            lastGrind = data.getLong("lastGrind", Long.MIN_VALUE);
            angle = Math.floorMod(data.getInt("angle", 0), 16);
            unreadable = null;
        } catch (RuntimeException ex) {
            unreadable = outer.get(DATA_KEY).copy();
            LoggerFactory.getLogger(WorkshopController.class).error(
                    "Preserved unreadable workshop at {} without enabling interactions", blockEntity.pos, ex);
        }
    }

    static void requireThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Workshop requires the Paper main thread");
    }
}
