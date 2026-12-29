package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Daily life for authored home residents; explicit settlement assignments take precedence. */
public final class HumanResidenceGoal extends Goal {
    record Site(BlockPos position, boolean workstation) {}

    private final HumanEntity human;
    private List<Site> candidates = List.of();
    private int candidateIndex;
    private final HumanResidenceOutings outings = new HumanResidenceOutings();
    private Site validating;
    private boolean postVerified;
    private boolean returning;
    private boolean gathering;
    private long nextAttempt;
    private long nextSurvey;
    private long nextLeisureCheck;
    private long progressAt;
    private Vec3 progressPosition;
    private int failures;
    private final Map<BlockPos, Long> unavailableTargets = new HashMap<>();
    private BlockPos activeTarget;

    public HumanResidenceGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Stagger departure before 07:00, so setting the clock to day starts every shift. */
    public static SettlementPilotData.Routine routine(HumanEntity human) {
        var resident = HumanVillageStreet.resident(human);
        if (resident != null) return HumanVillageStreet.routine(resident);
        var family = human.farmHousehold();
        int offset = Math.floorMod((family == null ? human.getUUID() : family.id()).hashCode(), 1000);
        return new SettlementPilotData.Routine(600 + offset * 400 / 1000, 11000 + offset, null);
    }

    static boolean isSleepTime(long clock) {
        return Math.floorMod(clock, SettlementPilotData.Routine.DAY) >= 16000;
    }

    static boolean isGatheringTime(SettlementPilotData.Routine routine, long clock) {
        int time = Math.floorMod(clock, SettlementPilotData.Routine.DAY);
        return time >= routine.workEnd() && !isSleepTime(clock);
    }

    @Override
    public boolean canUse() {
        return !this.human.isChild() && this.human.residenceBed() != null && this.human.level() instanceof ServerLevel level
                && !HumanStreetRestGoal.hasNoHome(this.human, level)
                && level.isPositionEntityTicking(this.human.blockPosition())
                && !SettlementPilotData.hasAssignment(this.human) && !SettlementDutyGoal.isInterrupted(this.human);
    }

    @Override
    public boolean canContinueToUse() { return this.canUse(); }

    @Override
    public void start() {
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        navigation.beginPilotControl();
        this.progressPosition = this.human.position();
        this.progressAt = this.human.level().getGameTime();
    }

    @Override
    public void stop() {
        ((SettlementGroundNavigation) this.human.getNavigation()).endPilotControl();
        if (this.human.level() instanceof ServerLevel level)
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(this.human.getUUID());
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        if (!(this.human.level() instanceof ServerLevel level)) return;
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        long now = level.getGameTime();
        var schedule = routine(this.human);
        long clock = level.getOverworldClockTime();
        boolean gather = isGatheringTime(schedule, clock);
        boolean goHome = !gather && !schedule.isWorking(clock);
        if (goHome != this.returning || gather != this.gathering) {
            this.returning = goHome;
            this.gathering = gather;
            this.human.setResidenceActivity(gather ? "going_to_gathering" : goHome ? "returning_home" : "going_to_post");
            this.validating = null;
            this.candidates = List.of();
            this.candidateIndex = 0;
            this.nextSurvey = now;
            this.nextLeisureCheck = now;
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(this.human.getUUID());
            navigation.stopPilotPath();
            this.activeTarget = null;
            this.human.planResidenceLeisure(null, 0, now + 400);
            this.nextAttempt = now;
            this.failures = 0;
            if(!goHome&&!gather&&this.human.residencePost()!=null&&!this.human.residencePostIsWorkstation()
                    && (!level.hasChunkAt(this.human.residencePost())
                    || !level.canSeeSky(this.human.residencePost()))) this.postVerified = false;
        }
        if (this.human.settlementTradeSession().isActive()) {
            navigation.stopPilotPath();
            return;
        }
        if (this.human.position().distanceToSqr(this.progressPosition) >= .25) {
            this.progressPosition = this.human.position();
            this.progressAt = now;
        } else if (!navigation.isDone() && now - this.progressAt > 100) {
            navigation.stopPilotPath();
            this.rejectActiveTarget(now);
            this.defer(now, "route_blocked");
        }
        if (now < this.nextAttempt) return;
        if (goHome) {
            this.rest(level, navigation, now);
        } else if (gather) {
            this.gather(level, navigation, now);
        } else if (!this.postVerified) {
            this.preparePost(level, navigation, now);
        } else {
            this.daytime(level, navigation, now);
        }
    }

