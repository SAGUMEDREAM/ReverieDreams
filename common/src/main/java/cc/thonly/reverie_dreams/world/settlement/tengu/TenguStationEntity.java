package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.block.entity.BrewingBarrelBlockEntity;
import cc.thonly.reverie_dreams.block.entity.LivingStorageBlockEntity;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BookCloningRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** Upper two rows are feed/outbox. Only the bottom row is accessible to extracting hoppers. */
public final class TenguStationEntity extends LivingStorageBlockEntity implements WorldlyContainer {
    private static final int[] INPUT = IntStream.range(0,18).toArray();
    private static final int[] OUTPUT = IntStream.range(18,27).toArray();
    public final TenguStation.Job job;
    private int progress;
    private UUID owner;
    private BlockPos destination;
    private BlockPos garden;
    private boolean tavern;
    boolean subscribed;
    long receivedDay = Long.MIN_VALUE;
    private UUID carrier;
    private long reservedUntil;
    private ShogiTable table;
    final Newsroom news;
    public final Newsstand stand;

    public TenguStationEntity(BlockPos pos, BlockState state) {
        super(RDBlockEntityTypes.TENGU_STATION.get(), pos, state);
        job = ((TenguStation) state.getBlock()).job;
        stand = job == TenguStation.Job.NEWSSTAND ? new Newsstand() : null;
        news = job == TenguStation.Job.PRINT ? new Newsroom() : null;
        if (job == TenguStation.Job.SHOGI) table = new ShogiTable();
    }
    public ShogiTable table() { return table; }
    public UUID owner() { return owner; }
    public void setOwner(UUID uuid) { owner = uuid; setChanged(); }
    public BlockPos destination() { return destination; }
    public void address(BlockPos pos) { destination = pos; setChanged(); }
    public BlockPos garden() { return garden; }
    public boolean tavern() { return tavern; }
    public void initializeDepot(BlockPos garden, boolean tavern, boolean paper) {
        this.garden = garden;
        this.tavern = tavern;
        if (paper) insert(true, new ItemStack(Items.BAMBOO, 12));
        if (tavern) {
            insert(true, new ItemStack(RDCuisineItems.RICE_BALL.asItem(), 8));
            for (int i = 0; i < 4; i++) insert(true, RDBeverageItems.TENGU_DANCE.createStack());
        }
        setChanged();
    }
    boolean reserved(long now) { return carrier != null && now < reservedUntil; }
    void reserve(UUID id, long now) { carrier = id; reservedUntil = now + 1200; }
    boolean assigned(UUID id) { return id.equals(carrier); }
    void release(UUID id) { if (assigned(id)) carrier = null; }

    @Override public int[] getSlotsForFace(Direction side) {
        if (table != null) return new int[0];
        return side == Direction.DOWN ? OUTPUT : INPUT;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (job == TenguStation.Job.NEWSSTAND) return slot >= 0 && slot < 27 && Newsstand.readable(stack);
        if (slot < 0 || slot >= 18) return false;
        return switch (job) {
            case PULP -> stack.is(Items.BAMBOO) || stack.is(Items.SUGAR_CANE);
            case DRY -> stack.is(RDTenguItems.WET_PAPER.asItem());
            case PRINT -> printable(stack) || stack.is(Items.PAPER) || stack.is(Items.INK_SAC) || stack.is(Items.WRITABLE_BOOK)
                    || stack.is(Items.MAP) || stack.is(RDItems.EMPTY_PHOTO.asItem());
            case POST -> true;
            case SHOGI, NEWSSTAND -> false;
        };
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot >= 18 && table == null;
    }

