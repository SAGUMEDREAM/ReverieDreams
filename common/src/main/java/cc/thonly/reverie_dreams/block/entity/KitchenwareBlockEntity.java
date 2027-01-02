package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.block.KitchenBlockType;
import cc.thonly.reverie_dreams.block.cooking.AbstractKitchenwareBlock;
import cc.thonly.reverie_dreams.data.CraftingConflict;
import cc.thonly.reverie_dreams.gui.block.KitchenBlockGui;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.util.entity.PlayerHelper;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestCheck;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

@Setter
@Getter
@ToString
public class KitchenwareBlockEntity extends BlockEntity implements WorldlyContainer {
    public static final Supplier<IngredientStack> DEFAULT_WRAPPER_FACTORY = IngredientStack::empty;
    public static final Map<UUID, Set<KitchenBlockGui<?>>> SESSIONS = new Object2ObjectOpenHashMap<>();
    private static final int INPUT_SLOTS = 5;
    public static final int OUTPUT_SLOT = INPUT_SLOTS;
    private SimpleContainer inventory = new SimpleContainer(INPUT_SLOTS + 1);
    @Nullable
    private KitchenRecipeType.TypeInstance recipeType;
    private IngredientStack preOutput = DEFAULT_WRAPPER_FACTORY.get();
    private Double tickLeft = 0.0;
    private Double tickMax = 0.0;
    private DoubleUnaryOperator bonusOperator;
    private UUID uuid = UUID.randomUUID();
    private final AbstractKitchenwareBlock block;
    private WorkingState workingState = WorkingState.NONE;
    @Nullable private UUID questCooker;
    private final List<CookCredit> questCredits = new ArrayList<>();
    private record CookCredit(UUID owner, ItemStack output, ResidentQuestCheck.Snapshot snapshot) {
        static final Codec<CookCredit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(CookCredit::owner),
                ItemStack.CODEC.fieldOf("output").forGetter(CookCredit::output),
                ResidentQuestCheck.Snapshot.CODEC.fieldOf("snapshot").forGetter(CookCredit::snapshot)
        ).apply(instance, CookCredit::new));
    }
    public boolean acceptsQuestCooking() { return questCredits.size() < 16; }

    public KitchenwareBlockEntity(BlockPos pos, BlockState state) {
        super(RDBlockEntityTypes.KITCHENWARE_BLOCK.value(), pos, state);
        Block block = state.getBlock();
        this.block = (AbstractKitchenwareBlock) block;
        this.bonusOperator = this.block.getBonusOperator();
        this.recipeType = this.getTypeInstance();
    }

    public static void tick(Level world, BlockPos blockPos, BlockState state, KitchenwareBlockEntity self) {
        KitchenwareBlockEntity blockEntity = self.get();
        KitchenRecipeType.TypeInstance typeInstance = blockEntity.getTypeInstance();
        if (typeInstance == null) {
            return;
        }
        if (world.isClientSide()) {
            return;
        }
        ServerLevel serverWorld = (ServerLevel) world;
        if (serverWorld.getGameTime() % 20 == 0) self.flushQuestCredits(serverWorld);
        BlockPos pos = self.getBlockPos();
        if (self.preOutput != null && !self.preOutput.isEmpty()) {
            self.workingState = WorkingState.WORKING;
            self.tickLeft -= self.bonusOperator.applyAsDouble(1.0);
            serverWorld.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1, 0, 0.5, 0, 0.1);
            if (self.tickLeft <= 0.0) {
                self.tickLeft = 0.0;
                self.tickMax = 1.0;
                self.workingState = WorkingState.NONE;
                self.handleOutput();
            }
            self.setChanged();
        } else {
            self.workingState = WorkingState.NONE;
        }
        if (self.tickLeft > 0) {
            if (self.level != null && !self.level.isClientSide()) {
                self.level.sendBlockUpdated(self.worldPosition, self.getBlockState(), self.getBlockState(), 3);
            }
        }
    }

    public List<IngredientStack> readInputs() {
        List<IngredientStack> inputs = new ArrayList<>(INPUT_SLOTS);
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            inputs.add(IngredientStack.of(inventory.getItem(slot)));
        }
        return inputs;
    }

    public ItemStack startCooking(KitchenRecipe recipe, boolean fastBook) {
        // NPCs already transfer their own ingredients into the kitchen.
        return startCooking(recipe, fastBook, null);
    }

    public ItemStack startCooking(KitchenRecipe recipe, boolean fastBook, @Nullable Player player) {
        if (!(level instanceof ServerLevel server) || isRemoved() || !preOutput.isEmpty()
                || recipe.getTypeInstance() == null || !recipe.getTypeInstance().equals(getTypeInstance())) {
            return ItemStack.EMPTY;
        }
        var match = new KitchenSupplies(this, player).plan(recipe);
        if (match.isEmpty()) return ItemStack.EMPTY;
        var plan = match.get();
        ItemStack result = ItemUtils.buildFoodTags(recipe, recipe.getOutput(), plan.inputs()).build();
        if (result.isEmpty()) return ItemStack.EMPTY;
        for (CraftingConflict conflict : BuiltInRegistryProviders.CRAFTING_CONFLICT.values()) {
            if (conflict.test(result)) {
                result = RDCuisineItems.DARK_CUISINE.createStack();
                break;
            }
        }
        plan.consume(server, this);
        // The fast recipe book only charges preparation time for the required slots.
        int prepSlots = fastBook ? recipe.getIngredients().size() : INPUT_SLOTS;
        setOutput(result, recipe.getCostTime() * 20.0 + 5 * prepSlots);
        return result;
    }

    public void setOutput(ItemStack itemStack, Double time) {
        this.setOutput(IngredientStack.of(itemStack), time);
    }

    public void setOutput(IngredientStack ingredientStack, Double time) {
        this.questCooker = null;
        this.setPreOutput(ingredientStack);
        this.setTickLeft(time);
        this.setTickMax(time);
        this.setChanged();
    }

    public void handleOutput() {
        if (!(level instanceof ServerLevel server) || isWorking() || tickLeft > 0 || preOutput.isEmpty()) return;
        ItemStack result = block.isWillBeFailure(server) ? RDCuisineItems.DARK_CUISINE.createStack() : preOutput.build();
        ItemStack previous = inventory.getItem(OUTPUT_SLOT);
        if (ItemStack.isSameItemSameComponents(previous, result)
                && result.getCount() <= inventory.getMaxStackSize(previous) - previous.getCount()) {
            previous.grow(result.getCount());
        } else {
            inventory.setItem(OUTPUT_SLOT, result.copy());
            if (!previous.isEmpty()) {
                Containers.dropItemStack(server, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), previous);
            }
        }
        preOutput = DEFAULT_WRAPPER_FACTORY.get();
        if (questCooker != null) {
            questCredits.add(new CookCredit(questCooker, result, ResidentQuestCheck.Snapshot.capture(server, worldPosition)));
            questCooker = null;
            flushQuestCredits(server);
        }
        setChanged();
        for (ServerPlayer player : PlayerHelper.getNearbyPlayers(server, worldPosition, 16)) {
            SoundEventPlayUtils.playUISound(player, SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
        }
    }

    private void flushQuestCredits(ServerLevel level) {
        boolean changed = questCredits.removeIf(credit -> ResidentQuestEvents.cooked(
                level.getServer(), credit.owner(), credit.output(), credit.snapshot()));
        if (changed) setChanged();
    }

    public KitchenRecipeType.@Nullable TypeInstance getTypeInstance() {
        if (this.recipeType != null) {
            return this.recipeType;
        }
        Level level = this.level;
        if (level != null) {
            RegistryAccess registryAccess = level.registryAccess();
            this.recipeType = KitchenBlockType.getMatchType(registryAccess, this.block);
            return this.recipeType;
        }
        return null;
    }

    public boolean isWorking() {
        return this.workingState == WorkingState.WORKING;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, this.inventory.getItems());
        view.putDouble("TickMax", this.tickMax);
        view.putDouble("TickLeft", this.tickLeft);
        view.putInt("WorkingState", this.workingState.getId());
        view.storeNullable("PreOutput", IngredientStack.CODEC, this.preOutput);
        view.storeNullable("QuestCooker", UUIDUtil.STRING_CODEC, questCooker);
        view.store("QuestCookCredits", CookCredit.CODEC.listOf(0, 16), questCredits);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        questCooker = view.read("QuestCooker", UUIDUtil.STRING_CODEC).orElse(null);
        questCredits.clear();
        questCredits.addAll(view.read("QuestCookCredits", CookCredit.CODEC.listOf(0, 16)).orElse(List.of()));
        SimpleContainer inventory = new SimpleContainer(INPUT_SLOTS + 1);
        ContainerHelper.loadAllItems(view, inventory.getItems());
        this.inventory = inventory;
        this.tickMax = view.getDoubleOr("TickMax", view.getIntOr("TotalCookingTime", 0));
        this.tickLeft = view.getDoubleOr("TickLeft", view.getIntOr("CookingTime", 0));
        this.workingState = WorkingState.getFromInt(view.getIntOr("WorkingState", 0));
        Optional<IngredientStack> preOutputOptional = view.read("PreOutput", IngredientStack.CODEC);
        if (preOutputOptional.isPresent()) {
            preOutputOptional.ifPresent(preOutput -> this.preOutput = preOutput);
        } else {
            ItemStack target = view.read("cooking", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            this.preOutput = IngredientStack.of(target);
        }
    }

    public KitchenwareBlockEntity get() {
        return this;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? new int[]{OUTPUT_SLOT} : new int[0];
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction dir) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot == OUTPUT_SLOT && dir == Direction.DOWN;
    }

    @Override
    public int getContainerSize() {
        return this.inventory.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return this.inventory.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.inventory.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return this.inventory.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return this.inventory.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.inventory.setItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.inventory.stillValid(player);
    }

    @Override
    public void clearContent() {
        this.inventory.clearContent();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        try (ProblemReporter.ScopedCollector logging = new ProblemReporter.ScopedCollector(this::toString, LogUtils.getLogger())) {
            TagValueOutput tagValue = TagValueOutput.createWithContext(logging, registries);
            this.saveAdditional(tagValue);
            return tagValue.buildResult();
        } catch (Exception any) {
            return super.getUpdateTag(registries);
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Getter
    public enum WorkingState {
        NONE(0),
        NONE_FUEL(1),
        WORKING(2);
        private final int id;

        WorkingState(int id) {
            this.id = id;
        }

        public static WorkingState getFromInt(int id) {
            List<WorkingState> list = Arrays.stream(WorkingState.values()).filter(e -> e.id == id).toList();
            return list.isEmpty() ? NONE : list.getFirst();
        }
    }
}