    private void gather(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        BlockPos stop = this.human.residenceLeisure();
        if (stop != null && now >= this.nextLeisureCheck) {
            this.nextLeisureCheck = now + 40;
            if (!loadedStand(level, stop) || this.human.residenceLeisureUntil() > 0
                    && now >= this.human.residenceLeisureUntil()) {
                navigation.stopPilotPath();
                this.activeTarget = null;
                this.human.planResidenceLeisure(null, 0, now);
                stop = null;
            }
        }
        if (stop == null) {
            var bed = this.human.residenceBed();
            // Share public destinations, spreading neighbours around the same meeting point.
            if (level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
                var ready = generator.prepareAuthoredStructures(level);
                if (ready.isDone() && !ready.isCompletedExceptionally()) {
                    var places = ready.join().villageVisits().entrySet().stream()
                            .filter(e -> bed.distSqr(e.getKey()) <= 30 * 30 && loadedStand(level, e.getKey())
                                    && level.hasChunkAt(e.getValue()) && !level.getBlockState(e.getValue()).isAir())
                            .sorted(Comparator.comparingDouble(e -> bed.distSqr(e.getKey()))).limit(4).toList();
                    for (var place : places) {
                        var centre = place.getKey();
                        for (int i = 0; i < 12; i++) {
                            var p = centre.offset(this.human.getRandom().nextInt(7) - 3, 0,
                                    this.human.getRandom().nextInt(7) - 3);
                            if (loadedStand(level, p) && !this.isUnavailable(p, now) && !this.claimed(level, p)) {
                                stop = p;
                                break;
                            }
                        }
                        if (stop != null) break;
                    }
                }
            }
            if (stop == null) {
                if (!this.refreshOutdoorStops(level, now)) return;
                int choices = 0;
                for (var p : this.outings.stops()) {
                    if (!loadedStand(level, p) || !level.canSeeSky(p) || this.isUnavailable(p, now) || this.claimed(level, p)) continue;
                    if (this.human.getRandom().nextInt(++choices) == 0) stop = p;
                }
            }
            if (stop == null) {
                this.human.setResidenceActivity("off_duty");
                this.nextAttempt = now + 100;
                return;
            }
            this.human.planResidenceLeisure(stop, 0, now);
        }
        if (this.at(stop)) {
            navigation.stopPilotPath();
            this.activeTarget = null;
            this.failures = 0;
            if (this.human.residenceLeisureUntil() == 0)
                this.human.planResidenceLeisure(stop, now + 240 + this.human.getRandom().nextInt(360), now);
            this.human.setResidenceActivity("gathering");
        } else {
            this.human.setResidenceActivity("going_to_gathering");
            this.move(level, navigation, List.of(stop), now);
        }
    }

    private void rest(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        BlockPos bed = this.human.residenceBed();
        if (SettlementBed.status(this.human, level, bed) != SettlementBed.Status.AVAILABLE) {
            navigation.stopPilotPath();
            this.defer(now, "bed_unavailable");
            return;
        }
        List<BlockPos> approaches = SettlementBed.humanApproaches(level, bed).stream()
                .filter(approach -> !this.isUnavailable(approach, now)).toList();
        boolean onBed = Math.abs(this.human.getY() - bed.getY()) < 1
                && this.human.position().distanceToSqr(Vec3.atBottomCenterOf(bed)) < 1.1;
        if (onBed || approaches.stream().anyMatch(this::at)) {
            navigation.stopPilotPath();
            this.activeTarget = null;
            // Being off duty before departure or after an early return is not bedtime.
            if (isSleepTime(level.getOverworldClockTime())
                    && !this.human.isOnFire() && this.human.hurtTime == 0
                    && !SettlementDutyGoal.hasNearbyFuse(level, this.human)
                    && SettlementBed.trySleep(this.human, level, bed)) {
                this.human.setResidenceActivity("sleeping");
            } else {
                this.human.setResidenceActivity("at_home");
            }
            return;
        }
        if (approaches.isEmpty()) {
            this.defer(now, "home_route_blocked");
            return;
        }
        this.human.setResidenceActivity("returning_home");
        this.move(level, navigation, approaches, now);
    }

