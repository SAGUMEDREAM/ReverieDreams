package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotionState;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Runtime ABI for Common's motion segments, split children and timeline operations. */
public final class BaseDanmakuEntity extends SpellDisplay {
    private final @Nullable Entity owner;
    private final DanmakuMotionState state = new DanmakuMotionState();
    private DanmakuMotion motion;
    private DanmakuType type;
    private DanmakuRules.Properties properties;

    public BaseDanmakuEntity(ServerLevel world, @Nullable Entity owner, Vec3 position, DanmakuType type,
                             int color, DanmakuRules.Properties properties, DanmakuMotion motion) {
        super(world, position);
        this.owner = owner;
        this.type = type;
        this.properties = properties;
        this.motion = motion;
        setItem(type.display(color));
    }

    public @Nullable Entity getOwner() {
        return owner != null && owner.level() == level() && !owner.isRemoved() ? owner : null;
    }

    public void setItem(ItemStack stack) { setItemStack(stack); }
    public DanmakuType bulletType() { return type; }
    public DanmakuRules.Properties properties() { return properties; }
    public DanmakuMotion getDanmakuMotion() { return motion; }
    public void setDanmakuMotion(DanmakuMotion next) { motion = next; }
    public void resetMotionState() { state.reset(); }
    public void freezeMotion(int ticks) { if (ticks > 0) state.freezeUntilTick(state.currentAge() + ticks); }
    public Vec3 currentDirection() { return state.currentDirection(); }
    public double currentSpeed() { return state.currentSpeed(); }

    // Only the swept collision service integrates this displacement. Vanilla displays must keep zero velocity.
    public Vec3 advanceMotion() {
        state.tick(this, motion);
        var step = getDeltaMovement();
        setDeltaMovement(Vec3.ZERO);
        return step;
    }

    public void redirect(Vec3 velocity) {
        setDanmakuMotion(DanmakuMotion.straight(velocity).withOrigin(motion.origin()));
        resetMotionState();
    }

    public void transformBullet(Identifier id, int color, float scale) {
        var transformed = DanmakuModule.service().spellType(id);
        if (transformed == null) return;
        type = transformed;
        setItem(type.display(color));
        properties = type.properties(properties.actualSpeed(), scale, 0);
    }
}
