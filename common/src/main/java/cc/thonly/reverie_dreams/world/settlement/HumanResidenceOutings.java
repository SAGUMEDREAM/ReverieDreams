package cc.thonly.reverie_dreams.world.settlement;

import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/** Outdoor discovery has its own lifecycle; reusing a saved indoor job is not an outdoor survey. */
final class HumanResidenceOutings {
    static final long SURVEY_INTERVAL = 1200;
    private List<BlockPos> stops = List.of();
    private long nextSurvey;

    List<BlockPos> stops() { return this.stops; }
    boolean needsSurvey(long now) { return this.stops.isEmpty() && now >= this.nextSurvey; }

    void revalidate(long now, Predicate<BlockPos> usable) {
        if (now < this.nextSurvey || this.stops.isEmpty()) return;
        if (this.stops.stream().noneMatch(usable)) this.stops = List.of();
        else this.nextSurvey = now + SURVEY_INTERVAL;
    }

    void surveyed(Collection<BlockPos> stops, long now) {
        this.stops = stops.stream().map(BlockPos::immutable).distinct().toList();
        // Empty or completely covered neighbourhoods must not cause a full survey every tick.
        this.nextSurvey = now + SURVEY_INTERVAL;
    }
}
