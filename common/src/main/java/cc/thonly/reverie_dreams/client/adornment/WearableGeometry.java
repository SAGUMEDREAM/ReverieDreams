package cc.thonly.reverie_dreams.client.adornment;

import com.geckolib.loading.definition.geometry.GeometryBone;
import com.geckolib.loading.definition.geometry.GeometryCube;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Shared box-UV conversion for the authored player wings, horns and tails. */
public final class WearableGeometry {
    private WearableGeometry() {}

    public static void addCubes(PartDefinition parent, GeometryBone bone) {
        int index = 0;
        for (GeometryCube cube : bone.cubes()) {
            var pivot = cube.pivot() == null ? bone.pivot() : cube.pivot();
            var offset = pivot.subtract(bone.pivot());
            var origin = cube.origin().subtract(pivot);
            var size = cube.size();
            var rotation = cube.rotation() == null ? Vec3.ZERO : cube.rotation().scale(Mth.DEG_TO_RAD);
            var uv = cube.uv().uv().orElseThrow();
            var box = CubeListBuilder.create().texOffs((int)uv.u(), (int)uv.v())
                    .addBox((float)origin.x, -(float)(origin.y + size.y), (float)origin.z,
                            (float)size.x, (float)size.y, (float)size.z);
            parent.addOrReplaceChild("cube" + index++, box, PartPose.offsetAndRotation(
                    (float)offset.x, -(float)offset.y, (float)offset.z,
                    (float)rotation.x, (float)rotation.y, (float)rotation.z));
        }
    }
}
