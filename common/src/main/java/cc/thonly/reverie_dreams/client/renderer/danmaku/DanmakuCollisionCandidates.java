package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.mixin.client.DanmakuCollisionGetterAccessor;
import cc.thonly.reverie_dreams.mixin.client.DanmakuCollisionLevelAccessor;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** The same native section query, without targets that cannot be hit by danmaku. */
public final class DanmakuCollisionCandidates {
    private DanmakuCollisionCandidates() {}

    public static List<Entity> query(Level level, Entity source, AABB box, Predicate<? super Entity> matching) {
        var getter = ((DanmakuCollisionLevelAccessor) level).reverieDreams$entityGetter();
        // Custom query implementations and multipart entities retain the loader's native semantics.
        if (getter.getClass() != LevelEntityGetterAdapter.class || !level.dragonParts().isEmpty()
                || !(getter instanceof DanmakuCollisionGetterAccessor accessor)) {
            return null;
        }
        Profiler.get().incrementCounter("getEntities");
        List<Entity> result = new ArrayList<>();
        Consumer<Entity> output = entity -> {
            if (entity != source && matching.test(entity)) {
                result.add(entity);
            }
        };
        accessor.reverieDreams$sections().forEachAccessibleNonEmptySection(box, section -> {
            ((Section) section).reverieDreams$visitCollisionCandidates(box, output);
            return AbortableIterationConsumer.Continuation.CONTINUE;
        });
        return result;
    }

    public interface Section {
        void reverieDreams$visitCollisionCandidates(AABB box, Consumer<Entity> output);
    }

    /** Marks only the native throwable tick predicate, which rejects non-hittable bullets. */
    public record NativePredicate(Predicate<Entity> delegate) implements Predicate<Entity> {
        @Override
        public boolean test(Entity entity) {
            return this.delegate.test(entity);
        }
    }
}
