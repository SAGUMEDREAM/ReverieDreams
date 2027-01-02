package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuCraftingModule;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Husk;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Sheep;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.BEAT_BURST;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.GROUND_SKIMMER;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.INTERCEPT_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.NEEDLE_PIERCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.PROXIMITY_SEED;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.RANGE_CONVERGENCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.SHORT_GUIDANCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.WALL_RICOCHET;

/** Isolated lanes above the other smoke fixtures. Only the disposable smoke world is touched. */
final class TrajectorySmokeChecks {
    private final DanmakuService service = DanmakuModule.service();
    private final List<LivingEntity> fixtures = new ArrayList<>();
    private final World world;
    private final Difficulty difficulty;
    private final BiConsumer<Boolean, String> check;
    private UUID needle, bounce, ground, interceptor, interceptable, unmarked;
    private int groundSamples, lastGroundAge = -1;
    private double furthestGroundX, maxHeightError;
    private boolean stoppedAtWall, interceptedBeforeExpiry;
    private LivingEntity first, second, seedTarget, guided, burstTarget;

    TrajectorySmokeChecks(World world, BiConsumer<Boolean, String> check) {
        this.world = world;
        this.difficulty = world.getDifficulty();
        this.check = check;
    }

    private ItemStack ammunition(PlayerTrajectoryType type) {
        var combat = service.rules();
        var base = combat.create("amulet", "red");
        var crafting = DanmakuCraftingModule.rules();
        var installed = crafting.strengthen(new ItemStack[]{base, crafting.createTemplate(type.id())}).output();
        return combat.configure(installed, combat.properties(installed).withDamage(6).withSpeed(1, 1),
                combat.trajectory(installed));
    }

