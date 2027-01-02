package cc.thonly.reverie_dreams.block.decor;

import cc.thonly.reverie_dreams.block.base.SeatBlock;
import cc.thonly.reverie_dreams.entity.SeatEntity;
import cc.thonly.reverie_dreams.entity.CushionSeatEntity;
import com.google.common.collect.ImmutableList;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZabutonSupportTest {
    private static Unsafe unsafe;
    private static ZabutonBlock cushion;

    @BeforeAll static void bootstrap() throws Exception {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();
        var singleton = Unsafe.class.getDeclaredField("theUnsafe"); singleton.setAccessible(true);
        unsafe = (Unsafe) singleton.get(null);
        var registry = BuiltInRegistries.BLOCK;
        var holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        var frozen = MappedRegistry.class.getDeclaredField("frozen");
        holders.setAccessible(true); frozen.setAccessible(true);
        Object previous = holders.get(registry); boolean wasFrozen = frozen.getBoolean(registry);
        try {
            frozen.setBoolean(registry, false); holders.set(registry, new IdentityHashMap<>());
            cushion = new ZabutonBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(
                    Registries.BLOCK, Identifier.fromNamespaceAndPath("test", "supported_cushion"))));
        } finally { holders.set(registry, previous); frozen.setBoolean(registry, wasFrozen); }
    }

    @Test void everySupportAndFacingKeepsCollisionOutlineAndRidingSurfaceTogether() throws Exception {
        World world = world();
        for (var support : ZabutonBlock.Support.values()) for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState state = cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, support)
                    .setValue(ZabutonBlock.FACING, facing);
            var visual = state.getVisualShape(world, BlockPos.ZERO, CollisionContext.empty());
            var collision = state.getCollisionShape(world, BlockPos.ZERO);
            assertEquals(support.offsetY(), collision.min(Direction.Axis.Y));
            assertEquals(cushion.seatHeight(state), collision.max(Direction.Axis.Y));
            assertEquals(visual.toAabbs(), collision.toAabbs());
            assertEquals(visual.toAabbs(), state.getShape(world, BlockPos.ZERO).toAabbs());
            var hit = visual.clip(new Vec3(.5, 2, .5), new Vec3(.5, -2, .5), BlockPos.ZERO);
            assertNotNull(hit); assertEquals(cushion.seatHeight(state), hit.getLocation().y);
        }
    }

    @Test void loweredStatesRequireTheCorrespondingSupportWithoutReplacingIt() throws Exception {
        World world = world(); BlockPos host = new BlockPos(0, 3, 0);
        world.states.put(host.below(), Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        assertTrue(cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.HALF).canSurvive(world, host));
        world.states.put(host.below(), Blocks.WHITE_BED.defaultBlockState());
        assertTrue(cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.BED).canSurvive(world, host));
        assertFalse(cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.HALF).canSurvive(world, host));
        world.states.put(host.below(), Blocks.RED_WALL_BANNER.defaultBlockState());
        world.states.put(host.below(2), Blocks.STONE.defaultBlockState());
        assertTrue(cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.BELOW).canSurvive(world, host));
        world.states.put(host.below(), Blocks.STONE.defaultBlockState());
        assertFalse(cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.BELOW).canSurvive(world, host));
        world.states.clear();
        assertFalse(cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, ZabutonBlock.Support.BED).canSurvive(world, host));
        assertEquals(ZabutonBlock.Support.FLOOR, cushion.defaultBlockState().getValue(ZabutonBlock.SUPPORT));
        assertEquals(1.0 / 16, cushion.seatHeight());
    }

    @Test void occupancyTracksHostAboveThePhysicalRidingOriginAndIgnoresAdjacentSeats() throws Exception {
        World world = world(); BlockPos host = new BlockPos(0, 3, 0);
        SeatEntity own = seat(host.below(), new Vec3(.5, 2.0625, .5)); own.setSeatBlockPos(host);
        world.seats.add(own);
        assertTrue(SeatBlock.hasSeatEntity(world, host));
        assertFalse(SeatBlock.hasSeatEntity(world, host.below()));
        assertFalse(SeatBlock.hasSeatEntity(world, host.east()));
        assertEquals(host, own.seatBlockPos());
        assertEquals(host.below(), own.blockPosition());
        SeatEntity legacy = seat(host, new Vec3(.5, 3.0625, .5));
        assertEquals(host, legacy.seatBlockPos());
        BlockState occupied = cushion.defaultBlockState().setValue(SeatBlock.OCCUPIED, true);
        assertFalse(SeatBlock.unlockIfFree(occupied, world, host));
        world.seats.clear();
        assertTrue(SeatBlock.unlockIfFree(occupied, world, host));
        assertFalse(world.states.get(host).getValue(SeatBlock.OCCUPIED));
    }

    @Test void realWorldDdaFindsLoweredSeatsWithoutChangingThePhysicalNetworkHitCell() {
        for (var support : List.of(ZabutonBlock.Support.HALF, ZabutonBlock.Support.BED, ZabutonBlock.Support.BELOW)) {
            ClipWorld world = new ClipWorld(); BlockPos host = new BlockPos(0, 3, 0), physical = host.below();
            BlockState state = cushion.defaultBlockState().setValue(ZabutonBlock.SUPPORT, support);
            world.states.put(host, state);
            world.states.put(physical, switch (support) {
                case HALF -> Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                case BED -> Blocks.WHITE_BED.defaultBlockState();
                default -> Blocks.RED_WALL_BANNER.defaultBlockState();
            });
            double baseY = host.getY() + support.offsetY();
            // This ray never enters the host's Y cell. Directly clipping only the host shape would miss it.
            var sideHit = world.clip(new ClipContext(new Vec3(-2, baseY + .03, .5), new Vec3(2, baseY + .03, .5),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
            assertEquals(HitResult.Type.BLOCK, sideHit.getType()); assertEquals(physical, sideHit.getBlockPos());
            var target = ZabutonSupportInteraction.targetForHit(world.getBlockState(physical), world, sideHit);
            assertNotNull(target); assertEquals(host, target.pos());
            assertEquals(sideHit.getLocation(), target.hostHit(sideHit).getLocation());
            Vec3 packetDelta = sideHit.getLocation().subtract(Vec3.atCenterOf(physical));
            assertTrue(Math.abs(packetDelta.x) < 1 && Math.abs(packetDelta.y) < 1 && Math.abs(packetDelta.z) < 1);
            var standingHit = world.clip(new ClipContext(new Vec3(4, 3.62, .5), new Vec3(.5, baseY + .03, .5),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
            assertEquals(HitResult.Type.BLOCK, standingHit.getType()); assertEquals(physical, standingHit.getBlockPos());
            assertNotNull(ZabutonSupportInteraction.targetForHit(world.getBlockState(physical), world, standingHit));
            var lowerBody = new BlockHitResult(new Vec3(.5, baseY - .2, .5), Direction.NORTH, physical, false);
            assertNull(ZabutonSupportInteraction.targetForHit(world.getBlockState(physical), world, lowerBody));
            world.states.put(new BlockPos(-1, physical.getY(), 0), Blocks.STONE.defaultBlockState());
            var blocked = world.clip(new ClipContext(new Vec3(-2, baseY + .03, .5), new Vec3(2, baseY + .03, .5),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
            assertEquals(new BlockPos(-1, physical.getY(), 0), blocked.getBlockPos());
        }
    }

    @Test void serverOwnsSeatLifetimeWhenClientHostAndPassengerDataAreNotAvailableYet() throws Exception {
        World world = world(); world.client = true;
        SeatEntity seat = seat(new BlockPos(0, 2, 0), new Vec3(.5, 2.5625, .5));
        set(seat, "level", world); set(seat, "passengers", ImmutableList.of());
        var lifecycle = SeatEntity.class.getDeclaredMethod("tickSeatLifecycle"); lifecycle.setAccessible(true);
        for (int tick = 0; tick < 20; tick++) lifecycle.invoke(seat);
        assertTrue(seat.isAlive());
        world.client = false; seat.setSeatBlockPos(new BlockPos(0, 3, 0));
        set(seat, "passengers", ImmutableList.of(seat));
        world.states.put(new BlockPos(0, 3, 0), cushion.defaultBlockState());
        lifecycle.invoke(seat); assertTrue(seat.isAlive());
    }

    private static SeatEntity seat(BlockPos physical, Vec3 origin) throws Exception {
        SeatEntity seat = (SeatEntity) unsafe.allocateInstance(CushionSeatEntity.class);
        set(seat, "position", origin); set(seat, "blockPosition", physical);
        set(seat, "passengers", ImmutableList.of(seat));
        seat.setBoundingBox(new AABB(origin.x-.1, origin.y, origin.z-.1, origin.x+.1, origin.y+.1, origin.z+.1));
        return seat;
    }
    private static void set(Entity entity, String name, Object value) throws Exception {
        var field = Entity.class.getDeclaredField(name); field.setAccessible(true); field.set(entity, value);
    }
    private static World world() throws Exception {
        World world = (World) unsafe.allocateInstance(World.class); world.states = new HashMap<>(); world.seats = new ArrayList<>();
        return world;
    }
    private static final class World extends ServerLevel {
        Map<BlockPos, BlockState> states; List<SeatEntity> seats; boolean client;
        private World() { super(null, null, null, null, null, null, false, 0, List.of(), false); }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public boolean isClientSide() { return client; }
        @Override public BlockState getBlockState(BlockPos pos) { return states.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
        @Override public boolean setBlock(BlockPos pos, BlockState state, int flags) { states.put(pos.immutable(), state); return true; }
        @Override public <T extends Entity> List<T> getEntitiesOfClass(Class<T> type, AABB box, Predicate<? super T> filter) {
            return seats.stream().filter(type::isInstance).map(type::cast).filter(e -> box.intersects(e.getBoundingBox())).filter(filter).toList();
        }
    }

    private static final class ClipWorld implements BlockGetter {
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public BlockState getBlockState(BlockPos pos) { return states.getOrDefault(pos, Blocks.AIR.defaultBlockState()); }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public int getHeight() { return 384; }
        @Override public int getMinY() { return -64; }
        @Override public BlockHitResult clipWithInteractionOverride(Vec3 start, Vec3 end, BlockPos pos, VoxelShape shape, BlockState state) {
            // Equivalent to the production BlockStateBase shape injection, with the real vanilla DDA traversal above it.
            return BlockGetter.super.clipWithInteractionOverride(start, end, pos,
                    ZabutonSupportInteraction.outline(state, this, pos, shape, CollisionContext.empty()), state);
        }
    }
}