    private static boolean printable(ItemStack stack) {
        if (stack.is(Items.FILLED_MAP)) return stack.has(DataComponents.MAP_ID);
        var book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (stack.is(RDTenguItems.NEWSPAPER.asItem())) return book != null;
        return stack.is(Items.WRITTEN_BOOK) && book != null && BookCloningRecipe.DEFAULT_BOOK_GENERATION_RANGES.matches(book.generation());
    }
    int find(boolean output, Predicate<ItemStack> test) {
        for (int i : output ? OUTPUT : INPUT) if (!getItem(i).isEmpty() && test.test(getItem(i))) return i;
        return -1;
    }
    int space(boolean output, ItemStack batch) {
        for (int i : output ? OUTPUT : INPUT) {
            var old = getItem(i);
            if (!output && !canPlaceItem(i, batch)) continue;
            if (old.isEmpty() || ItemStack.isSameItemSameComponents(old, batch)
                    && old.getCount() + batch.getCount() <= old.getMaxStackSize()) return i;
        }
        return -1;
    }
    boolean insert(boolean output, ItemStack batch) {
        int slot = space(output, batch);
        if (slot < 0) return false;
        setItem(slot, batch.copyWithCount(getItem(slot).getCount() + batch.getCount()));
        setChanged();
        return true;
    }

    boolean transfer(int from, int count, TenguStationEntity other, boolean inbox) {
        if (other == this || other.isRemoved() || isRemoved() || count < 1 || getItem(from).getCount() < count) return false;
        var batch = getItem(from).copyWithCount(count);
        if (!other.insert(inbox, batch)) return false;
        removeItem(from, count);
        setChanged();
        return true;
    }

    public void work(ServerLevel server) {
        switch (job) {
            case PULP -> {
                int stem = find(false, s -> s.is(Items.BAMBOO) || s.is(Items.SUGAR_CANE));
                boolean wet = server.isRainingAt(worldPosition.above());
                for (Direction side : Direction.values()) {
                    var next = worldPosition.relative(side);
                    if (server.hasChunkAt(next) && (server.getFluidState(next).is(FluidTags.WATER)
                            || server.getBlockState(next).is(Blocks.WATER_CAULDRON))) wet = true;
                }
                if (stem < 0 || !wet) { reset(); return; }
                process(server, 5, RDTenguItems.WET_PAPER.createStack().copyWithCount(2), stem);
            }
            case DRY -> {
                int slot = find(false, s -> s.is(RDTenguItems.WET_PAPER.asItem()));
                if (slot < 0) { reset(); return; }
                // Height is updated synchronously, unlike skylight just after placing a roof.
                boolean exposed = server.getHeight(Heightmap.Types.MOTION_BLOCKING,
                        worldPosition.getX(), worldPosition.getZ()) <= worldPosition.getY() + 1;
                if (exposed && server.isRainingAt(worldPosition.above())) return;
                int seconds = exposed && server.canSeeSky(worldPosition.above()) && server.isBrightOutside() ? 6 : 15;
                process(server, seconds, new ItemStack(Items.PAPER), slot);
            }
            case PRINT -> {
                int source = find(false, TenguStationEntity::printable);
                int ink = find(false, s -> s.is(Items.INK_SAC));
                if (source < 0 || ink < 0) { reset(); return; }
                int sheet = find(false, s -> s.is(Items.PAPER));
                if (sheet >= 0) {
                    int story = find(false, s -> s.has(DataComponents.WRITTEN_BOOK_CONTENT) && printable(s));
                    int photo = find(false, s -> s.is(Items.FILLED_MAP) && printable(s));
                    var issue = news.compose(server, story < 0 ? ItemStack.EMPTY : getItem(story),
                            photo < 0 ? ItemStack.EMPTY : getItem(photo), false);
                    if (issue.isEmpty()) { reset(); return; }
                    process(server, 3, issue, ink, sheet);
                    return;
                }
                var original = getItem(source);
                if (original.is(RDTenguItems.NEWSPAPER.asItem())) { reset(); return; }
                boolean book = original.is(Items.WRITTEN_BOOK);
                int blank = find(false, s -> book ? s.is(Items.WRITABLE_BOOK) : s.is(Items.MAP) || s.is(RDItems.EMPTY_PHOTO.asItem()));
                if (blank < 0) { reset(); return; }
                // Never clone arbitrary components (containers, payloads, modded capabilities).
                var copy = new ItemStack(book ? Items.WRITTEN_BOOK : Items.FILLED_MAP);
                if (book) copy.set(DataComponents.WRITTEN_BOOK_CONTENT, original.get(DataComponents.WRITTEN_BOOK_CONTENT).craftCopy());
                else copy.copyFrom(DataComponents.MAP_ID, original);
                copy.copyFrom(DataComponents.CUSTOM_NAME, original);
                process(server, 3, copy, ink, blank);
            }
            case POST -> {
                if (subscribed && !reserved(server.getGameTime()) && Math.floorMod(server.getGameTime() + worldPosition.hashCode(), 100) == 0)
                    NewspaperDelivery.request(server, this);
                if (destination != null) TenguPost.dispatch(server, this);
                else if (owner != null && server.getBlockEntity(worldPosition.above())
                        instanceof BrewingBarrelBlockEntity barrel) brew(barrel);
            }
            case NEWSSTAND -> Newsstand.update(server, this);
            case SHOGI -> { }
        }
    }

