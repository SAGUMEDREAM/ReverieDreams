package cc.thonly.reverie_dreams.mixin.world;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Reuse the level's filtered entity query. A whole-box collision would seal the cabin shut. */
@Mixin(EntityGetter.class)
interface RopewayCollisionMixin {
    @WrapOperation(method = "getEntityCollisions", at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/ImmutableList$Builder;add(Ljava/lang/Object;)Lcom/google/common/collect/ImmutableList$Builder;"))
    private ImmutableList.Builder<VoxelShape> reverie$deck(ImmutableList.Builder<VoxelShape> shapes, Object shape,
            Operation<ImmutableList.Builder<VoxelShape>> original, @Local(ordinal = 1) Entity other,
            @Local(argsOnly = true) AABB query) {
        if (!(other instanceof RopewayCabin cabin)) return original.call(shapes, shape);
        for (var panel : cabin.collisionPanels()) {
            if (panel.intersects(query)) shapes.add(Shapes.create(panel));
        }
        return shapes;
    }
}