    private void preparePost(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        if (this.validating != null) {
            var result = navigation.findResidencePath(level, SettlementBed.humanApproaches(level, this.human.residenceBed()), this.validating.position());
            if (result.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) { this.nextAttempt = now + 2; return; }
            if (result.result() == SettlementGroundNavigation.StartResult.STARTED && !this.claimed(level, this.validating.position())) {
                this.human.setResidencePost(this.validating.position(), this.validating.workstation());
                HumanVillageStreet.rememberPost(this.human, this.validating.position());
                this.postVerified = true;
                if (this.human.residenceNextLeisure() == 0)
                    this.human.planResidenceLeisure(null, 0, now + 200 + Math.floorMod(this.human.getUUID().hashCode(), 600));
                this.human.setResidenceActivity("going_to_post");
                this.failures = 0;
            } else {
                if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE)
                    this.coolDown(this.validating.position(), now);
                this.human.setResidenceActivity("return_route_blocked");
            }
            this.validating = null;
            this.nextAttempt = now + 10;
            return;
        }
        if (this.candidates.isEmpty()) {
            BlockPos saved = this.human.residencePost();
            HumanEconomyData.Account account = HumanEconomy.existing(level) == null ? null
                    : HumanEconomy.existing(level).account(this.human.getUUID());
            boolean savedIsValid = saved != null && validPost(level, saved, this.human.residencePostIsWorkstation())
                    && (account == null || HumanFarmGoal.agricultural(account.profession())
                    || !this.human.residencePostIsWorkstation()
                    || matchingWorkstationNearby(level, saved, account.profession()));
            if (savedIsValid && !this.isUnavailable(saved, now)
                    && saved.getY() <= this.human.residenceBed().getY() - 3
                    && (this.human.residencePostIsWorkstation()||level.canSeeSky(saved))) {
                this.candidates = List.of(new Site(saved, this.human.residencePostIsWorkstation()));
            } else {
                if (now < this.nextSurvey) return;
                if (!SettlementPilotData.getOrCreate(level).takeResidenceSurveyBudget(now)) { this.nextAttempt = now + 1; return; }
                this.candidates = survey(level, this.human.residenceBed(), this.human.getUUID().hashCode())
                        .stream().filter(site -> !this.isUnavailable(site.position(), now)).toList();
                this.outings.surveyed(this.candidates.stream().filter(site -> !site.workstation())
                        .map(Site::position).filter(level::canSeeSky).toList(), now);
                // An indoor floor tile is a fallback, not a lifelong daytime occupation.
                // Keep real counters and profession-specific tools ahead of outdoor free time.
                Set<BlockPos> counters=Set.of();
                if(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator){
                    var ready=generator.prepareAuthoredStructures(level);
                    if(ready.isDone()&&!ready.isCompletedExceptionally())counters=Set.copyOf(ready.join().marketPosts().values());
                }
                var counterPositions=counters;
                this.candidates=this.candidates.stream().sorted(Comparator.comparingInt(site->
                        counterPositions.contains(site.position())?0
                                :account!=null&&matchingWorkstationNearby(level,site.position(),account.profession())?1
                                :level.canSeeSky(site.position()) ? 2
                                :site.position().getY() <= this.human.residenceBed().getY() - 3
                                        ? (site.workstation() ? 3 : 4) : (site.workstation() ? 5 : 6))).toList();
                if (account != null && !HumanFarmGoal.agricultural(account.profession())) {
                    var preferred = this.candidates.stream()
                            .filter(site -> matchingWorkstationNearby(level, site.position(), account.profession())).toList();
                    if (!preferred.isEmpty()) {
                        var fallback = this.candidates.stream().filter(site -> !preferred.contains(site)).toList();
                        var ordered = new ArrayList<>(preferred);
                        ordered.addAll(fallback);
                        this.candidates = List.copyOf(ordered);
                    }
                }
                // An upstairs fallback chosen before a route repair must not pin the resident there forever.
                if (savedIsValid && !this.isUnavailable(saved, now)
                        && this.candidates.stream().noneMatch(site -> site.position().equals(saved))) {
                    var withSavedFallback = new ArrayList<>(this.candidates);
                    withSavedFallback.add(new Site(saved, this.human.residencePostIsWorkstation()));
                    this.candidates = List.copyOf(withSavedFallback);
                }
                this.candidateIndex = 0;
                this.nextSurvey = now + 1200;
            }
        }
        if (this.candidateIndex >= this.candidates.size()) {
            this.candidates = List.of();
            this.candidateIndex = 0;
            this.human.clearResidencePost();
            this.defer(now, "no_reachable_post");
            return;
        }
        Site candidate = this.candidates.get(this.candidateIndex++);
        if (this.claimed(level, candidate.position())) { this.nextAttempt = now + 10; return; }
        var result = navigation.findResidencePath(level, List.of(candidate.position()), null);
        if (result.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) {
            this.candidateIndex--;
            this.nextAttempt = now + 2;
            return;
        }
        if (result.result() == SettlementGroundNavigation.StartResult.STARTED) this.validating = candidate;
        else if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE)
            this.coolDown(candidate.position(), now);
        this.human.setResidenceActivity("checking_commute");
        this.nextAttempt = now + 10;
    }

    private void daytime(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        BlockPos post = this.human.residencePost();
        if (post == null || !validPost(level, post, this.human.residencePostIsWorkstation())) {
            navigation.stopPilotPath();
            this.postVerified = false;
            this.candidates = List.of();
            this.candidateIndex = 0;
            this.human.clearResidencePost();
            this.defer(now, "post_unavailable");
            return;
        }
        var resident = HumanVillageStreet.resident(this.human);
        int profile = resident == null ? 2 : resident.slot();
        BlockPos leisure = this.human.residenceLeisure();
        if (leisure != null && now >= this.nextLeisureCheck) {
            this.nextLeisureCheck = now + 40;
            if (!loadedStand(level, leisure) || this.claimed(level, leisure)
                    || this.human.residenceLeisureUntil() > 0 && now >= this.human.residenceLeisureUntil()) {
                navigation.stopPilotPath();
                this.activeTarget = null;
                this.human.planResidenceLeisure(null, 0, now + 160 + profile * 40);
                leisure = null;
            }
        }
        if (leisure == null && this.at(post) && now >= this.human.residenceNextLeisure()) {
            // Saved downstairs jobs bypass preparePost's survey after reload. Discover outside
            // independently rather than relying on twelve random tiles inside a large room.
            if (!this.refreshOutdoorStops(level, now)) return;
            if (level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
                var structures = generator.prepareAuthoredStructures(level);
                if (structures.isDone() && !structures.isCompletedExceptionally()) {
                    // Prefer a usable household court before considering other nearby visits.
                    for (var destinations : List.of(structures.join().householdVisits(this.human.residenceBed()), structures.join().villageVisits())) {
                        int choices = 0;
                        for (var visit : destinations.entrySet()) {
                            var stop = visit.getKey();
                            double distance = stop.distSqr(post);
                            if (distance < 4 || distance >= 32*32 || this.isUnavailable(stop, now) || !loadedStand(level, stop)
                                    || !level.hasChunkAt(visit.getValue()) || level.getBlockState(visit.getValue()).isAir()
                                    || this.claimed(level, stop)) continue;
                            // Include nearby side/rear yards, while retaining the bounded residence path budget.
                            if (this.human.getRandom().nextInt(++choices) == 0) leisure = stop;
                        }
                        if (leisure != null) break;
                    }
                }
            }
            if (leisure == null) {
                int choices = 0;
                for (var stop : this.outings.stops()) {
                    if (stop.distSqr(post) < 16 || this.isUnavailable(stop, now)
                            || !loadedStand(level, stop) || !level.canSeeSky(stop) || this.claimed(level, stop)) continue;
                    if (this.human.getRandom().nextInt(++choices) == 0) leisure = stop;
                }
            }
            for (int attempt = 0; leisure == null && attempt < 12; attempt++) {
                BlockPos nearby = post.offset(this.human.getRandom().nextInt(9) - 4, 0, this.human.getRandom().nextInt(9) - 4);
                if (nearby.distSqr(post) >= 4 && !this.isUnavailable(nearby, now)
                        && loadedStand(level, nearby) && level.canSeeSky(nearby) && !this.claimed(level, nearby)) {
                    leisure = nearby;
                    break;
                }
            }
            this.human.planResidenceLeisure(leisure, 0, now + 200 + profile * 40);
        }
        BlockPos target = leisure == null ? post : leisure;
        if (this.at(target)) {
            navigation.stopPilotPath();
            this.activeTarget = null;
            this.failures = 0;
            if (leisure != null && this.human.residenceLeisureUntil() == 0)
                this.human.planResidenceLeisure(leisure, now + 120 + profile * 30, this.human.residenceNextLeisure());
            this.human.setResidenceActivity(leisure != null && level.canSeeSky(leisure) ? "resting_outside"
                    : leisure != null ? "daytime_activity"
                    : this.human.residencePostIsWorkstation() ? "at_workstation" : "daytime_activity");
            return;
        }
        this.human.setResidenceActivity(leisure == null ? "going_to_post" : "walking");
        if (!this.move(level, navigation, List.of(target), now) && leisure != null)
            this.human.planResidenceLeisure(null, 0, now + 100);
    }

    private boolean refreshOutdoorStops(ServerLevel level, long now) {
        this.outings.revalidate(now, p -> loadedStand(level, p) && level.canSeeSky(p));
        if (!this.outings.needsSurvey(now)) return true;
        if (!SettlementPilotData.getOrCreate(level).takeResidenceSurveyBudget(now)) {
            this.nextAttempt = now + 2;
            return false;
        }
        this.outings.surveyed(survey(level, this.human.residenceBed(), this.human.getUUID().hashCode()).stream()
                .filter(site -> !site.workstation()).map(Site::position).filter(level::canSeeSky).toList(), now);
        return true;
    }

    private boolean move(ServerLevel level, SettlementGroundNavigation navigation, List<BlockPos> targets, long now) {
        if (!navigation.isDone()) return true;
        this.activeTarget = targets.isEmpty() ? null : targets.getFirst();
        var result = navigation.findResidencePath(level, targets, null);
        switch (result.result()) {
            case STARTED -> {
                this.activeTarget = result.path().getTarget();
                navigation.followResidencePath(result.path());
                this.progressAt = now;
                this.progressPosition = this.human.position();
                this.nextAttempt = now + 20;
                return true;
            }
            case BUDGET_EXHAUSTED -> this.nextAttempt = now + 2 + Math.floorMod(this.human.getUUID().hashCode(), 3);
            case UNAVAILABLE -> {
                this.rejectActiveTarget(now);
                this.defer(now, "route_blocked");
                return false;
            }
        }
        return true;
    }

    private void rejectActiveTarget(long now) {
        BlockPos target = this.activeTarget;
        this.activeTarget = null;
        if (target == null) return;
        this.coolDown(target, now);
        if (target.equals(this.human.residencePost())) {
            this.postVerified = false;
            this.candidates = List.of();
            this.candidateIndex = 0;
            this.validating = null;
            this.human.clearResidencePost();
            this.human.planResidenceLeisure(null, 0, now);
            this.nextSurvey = now;
        } else if (target.equals(this.human.residenceLeisure())) {
            this.human.planResidenceLeisure(null, 0, now + 400);
        }
    }

    private void coolDown(BlockPos target, long now) {
        this.unavailableTargets.put(target.immutable(), now + 1200);
    }

    private boolean isUnavailable(BlockPos target, long now) {
        Long until = this.unavailableTargets.get(target);
        if (until == null) return false;
        if (now < until) return true;
        this.unavailableTargets.remove(target);
        return false;
    }

    private boolean at(BlockPos target) {
        double surface = HumanDoorPassage.floorLevel(this.human.level(), target);
        return Math.abs(this.human.getX() - target.getX() - .5) <= .65
                && Math.abs(this.human.getZ() - target.getZ() - .5) <= .65
                && Math.abs(this.human.getY() - surface) <= .6;
    }

    private void defer(long now, String state) {
        this.human.setResidenceActivity(state);
        if (this.human.residencePost() != null && this.postVerified && !this.returning) {
            this.nextAttempt = now + 20;
            return;
        }
        this.nextAttempt = now + (++this.failures >= 3 ? 600 : 100) + Math.floorMod(this.human.getUUID().hashCode(), 40);
    }

    private boolean claimed(ServerLevel level, BlockPos post) {
        if (HumanVillageStreet.reserved(level, this.human.getUUID(), post)) return true;
        return !level.getEntitiesOfClass(HumanEntity.class, new net.minecraft.world.phys.AABB(post).inflate(48, 20, 48),
                other -> other != this.human && other.isAlive()
                        && (other.residencePost() != null && post.distSqr(other.residencePost()) < 4
                        || other.residenceLeisure() != null && post.distSqr(other.residenceLeisure()) < 4)).isEmpty();
    }

    static boolean loadedStand(ServerLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && level.isPositionEntityTicking(pos) && HumanDoorPassage.standable(chunk, pos)
                && allowedActivitySite(level, pos);
    }

    static boolean allowedActivitySite(ServerLevel level, BlockPos pos) {
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return true;
        var structures = generator.prepareAuthoredStructures(level);
        return structures.isDone() && !structures.isCompletedExceptionally()
                && !structures.join().fixedHumanBuildingAt(pos) && !structures.join().livestockPenAt(pos);
    }

    private static boolean validPost(ServerLevel level, BlockPos pos, boolean workstation) {
        if (!loadedStand(level, pos)) return false;
        if (!workstation) return true;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(side);
            var chunk = level.getChunkSource().getChunkNow(neighbor.getX() >> 4, neighbor.getZ() >> 4);
            if (chunk != null && (isWorkstation(chunk.getBlockState(neighbor)) || isWorkstation(chunk.getBlockState(neighbor.below()))
                    || isWorkstation(chunk.getBlockState(neighbor.above())))) return true;
        }
        return false;
    }

    static boolean matchingWorkstationNearby(ServerLevel level, BlockPos pos, HumanEconomyData.Profession profession) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbor = pos.relative(side);
            var chunk = level.getChunkSource().getChunkNow(neighbor.getX() >> 4, neighbor.getZ() >> 4);
            if (chunk == null) continue;
            for (BlockPos candidate : List.of(neighbor, neighbor.below(), neighbor.above())) {
                BlockState state = chunk.getBlockState(candidate);
                if (state.is(RDBlockTags.RESIDENT_WORKSTATIONS) && workstationMatches(state, profession)) return true;
            }
        }
        return false;
    }

    private static boolean workstationMatches(BlockState state, HumanEconomyData.Profession profession) {
        var block = state.getBlock();
        return switch (profession) {
            case BAKER, TOFU_MAKER, TANNER, FISHER -> block == net.minecraft.world.level.block.Blocks.SMOKER
                    || block == net.minecraft.world.level.block.Blocks.FURNACE;
            case FORESTER, PAPERMAKER, BAMBOO_CUTTER -> block == net.minecraft.world.level.block.Blocks.CRAFTING_TABLE;
            case SCRIBE -> block == net.minecraft.world.level.block.Blocks.LECTERN;
            case CHARCOAL_BURNER -> block == net.minecraft.world.level.block.Blocks.FURNACE;
            case HUNTER -> block == net.minecraft.world.level.block.Blocks.FLETCHING_TABLE;
            case SHEPHERD, SPINNER -> block == net.minecraft.world.level.block.Blocks.LOOM;
            default -> false;
        };
    }

    /** One bounded local survey per dimension/tick, only until a real round trip is found. */
    static List<Site> survey(ServerLevel level, BlockPos bed, int stagger) {
        Map<BlockPos, BlockPos> counters = Map.of();
        if (level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
            var structures = generator.prepareAuthoredStructures(level);
            if (structures.isDone() && !structures.isCompletedExceptionally()) counters = structures.join().marketPosts();
        }
        Set<BlockPos> vendors = new LinkedHashSet<>();
        Set<BlockPos> work = new LinkedHashSet<>(), inside = new LinkedHashSet<>(), outside = new LinkedHashSet<>(), landings = new LinkedHashSet<>();
        for (int x = bed.getX() - 16; x <= bed.getX() + 16; x++) for (int z = bed.getZ() - 16; z <= bed.getZ() + 16; z++) {
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) continue;
            for (int y = Math.max(level.getMinY() + 1, bed.getY() - 16); y <= Math.min(level.getMaxY() - 3, bed.getY() + 3); y++) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = chunk.getBlockState(pos);
                if (isWorkstation(state)) {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        BlockPos stand = pos.relative(side);
                        var standChunk = level.getChunkSource().getChunkNow(stand.getX() >> 4, stand.getZ() >> 4);
                        if (standChunk == null) continue;
                        BlockPos node = HumanDoorPassage.standingNode(standChunk, stand);
                        // A tabletop implement is one block above its operator's feet.
                        if (node == null && standChunk.getBlockState(stand.below()).isAir())
                            node = HumanDoorPassage.standingNode(standChunk, stand.below());
                        if (node == null || !level.isPositionEntityTicking(node)) continue;
                        if (node.equals(counters.get(pos))) vendors.add(node);
                        else work.add(node);
                    }
                } else if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                        && doorNeighborsLoaded(level, pos) && HumanDoorPassage.isPassage(level, pos)) {
                    Direction facing = state.getValue(DoorBlock.FACING);
                    for (Direction side : List.of(facing, facing.getOpposite())) for (int distance = 1; distance <= 4; distance++) {
                        BlockPos stand = pos.relative(side, distance);
                        var standChunk = level.getChunkSource().getChunkNow(stand.getX() >> 4, stand.getZ() >> 4);
                        BlockPos node = standChunk == null ? null : HumanDoorPassage.standingNode(standChunk, stand);
                        if (node != null && level.isPositionEntityTicking(node)) {
                            if (distance == 1 && node.getY() <= bed.getY() - 3) landings.add(node);
                            if (distance >= 2 && level.canSeeSky(node)) outside.add(node);
                        }
                    }
                } else if (y <= bed.getY() && state.isAir()
                        && chunk.getBlockState(pos.below()).isSolidRender() && level.isPositionEntityTicking(pos)
                        && HumanDoorPassage.standable(chunk, pos)) {
                    if (level.canSeeSky(pos)) outside.add(pos);
                    else if (y <= bed.getY() - 3) inside.add(pos);
                }
            }
        }
        Comparator<BlockPos> order = Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(bed::distSqr)
                .thenComparingLong(pos -> pos.asLong() ^ stagger);
        List<Site> result = new ArrayList<>();
        // One preferred spot behind each real counter; still subject to both path checks and claims.
        work.removeAll(vendors);
        vendors.stream().sorted(order).forEach(pos -> result.add(new Site(pos, true)));
        work.stream().filter(pos -> pos.getY() <= bed.getY() - 3).sorted(order).limit(24).forEach(pos -> result.add(new Site(pos, true)));
        inside.stream().sorted(Comparator.comparingDouble(bed::distSqr)).limit(12).forEach(pos -> result.add(new Site(pos, false)));
        // Furniture may separate the nearest room from its stairs. Keep real doorway landings as
        // bounded fallback posts instead of relying on a route over wall-mounted decorations.
        landings.stream().filter(pos -> result.stream().noneMatch(site -> site.position().equals(pos)))
                .sorted(order).limit(8).forEach(pos -> result.add(new Site(pos, false)));
        outside.stream().sorted(order)
                .filter(pos -> allowedActivitySite(level, pos)).limit(20).forEach(pos -> result.add(new Site(pos, false)));
        work.stream().filter(pos -> pos.getY() > bed.getY() - 3).sorted(order).limit(12).forEach(pos -> result.add(new Site(pos, true)));
        return result.stream().filter(site -> allowedActivitySite(level, site.position())).toList();
    }

    private static boolean doorNeighborsLoaded(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            if (level.getChunkSource().getChunkNow(next.getX() >> 4, next.getZ() >> 4) == null) return false;
        }
        return true;
    }

    private static boolean isWorkstation(BlockState state) {
        return state.is(RDBlockTags.RESIDENT_WORKSTATIONS);
    }

    public static void tickSleepingResident(HumanEntity human) {
        if (!human.isSleeping() || !(human.level() instanceof ServerLevel level) || human.residenceBed() == null
                || SettlementPilotData.hasAssignment(human)) return;
        if (!isSleepTime(level.getOverworldClockTime())
                || routine(human).isWorking(level.getOverworldClockTime()) || human.isTame() || human.isLeashed()
                || human.isOnFire() || human.hurtTime > 0 || human.getTarget() != null
                || SettlementDutyGoal.hasNearbyFuse(level, human)
                || SettlementBed.status(human, level, human.residenceBed()) != SettlementBed.Status.AVAILABLE) {
            SettlementBed.wake(human, level);
            human.setResidenceActivity("waking_up");
        }
    }
}
