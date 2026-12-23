package cc.thonly.reverie_dreams.client.renderer.blockentity;

import cc.thonly.reverie_dreams.block.entity.PlateBlockEntity;
import cc.thonly.reverie_dreams.api.registry.block.CuisineBlockBindings;
import cc.thonly.reverie_dreams.block.kitchen.CuisineBlock;
import cc.thonly.reverie_dreams.block.kitchen.PlateBlock;
import cc.thonly.reverie_dreams.block.kitchen.PlatedFoods;
import cc.thonly.reverie_dreams.block.kitchen.PlatedDrinks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import cc.thonly.reverie_dreams.client.renderer.blockentity.state.PlateBlockEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class PlateBlockEntityRenderer implements BlockEntityRenderer<PlateBlockEntity, PlateBlockEntityRenderState> {
    private final ItemModelResolver itemModelResolver;
    private final BlockModelResolver blockModelResolver;
    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

    public PlateBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemModelResolver = ctx.itemModelResolver();
        this.blockModelResolver = ctx.blockModelResolver();
    }

    @Override
    public PlateBlockEntityRenderState createRenderState() {
        return new PlateBlockEntityRenderState();
    }

    @Override
    public void extractRenderState(PlateBlockEntity be, PlateBlockEntityRenderState state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPosition, breakProgress);
        state.ingredientStack = be.getItem();
        state.yaw = be.getBlockState().getValue(PlateBlock.FACING).toYRot();
        state.offsetY = be.getBlockState().getValue(PlateBlock.SUPPORT).offset();
        state.drinkRenderState.clear();
        state.paired = !be.getDrink().isEmpty();
        if (state.paired) {
            var drink = be.getDrink().build();
            var key = be.getDrink().typeHolder().unwrapKey().orElseThrow().identifier();
            var model = PlatedDrinks.MODELS.getOrDefault(key, PlatedFoods.MODELS.get(key));
            // Fit native item models by their own bounds, including any handles.
            state.modeledDrink = PlatedDrinks.MODELS.containsKey(key);
            if (model != null) drink.set(DataComponents.ITEM_MODEL, model);
            this.itemModelResolver.updateForTopItem(state.drinkRenderState, drink, ItemDisplayContext.NONE,
                    be.getLevel(), null, (int) be.getBlockPos().asLong());
        }
        state.cuisineRenderState.clear();
        state.itemRenderState.clear();
        if (state.ingredientStack.isEmpty()) return;

        var cuisine = CuisineBlockBindings.find(state.ingredientStack.typeHolder());
        state.hasCuisineModel = cuisine.isPresent();
        if (state.hasCuisineModel) {
            this.blockModelResolver.update(state.cuisineRenderState, cuisine.orElseThrow().value().defaultBlockState(), DISPLAY_CONTEXT);
            return;
        }

        var stack = state.ingredientStack.build();
        var display = state.ingredientStack.typeHolder().unwrapKey().map(key -> PlatedFoods.MODELS.get(key.identifier()));
        state.standalone = display.isPresent();
        // Feast blocks and pies can have a flat item sprite without a FOOD component.
        boolean nativeDish = state.ingredientStack.typeHolder().unwrapKey()
                .map(key -> key.identifier().getNamespace().equals("farmersdelight")).orElse(false);
        state.laidFlat = !state.standalone && (stack.has(DataComponents.FOOD) || nativeDish);
        display.ifPresent(id -> stack.set(DataComponents.ITEM_MODEL, id));
        var context = state.standalone || state.laidFlat ? ItemDisplayContext.NONE : ItemDisplayContext.GROUND;
        this.itemModelResolver.updateForTopItem(state.itemRenderState, stack, context, be.getLevel(), null, (int) be.getBlockPos().asLong());
        if (nativeDish && state.itemRenderState.getModelBoundingBox().getZsize() > 0.125) {
            state.laidFlat = false;
            this.itemModelResolver.updateForTopItem(state.itemRenderState, stack, ItemDisplayContext.GROUND,
                    be.getLevel(), null, (int) be.getBlockPos().asLong());
        }
    }

    @Override
    public void submit(PlateBlockEntityRenderState state,
                       PoseStack poseStack,
                       SubmitNodeCollector nodeCollector,
                       CameraRenderState cameraRenderState
    ) {
        if (!state.paired && state.ingredientStack.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5, state.offsetY, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        if (state.paired) {
            poseStack.pushPose();
            poseStack.translate((PlateBlock.CUP_X - 8) / 16, 0, 0);
            if (state.modeledDrink) {
                // Cup models span the middle eight pixels, with their foot at y=0.
                float scale = (float) (PlateBlock.CUP_WIDTH / 8);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0, 0.5, 0);
            } else {
                var bounds = state.drinkRenderState.getModelBoundingBox();
                float scale = (float) (PlateBlock.CUP_WIDTH / 16 / Math.max(0.5,
                        Math.max(Math.max(bounds.getXsize(), bounds.getZsize()), bounds.getYsize() * PlateBlock.CUP_WIDTH / PlateBlock.CUP_HEIGHT)));
                poseStack.scale(scale, scale, scale);
                poseStack.translate(-bounds.getCenter().x, -bounds.minY, -bounds.getCenter().z);
            }
            state.drinkRenderState.submit(poseStack, nodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
            poseStack.translate((PlateBlock.DISH_X - 8) / 16, 0, 0);
        }
        if (state.ingredientStack.isEmpty()) {
            poseStack.popPose();
            return;
        }
        poseStack.translate(0, CuisineBlock.PLATE_SURFACE, 0);
        if (state.paired) {
            float scale = (float) PlateBlock.SIDE_SCALE;
            poseStack.scale(scale, scale, scale);
        }
        if (state.hasCuisineModel) {
            poseStack.translate(-0.5, 0, -0.5);
            state.cuisineRenderState.submit(poseStack, nodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        } else {
            if (state.standalone) {
                // Item rendering centers the authored 0..16 model on all three axes.
                poseStack.translate(0, 0.5, 0);
            } else if (state.laidFlat) {
                // Fit unknown mod food inside the rim even at a diagonal.
                var bounds = state.itemRenderState.getModelBoundingBox();
                double width = Math.hypot(bounds.getXsize(), bounds.getYsize());
                float scale = (float) Math.min(1, 0.74 / Math.max(width, 0.01));
                poseStack.scale(scale, scale, scale);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90));
                poseStack.translate(-bounds.getCenter().x, -bounds.getCenter().y, -bounds.minZ);
            } else {
                poseStack.translate(0, 0.2 - CuisineBlock.PLATE_SURFACE, 0);
            }
            state.itemRenderState.submit(poseStack, nodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
        poseStack.popPose();
    }
}
