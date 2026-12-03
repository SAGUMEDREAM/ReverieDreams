package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.time.TimeFields;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ticks.LevelTicks;
import net.minecraft.world.ticks.ScheduledTick;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;
import java.util.Set;

@Mixin(LevelTicks.class)
public abstract class TimeFieldTicksMixin<T> implements TimeFields.TickQueue {
    @Shadow @Final private Queue<ScheduledTick<T>> toRunThisTick;
    @Shadow @Final private Set<ScheduledTick<?>> toRunThisTickSet;
    @Shadow public abstract void schedule(ScheduledTick<T> entry);
    @Unique private ServerLevel reverie_dreams$level;

    @Override
    public void reverie_dreams$bindTimeFieldLevel(ServerLevel level) {
        this.reverie_dreams$level = level;
    }

    @Inject(method = "runCollectedTicks", at = @At("HEAD"))
    private void reverie_dreams$deferLocalTicks(CallbackInfo ci) {
        ServerLevel level = this.reverie_dreams$level;
        if (level == null || TimeFields.fields(level).isEmpty()) return;
        for (var it = this.toRunThisTick.iterator(); it.hasNext();) {
            ScheduledTick<T> tick = it.next();
            long remaining = TimeFields.remaining(level, tick.pos());
            if (remaining <= 0) continue;
            it.remove();
            this.toRunThisTickSet.remove(tick);
            this.schedule(new ScheduledTick<>(tick.type(), tick.pos(), level.getGameTime() + 1,
                    tick.priority(), tick.subTickOrder()));
        }
    }
}
