package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuFamiliar;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.SpellCastOrigin;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A moving anchor can have an empty child pattern and still needs its display. */
public final class DanmakuFamiliarEntity extends SpellDisplay {
    private final SpellCastOrigin parent;
    private final DanmakuFamiliar spec;
    private final boolean relative;

    private DanmakuFamiliarEntity(ServerLevel level, SpellCastOrigin parent, DanmakuFamiliar spec, boolean relative) {
        super(level, parent.feet());
        this.parent = parent;
        this.spec = spec;
        this.relative = relative;
        setItemStack(DanmakuTypes.FAMILIAR.display(-1));
        display().setBillboard(Display.Billboard.CENTER);
        display().setItemDisplayTransform(ItemDisplayTransform.GROUND);
        follow();
    }

    public static @Nullable DanmakuFamiliarEntity spawn(ServerLevel level, SpellCastOrigin parent,
                                                        DanmakuFamiliar spec, boolean relative) {
        var familiar = new DanmakuFamiliarEntity(level, parent, spec, relative);
        return level.isPositionEntityTicking(familiar.blockPosition()) && level.addFreshEntity(familiar)
                && !familiar.isRemoved() ? familiar : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!parent.update() || spec.duration() > 0 && tickCount >= spec.duration()) {
            discard();
            return;
        }
        follow();
        if (!((ServerLevel) level()).isPositionEntityTicking(blockPosition())) discard();
    }

    private void follow() {
        var offset = spec.offset();
        float radius = spec.orbitRadius();
        if (radius > 0) {
            double angle = Math.toRadians(tickCount * spec.orbitDegreesPerTick() + spec.orbitStartAngle());
            offset = new Vec3(Math.cos(angle) * radius, offset.y, Math.sin(angle) * radius);
        }
        setPos(parent.feet().add(relative ? DanmakuMath.rotateY(offset, -parent.yaw()) : offset));
        setXRot(parent.pitch());
        setYRot(parent.yaw());
        var spin = new Quaternionf().rotateY((float) Math.toRadians(180 + tickCount * 2.5));
        display().setTransformation(new Transformation(new Vector3f(), spin, new Vector3f(.5f), new Quaternionf()));
    }
}
