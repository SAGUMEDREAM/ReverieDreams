package cc.thonly.reverie_dreams.polymer.block;

import cc.thonly.reverie_dreams.polymer.block.model.TransparentFlatTripWire;
import cc.thonly.reverie_dreams.block.entity.PlateBlockEntity;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.registry.block.CuisineBlockBindings;
import cc.thonly.reverie_dreams.block.kitchen.CuisineBlock;
import cc.thonly.reverie_dreams.block.kitchen.PlateBlock;
import cc.thonly.reverie_dreams.block.kitchen.PlatedDrinks;
import cc.thonly.reverie_dreams.block.kitchen.PlatedFoods;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.item.ItemDisplayContext;
import eu.pb4.factorytools.api.block.FactoryBlock;
import eu.pb4.factorytools.api.virtualentity.BlockModel;
import eu.pb4.factorytools.api.virtualentity.ItemDisplayElementUtil;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.BlockBoundAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.Identifier;

public class PlateImpl implements FactoryBlock, TransparentFlatTripWire {
    public static final Map<ServerLevel, Map<Long, Model>> MAPPING = new Object2ObjectOpenHashMap<>();

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return state.getValue(PlateBlock.SUPPORT) == PlateBlock.Support.FLOOR
                ? TransparentFlatTripWire.super.getPolymerBlockState(state, context) : Blocks.AIR.defaultBlockState();
    }

    @Override
    public @Nullable ElementHolder createElementHolder(ServerLevel world, BlockPos pos, BlockState initialBlockState) {
        var model = new Model(world, initialBlockState.getBlock(), initialBlockState, pos);
        Map<Long, Model> longModelMap = MAPPING.computeIfAbsent(world, w -> new HashMap<>());
        longModelMap.put(pos.asLong(), model);
        return model;
    }

    @Getter
    public static class Model extends BlockModel implements VirtualElement.InteractionHandler {
        private final ServerLevel serverWorld;
        private final Block block;
        private final BlockPos blockPos;
        private final ItemDisplayElement main;
        private PlateBlockEntity blockEntity;
        private final ItemDisplayElement item;
        private final ItemDisplayElement drink = ItemDisplayElementUtil.createSimple();
        private final Map<ServerPlayer, Long> lastUse = new WeakHashMap<>();
        private InteractionElement dishTarget;
        private InteractionElement cupTarget;
        private BlockState lastState;
        private ItemStack lastStack = ItemStack.EMPTY;
        private ItemStack lastDrink = ItemStack.EMPTY;

        public Model(ServerLevel serverWorld, Block block, BlockState initialBlockState, BlockPos blockPos) {
            this.serverWorld = serverWorld;
            this.block = block;
            this.blockPos = blockPos.immutable();

            ItemStack plateModel = new ItemStack(Items.PAPER);
            plateModel.set(DataComponents.ITEM_MODEL, ReverieDreams.id("plated_cuisine/plate"));
            this.main = ItemDisplayElementUtil.createSimple(plateModel);
            this.main.setItemDisplayContext(ItemDisplayContext.NONE);
            this.item = ItemDisplayElementUtil.createSimple();
            this.drink.setItemDisplayContext(ItemDisplayContext.NONE);

            addElement(this.main);
            addElement(this.item);
            layout(initialBlockState, ItemStack.EMPTY, ItemStack.EMPTY);
        }

        public void updateItem(BlockState blockState) {
            BlockEntity current = this.serverWorld.getBlockEntity(this.blockPos);
            if (!(current instanceof PlateBlockEntity plate)) return;
            this.blockEntity = plate;
            ItemStack content = plate.getItem().build();
            var beverage = plate.getDrink().build();
            if (lastState == blockState && ItemStack.matches(content, lastStack) && ItemStack.matches(beverage, lastDrink)) return;
            lastState = blockState;
            lastStack = content;
            lastDrink = beverage;
            layout(blockState, content, beverage);
            tick();
        }

        private static ItemStack display(Identifier id) {
            ItemStack stack = new ItemStack(Items.PAPER);
            stack.set(DataComponents.ITEM_MODEL, id);
            return stack;
        }

        // Offsets are relative to the host block centre. Scale about the model's foot.
        static Vec3 offset(BlockState state, double x, double height) {
            var right = state.getValue(PlateBlock.FACING).getCounterClockWise();
            double shift = (x - 8) / 16;
            return new Vec3(right.getStepX() * shift, state.getValue(PlateBlock.SUPPORT).offset() - .5 + height,
                    right.getStepZ() * shift);
        }

        private void layout(BlockState state, ItemStack food, ItemStack beverage) {
            boolean paired = state.getValue(PlateBlock.HAS_DRINK);
            float yaw = state.getValue(PlateBlock.FACING).toYRot();
            float scale = paired ? (float) PlateBlock.SIDE_SCALE : 1;
            double x = paired ? PlateBlock.DISH_X : 8;
            main.setScale(new Vector3f(scale));
            main.setOffset(offset(state, x, scale / 2));
            main.setRotation(0, yaw);
            var model = CuisineBlockBindings.find(food)
                    .map(binding -> binding.unwrapKey().orElseThrow().identifier().withPrefix("plated_"))
                    .orElseGet(() -> PlatedFoods.MODELS.get(BuiltInRegistries.ITEM.getKey(food.getItem())));
            item.setItem(model == null ? food : display(model));
            item.setItemDisplayContext(model == null ? ItemDisplayContext.GROUND : ItemDisplayContext.NONE);
            item.setScale(new Vector3f(scale));
            item.setOffset(offset(state, x, model == null ? .2 : CuisineBlock.PLATE_SURFACE + scale / 2));
            item.setRotation(0, yaw);

            if (paired) {
                var key = BuiltInRegistries.ITEM.getKey(beverage.getItem());
                var cup = PlatedDrinks.MODELS.getOrDefault(key, PlatedFoods.MODELS.get(key));
                float size = (float) (PlateBlock.CUP_WIDTH / (PlatedDrinks.MODELS.containsKey(key) ? 8 : 16));
                drink.setItem(cup == null ? beverage : display(cup));
                drink.setScale(new Vector3f(size));
                drink.setOffset(offset(state, PlateBlock.CUP_X, size / 2));
                drink.setRotation(0, yaw);
                if (drink.getHolder() == null) addElement(drink);
            } else if (drink.getHolder() != null) {
                removeElement(drink);
            }
            boolean lowered = state.getValue(PlateBlock.SUPPORT) != PlateBlock.Support.FLOOR;
            dishTarget = target(dishTarget, lowered || paired, offset(state, x, 0), paired ? 10 : 14, 2);
            cupTarget = target(cupTarget, paired, offset(state, PlateBlock.CUP_X, 0), PlateBlock.CUP_WIDTH, PlateBlock.CUP_HEIGHT);
        }

        private InteractionElement target(InteractionElement area, boolean needed, Vec3 offset, double width, double height) {
            if (!needed) {
                if (area != null) removeElement(area);
                return null;
            }
            if (area == null) area = new InteractionElement(this);
            area.setSize((float) width / 16, (float) height / 16);
            area.setOffset(offset);
            area.setResponse(true);
            if (area.getHolder() == null) addElement(area);
            return area;
        }

        private BlockHitResult hit(ServerPlayer player) {
            if (player.level() != serverWorld || !player.isAlive() || player.isSpectator()
                    || getAttachment() == null || !serverWorld.hasChunkAt(blockPos)
                    || !serverWorld.getWorldBorder().isWithinBounds(blockPos) || !serverWorld.mayInteract(player, blockPos)
                    || serverWorld.getBlockEntity(blockPos) != blockEntity || blockEntity == null) return null;
            var eye = player.getEyePosition();
            var end = eye.add(player.getLookAngle().scale(player.blockInteractionRange()));
            var ray = serverWorld.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            var hit = PlateBlock.resolveHit(serverWorld, ray);
            return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(blockPos) ? hit : null;
        }

        @Override public void interact(ServerPlayer player, InteractionHand hand, Vec3 ignored, boolean secondary) {
            var hit = hit(player);
            if (hit == null || lastUse.getOrDefault(player, Long.MIN_VALUE) == serverWorld.getGameTime()) return;
            lastUse.put(player, serverWorld.getGameTime());
            player.gameMode.useItemOn(player, serverWorld, player.getItemInHand(hand), hand, hit);
        }

        @Override public void attack(ServerPlayer player) {
            if (hit(player) != null && !player.blockActionRestricted(serverWorld, blockPos, player.gameMode.getGameModeForPlayer()))
                player.gameMode.destroyBlock(blockPos);
        }

        @Override public void pickItem(ServerPlayer player, boolean includeData) {
            if (hit(player) != null) player.connection.handlePickItemFromBlock(new ServerboundPickItemFromBlockPacket(blockPos, includeData));
        }

        @Override
        public void destroy() {
            super.destroy();
            var models = MAPPING.get(this.serverWorld);
            if (models != null) {
                models.remove(this.blockPos.asLong(), this);
                if (models.isEmpty()) MAPPING.remove(this.serverWorld);
            }
        }

        @Override
        public void notifyUpdate(HolderAttachment.UpdateType updateType) {
            if (updateType == BlockBoundAttachment.BLOCK_STATE_UPDATE) {
                updateItem(this.blockState());
            }
            this.tick();
            super.notifyUpdate(updateType);
        }
    }
}