    private <T extends LivingEntity> T subject(Class<T> type, double x, int y, double z) {
        var entity = world.spawn(new Location(world, x, y, z), type, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setSilent(true);
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(false);
        });
        fixtures.add(entity);
        return entity;
    }

    private Location at(double x, double y) { return new Location(world, x, y, 4.5); }

    void start() {
        for (var type : PlayerTrajectoryType.values()) {
            var ids = service.launch(null, ammunition(type), at(3.5, 260), 0, -90);
            check.accept(ids.size() == (type == RANGE_CONVERGENCE ? 2 : 1)
                    && service.snapshots().stream().filter(b -> ids.contains(b.id()))
                    .allMatch(b -> b.duration() == 65 && b.properties().templateId().equals(type.id())),
                    "trajectory launches through production service " + type);
            for (var id : ids) check.accept(service.cancel(id), "trajectory fixture cancellation " + type);
        }

        world.setDifficulty(Difficulty.NORMAL);
        var owner = subject(Sheep.class, 2.5, 210, 4.5);
        burstTarget = subject(Sheep.class, 8.5, 210, 4.5);
        service.launch(owner, ammunition(BEAT_BURST), at(2.5, 210.7), 0, -90);

        world.getBlockAt(7, 218, 4).setType(Material.STONE, false);
        world.getBlockAt(1, 218, 4).setType(Material.STONE, false);
        bounce = service.launch(owner, ammunition(WALL_RICOCHET), at(3.5, 218.5), 0, -90).getFirst();

        first = subject(Husk.class, 5.5, 225, 4.5);
        second = subject(Husk.class, 9.5, 225, 4.5);
        needle = service.launch(owner, ammunition(NEEDLE_PIERCE), at(2.5, 225.8), 0, -90).getFirst();

        for (int x = 1; x <= 12; x++) world.getBlockAt(x, 231, 4).setType(Material.STONE, false);
        world.getBlockAt(10, 232, 4).setType(Material.STONE, false);
        ground = service.launch(owner, ammunition(GROUND_SKIMMER), at(2.5, 232.35), 0, -90).getFirst();

        var trapOwner = subject(Sheep.class, 2.5, 240, 4.5);
        seedTarget = subject(Husk.class, 5.5, 240, 4.5);
        for (int x = 1; x <= 7; x++) world.getBlockAt(x, 239, 4).setType(Material.STONE, false);
        UUID previous = service.launch(trapOwner, ammunition(PROXIMITY_SEED), at(2.5, 240.65), 0, -90).getFirst();
        service.launch(trapOwner, ammunition(PROXIMITY_SEED), at(2.5, 240.65), 0, -90);
        check.accept(!service.cancel(previous), "new seed replaces earlier seed from same owner");

        guided = subject(Husk.class, 10.5, 248, 5.55);
        service.launch(owner, ammunition(SHORT_GUIDANCE), at(2.5, 248.95), 0, -90);

        var other = service.rules().create("amulet", "green");
        var spec = new DanmakuService.LaunchSpec(service.rules().properties(other), .001f, 0, 0, false);
        unmarked = service.launchOne(trapOwner, other, at(5.5, 255.5), 0, 90, spec);
        interceptable = service.launchInterceptable(trapOwner, other, at(7.5, 255.5), 0, 90, spec);
        interceptor = service.launch(owner, ammunition(INTERCEPT_SHOT), at(2.5, 255.5), 0, -90).getFirst();
    }

    // The freeze probe can repeat one age over multiple scheduler ticks.
    void sample() {
        var shots = service.snapshots();
        boolean skimming = false;
        boolean controlActive = false;
        boolean pairActive = false;
        for (var shot : shots) {
            if (shot.id().equals(ground)) {
                skimming = true;
                var at = shot.position();
                if (at.getX() > 4.1 && shot.age() != lastGroundAge) {
                    lastGroundAge = shot.age();
                    groundSamples++;
                    furthestGroundX = Math.max(furthestGroundX, at.getX());
                    maxHeightError = Math.max(maxHeightError, Math.abs(at.getY() - 232.19));
                }
            }
            if (shot.id().equals(unmarked) && shot.age() == 15) controlActive = true;
            if (shot.id().equals(interceptable) || shot.id().equals(interceptor)) pairActive = true;
        }
        // The regular shot in front of the marked one must survive and provides a live game clock.
        if (controlActive) {
            stoppedAtWall = !skimming;
            interceptedBeforeExpiry = !pairActive;
        }
    }

    void finish() {
        try {
            var impacts = service.recentImpacts();
            var failures = new ArrayList<String>();
            BiConsumer<Boolean, String> verify = (ok, description) -> {
                if (ok) check.accept(true, description);
                else failures.add(description);
            };
            verify.accept(impacts.stream().filter(i -> burstTarget.getUniqueId().equals(i.target())).count() == 3,
                    "three timed trajectory rounds reach the same target");
            verify.accept(impacts.stream().filter(i -> i.bullet().equals(bounce) && i.block()).count() == 2,
                    "ricochet hits two walls then stops");
            verify.accept(impacts.stream().filter(i -> i.bullet().equals(needle)).map(DanmakuService.Impact::target)
                            .toList().equals(List.of(first.getUniqueId(), second.getUniqueId())),
                    "needle pierces exactly two distinct minor enemies");
            // Both implementations probe the next floor before moving, so the wall is never an impact.
            long landings = impacts.stream().filter(i -> i.bullet().equals(ground) && i.block()).count();
            verify.accept(landings == 1 && groundSamples >= 6 && maxHeightError < .015
                            && furthestGroundX >= 9.25 && furthestGroundX < 10 && stoppedAtWall,
                    "ground skimmer follows floor and stops before wall (landings=" + landings + ", samples="
                            + groundSamples + ", maxX=" + furthestGroundX + ", heightError=" + maxHeightError
                            + ", stopped=" + stoppedAtWall + ")");
            verify.accept(impacts.stream().anyMatch(i -> seedTarget.getUniqueId().equals(i.target())),
                    "armed seed targets nearby enemy and launches a child");
            verify.accept(impacts.stream().anyMatch(i -> guided.getUniqueId().equals(i.target())),
                    "short guidance corrects a visible off-axis shot");
            verify.accept(interceptable != null && interceptedBeforeExpiry
                            && impacts.stream().noneMatch(i -> i.bullet().equals(interceptable) || i.bullet().equals(interceptor)),
                    "intercept shot removes only the marked hostile projectile before age 15");
            if (!failures.isEmpty()) throw new AssertionError(String.join(" / ", failures));
        } finally {
            fixtures.forEach(LivingEntity::remove);
            world.setDifficulty(difficulty);
        }
    }
}