    // An unlinked, player-built mailbox under the barrel is its feed and bottling tray.
    // The real barrel remains authoritative for recipes, time, effects and servings.
    private void brew(BrewingBarrelBlockEntity barrel) {
        if (barrel.isBrewing()) return;
        if (barrel.hasOutput()) {
            int bottle = find(false, s -> s.is(Items.GLASS_BOTTLE));
            if (bottle >= 0 && barrel.bottleInto(stack -> insert(true, stack))) {
                removeItem(bottle, 1);
                setChanged();
            }
            return;
        }
        var inventory = barrel.getInventory();
        if (!inventory.isEmpty()) return;
        int[] slots = new int[inventory.getContainerSize()];
        int size = 0;
        for (int i : INPUT) {
            var item = getItem(i);
            if (item.isEmpty() || item.is(Items.GLASS_BOTTLE)) continue;
            if (size == slots.length) return;
            slots[size++] = i;
        }
        if (size == 0) return;
        for (int i = 0; i < size; i++) inventory.setItem(i, getItem(slots[i]).copyWithCount(1));
        try {
            if (barrel.startMatchesBrewing(size)) {
                for (int i = 0; i < size; i++) removeItem(slots[i], 1);
                setChanged();
            }
        } finally {
            inventory.clearContent();
        }
    }

    private void process(ServerLevel level, int duration, ItemStack batch, int... inputs) {
        if (progress < duration) { progress++; setChanged(); }
        if (progress < duration || !insert(true, batch)) return;
        for (int input : inputs) removeItem(input, 1);
        reset();
        level.playSound(null, worldPosition, job == TenguStation.Job.PULP ? SoundEvents.BUCKET_FILL :
                SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, .4f, 1.1f);
    }
    private void reset() {
        if (progress != 0) { progress = 0; setChanged(); }
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return stand == null ? super.getUpdateTag(registries) : stand.tag();
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return stand == null ? null : ClientboundBlockEntityDataPacket.create(this);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Work", progress);
        if (owner != null) out.store("Keeper", UUIDUtil.CODEC, owner);
        if (destination != null) out.store("Receiver", BlockPos.CODEC, destination);
        if (garden != null) out.store("Garden", BlockPos.CODEC, garden);
        if (subscribed) out.putBoolean("Subscription", true);
        if (receivedDay != Long.MIN_VALUE) out.putLong("DeliveredIssue", receivedDay);
        if (tavern) out.putBoolean("Tavern", true);
        if (table != null) table.save(out);
        if (news != null) news.save(out);
    }
    @Override protected void loadAdditional(ValueInput in) {
        if (stand != null && level != null && level.isClientSide()) {
            stand.load(in);
            return;
        }
        super.loadAdditional(in);
        progress = Math.clamp(in.getIntOr("Work", 0), 0, 15);
        owner = in.read("Keeper", UUIDUtil.CODEC).orElse(null);
        destination = in.read("Receiver", BlockPos.CODEC).orElse(null);
        garden = in.read("Garden", BlockPos.CODEC).filter(p -> p.distSqr(worldPosition) <= 16).orElse(null);
        subscribed = job == TenguStation.Job.POST && owner != null && in.getBooleanOr("Subscription", false);
        receivedDay = in.getLongOr("DeliveredIssue", Long.MIN_VALUE);
        tavern = in.getBooleanOr("Tavern", false);
        if (table != null) table.load(in);
        if (news != null) news.load(in);
    }
}
