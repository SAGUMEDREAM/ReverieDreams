package cc.thonly.reverie_dreams.entity.misc;

import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.bukkit.entity.Display.Brightness;
import org.jetbrains.annotations.Nullable;

/** Each projectile is its actual vanilla display. No proxy mob, second position or saved chunk entity. */
public abstract class SpellDisplay extends Display.ItemDisplay {
    protected @Nullable DanmakuPatternRuntime spellRuntime;

    SpellDisplay(ServerLevel world, Vec3 position) {
        super(EntityType.ITEM_DISPLAY, world);
        setPos(position);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
        var display = display();
        display.setPersistent(false);
        display.setTeleportDuration(1);
        display.setInterpolationDuration(1);
        display.setViewRange(2);
        display.setBrightness(new Brightness(15, 15));
    }

    public final org.bukkit.entity.ItemDisplay display() { return (org.bukkit.entity.ItemDisplay) getBukkitEntity(); }
    public final @Nullable DanmakuPatternRuntime getSpellRuntime() { return spellRuntime; }
    public void setSpellRuntime(DanmakuPatternRuntime runtime) { spellRuntime = runtime; }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        if (spellRuntime != null) {
            spellRuntime.untrack(this);
            spellRuntime = null;
        }
    }
}
