package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.scene.DreamEndlessGallery;
import cc.thonly.reverie_dreams.world.dream.scene.DreamInvertedShrine;
import cc.thonly.reverie_dreams.world.dream.scene.DreamTrainStation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;

/** Called every five ticks. Only glazed floor patterns can trigger a scene lookup. */
public final class DreamRuinEvents {
    private record Notice(String key, long time) {}
    private static final Map<ServerPlayer, Notice> NOTICES = new WeakHashMap<>();
    private record Cell(int x, int z) {}
    private record Trip(Cell source, Cell destination) {}
    private record Boarding(Cell station, long started, long lastSeen) {}
    private static final Map<ServerPlayer, Boarding> BOARDING = new WeakHashMap<>();
    private static final Map<ServerPlayer, Trip> LAST_TRIP = new WeakHashMap<>();

    private DreamRuinEvents() {}

    public static void tick(ServerPlayer player) {
        Boarding boarding = BOARDING.remove(player);
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                || !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isVehicle() || player.isSleeping()
                || !player.onGround()) return;
        BlockPos floor = player.blockPosition().below();
        var tile = level.getBlockState(floor);
        boolean shrine = tile.is(Blocks.YELLOW_GLAZED_TERRACOTTA) || tile.is(Blocks.RED_GLAZED_TERRACOTTA);
        boolean train = tile.is(Blocks.BLUE_GLAZED_TERRACOTTA) || tile.is(Blocks.ORANGE_GLAZED_TERRACOTTA);
        if (!train && !shrine && !tile.is(Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA) && !tile.is(Blocks.CYAN_GLAZED_TERRACOTTA))
            return;
        int width = DreamArchipelagoLayout.CLUSTER_SPACING;
        int cellX = Math.floorDiv(floor.getX() + width / 2, width);
        int cellZ = Math.floorDiv(floor.getZ() + width / 2, width);
        if (train && !DreamArchipelagoLayout.trainStation(level.getSeed(), cellX, cellZ)) return;
        for (var module : DreamArchipelagoLayout.modules(level.getSeed(), cellX, cellZ)) {
            var scene = module.scene();
            if (!scene.id().equals(train ? DreamTrainStation.ID : shrine ? DreamInvertedShrine.ID : DreamEndlessGallery.ID))
                continue;
            var offset = floor.subtract(module.origin());
            if (!tile.equals(scene.blocks().get(offset))) continue;
            Direction inward = scene.exits().keySet().iterator().next().getOpposite();
            if (tile.is(Blocks.BLUE_GLAZED_TERRACOTTA)) {
                tell(player, "train.platform");
            } else if (train) {
                BlockPos car = transform(module.origin(), inward, DreamTrainStation.CAR);
                if (!level.getBlockState(car).is(Blocks.ORANGE_GLAZED_TERRACOTTA)
                        || !level.getBlockState(car.above(4)).is(Blocks.OCHRE_FROGLIGHT)) return;
                board(player, level, new Cell(cellX, cellZ), boarding);
            } else if (tile.is(Blocks.RED_GLAZED_TERRACOTTA)) {
                tell(player, "shrine.entry");
            } else if (tile.is(Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA)) {
                tell(player, "gallery.entry");
            } else if (shrine) {
                pray(player, level, transform(module.origin(), inward, DreamInvertedShrine.BELL));
            } else {
                cross(player, level, module.origin(), inward, offset);
            }
            return;
        }
    }

    private static BlockPos transform(BlockPos origin, Direction inward, BlockPos local) {
        return origin.relative(inward, local.getX()).relative(inward.getClockWise(), local.getZ()).above(local.getY());
    }

    private static void board(ServerPlayer player, ServerLevel level, Cell station, Boarding boarding) {
        if (!player.isShiftKeyDown()) {
            tell(player, "train.board");
            return;
        }
        long now = level.getGameTime();
        if (boarding == null || !station.equals(boarding.station()) || now - boarding.lastSeen() > 5) {
            BOARDING.put(player, new Boarding(station, now, now));
            tell(player, "train.confirm");
            return;
        }
        BOARDING.put(player, new Boarding(station, boarding.started(), now));
        // A continuous hold can make exactly one attempt, even if the destination is obstructed.
        if (now - boarding.started() < 40 || boarding.lastSeen() - boarding.started() >= 40) return;
        Trip previous = LAST_TRIP.get(player);
        Cell target = previous != null && station.equals(previous.destination())
                ? previous.source() : nearest(level.getSeed(), station);
        if (target == null || !arrive(player, level, target)) {
            tell(player, "train.blocked");
            return;
        }
        BOARDING.remove(player);
        LAST_TRIP.put(player, new Trip(station, target));
        tell(player, "train.arrived");
    }

    /** Search the cheap layout predicate first. Only materialize the selected station's cell. */
    private static Cell nearest(long seed, Cell station) {
        Cell result = null;
        int best = Integer.MAX_VALUE;
        for (int ring = 1; ring <= 10 && ring * ring < best; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    int distance = dx * dx + dz * dz;
                    int x = station.x() + dx, z = station.z() + dz;
                    if (distance < best && DreamArchipelagoLayout.trainStation(seed, x, z)) {
                        result = new Cell(x, z);
                        best = distance;
                    }
                }
            }
        }
        return result;
    }

    private static boolean arrive(ServerPlayer player, ServerLevel level, Cell target) {
        for (var module : DreamArchipelagoLayout.modules(level.getSeed(), target.x(), target.z())) {
            if (!module.scene().id().equals(DreamTrainStation.ID)) continue;
            Direction inward = module.scene().exits().keySet().iterator().next().getOpposite();
            BlockPos platform = transform(module.origin(), inward, DreamTrainStation.PLATFORM);
            BlockPos car = transform(module.origin(), inward, DreamTrainStation.CAR);
            BlockPos feet = platform.above();
            if (!level.getWorldBorder().isWithinBounds(feet) || !level.getWorldBorder().isWithinBounds(car)
                    || platform.getY() <= level.getMinY() || feet.getY() + 2 >= level.getMaxY()) return false;
            level.getChunkAt(platform);
            if (!level.getBlockState(platform).is(Blocks.BLUE_GLAZED_TERRACOTTA)) return false;
            level.getChunkAt(car);
            // Older chunks may predate the train. Never patch a platform into an existing build.
            if (!level.getBlockState(car).is(Blocks.ORANGE_GLAZED_TERRACOTTA)
                    || !level.getBlockState(car.above(4)).is(Blocks.OCHRE_FROGLIGHT)
                    || !level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                    || !level.noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(feet))))
                return false;
            if (!player.teleportTo(level, feet.getX() + .5, feet.getY(), feet.getZ() + .5,
                    EnumSet.noneOf(Relative.class), player.getYRot(), 0, true)) return false;
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            level.playSound(null, feet, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, .8f, 1.35f);
            return true;
        }
        return false;
    }

    private static void pray(ServerPlayer player, ServerLevel level, BlockPos bell) {
        if (!level.isLoaded(bell) || !level.getBlockState(bell).is(Blocks.OCHRE_FROGLIGHT)) return;
        if (player.getXRot() > -55) {
            tell(player, "shrine.look");
            return;
        }
        if (player.hasEffect(MobEffects.SLOW_FALLING) && player.hasEffect(MobEffects.JUMP_BOOST)) return;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 120, 0));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 120, 0));
        level.playSound(null, bell, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, .8f, .75f);
        level.sendParticles(ParticleTypes.END_ROD, bell.getX() + .5, bell.getY() - .2, bell.getZ() + .5,
                24, .8, .25, .8, .04);
        tell(player, "shrine.blessing");
    }

    private static void cross(ServerPlayer player, ServerLevel level, BlockPos origin, Direction inward, BlockPos offset) {
        // Only an ordinary forward crossing loops. Coming down the stairs or sneaking is always safe.
        Vec3 look = player.getLookAngle();
        if (look.x * inward.getStepX() + look.z * inward.getStepZ() <= 0) return;
        int lateral = offset.getZ() * inward.getStepX() - offset.getX() * inward.getStepZ();
        int aisle = Integer.signum(lateral) * DreamEndlessGallery.AISLE;
        BlockPos moon = transform(origin, inward,
                new BlockPos(DreamEndlessGallery.LOOP_X, DreamEndlessGallery.MOON_HEIGHT, aisle));
        if (!level.isLoaded(moon)) return;
        if (!level.getBlockState(moon).is(Blocks.OCHRE_FROGLIGHT) || player.isShiftKeyDown()) {
            tell(player, "gallery.passed");
            return;
        }
        BlockPos feet = transform(origin, inward, new BlockPos(DreamEndlessGallery.RETURN_X, 1, aisle));
        if (!level.isLoaded(feet) || !level.getWorldBorder().isWithinBounds(feet)
                || !level.getBlockState(feet.below()).is(Blocks.SPRUCE_PLANKS)
                || !level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                || !level.noBlockCollision(player, player.getBoundingBox().move(
                        feet.getX() + .5 - player.getX(), feet.getY() - player.getY(), feet.getZ() + .5 - player.getZ())))
            return;
        if (!player.teleportTo(level, feet.getX() + .5, feet.getY(), feet.getZ() + .5,
                EnumSet.noneOf(Relative.class), player.getYRot(), player.getXRot(), true)) return;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        level.playSound(null, feet, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, .8f, .7f);
        tell(player, "gallery.loop");
    }

    private static void tell(ServerPlayer player, String key) {
        long now = player.level().getGameTime();
        Notice previous = NOTICES.get(player);
        if (previous != null && previous.key().equals("train.arrived") && key.equals("train.platform")
                && now - previous.time() < 80) return;
        if (previous != null && previous.key().equals(key) && now - previous.time() < 120) return;
        NOTICES.put(player, new Notice(key, now));
        player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream." + key), true);
    }
}
