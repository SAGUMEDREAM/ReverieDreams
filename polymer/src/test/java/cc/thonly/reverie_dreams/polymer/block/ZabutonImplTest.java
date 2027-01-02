package cc.thonly.reverie_dreams.polymer.block;

import cc.thonly.reverie_dreams.block.base.SeatBlock;
import cc.thonly.reverie_dreams.block.decor.ThinDecorBlock;
import cc.thonly.reverie_dreams.block.decor.ZabutonBlock;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZabutonImplTest {
    private static final Map<DyeColor, ZabutonBlock> CUSHIONS = new EnumMap<>(DyeColor.class);

    @BeforeAll static void bootstrap() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var registry = BuiltInRegistries.BLOCK;
        var holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        var frozen = MappedRegistry.class.getDeclaredField("frozen");
        holders.setAccessible(true); frozen.setAccessible(true);
        Object previous = holders.get(registry); boolean wasFrozen = frozen.getBoolean(registry);
        try {
            frozen.setBoolean(registry, false); holders.set(registry, new IdentityHashMap<>());
            for (var color : DyeColor.values()) {
                CUSHIONS.put(color, new ZabutonBlock(color, BlockBehaviour.Properties.of().setId(
                        ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("test", color.getName() + "_cushion")))));
            }
        } finally { holders.set(registry, previous); frozen.setBoolean(registry, wasFrozen); }
    }

    @Test void everyColorFacingAndOccupancyUsesCarpetOnlyForFloor() {
        for (var entry : CUSHIONS.entrySet()) {
            var overlay = new ZabutonImpl(entry.getValue());
            for (var support : ZabutonBlock.Support.values()) for (var facing : Direction.Plane.HORIZONTAL)
                for (boolean occupied : new boolean[]{false, true}) {
                    var state = entry.getValue().defaultBlockState().setValue(ZabutonBlock.SUPPORT, support)
                            .setValue(ThinDecorBlock.FACING, facing).setValue(SeatBlock.OCCUPIED, occupied);
                    var proxy = overlay.getPolymerBlockState(state, null);
                    if (support == ZabutonBlock.Support.FLOOR) {
                        assertEquals("minecraft:" + entry.getKey().getName() + "_carpet", BuiltInRegistries.BLOCK.getKey(proxy.getBlock()).toString());
                        assertEquals(1 / 16d, proxy.getCollisionShape(null, BlockPos.ZERO).max(Direction.Axis.Y));
                    } else {
                        assertTrue(proxy.is(Blocks.AIR));
                        assertTrue(proxy.getCollisionShape(null, BlockPos.ZERO).isEmpty(), "no upper-cell ghost collision");
                    }
                    assertTrue(overlay.overridePlayerCollisionsWithPolymer(null, BlockPos.ZERO, state, null));
                }
        }
    }

    @Test void interactionBoxMatchesVisibleSurfaceAndSeatForEverySupport() {
        var block = CUSHIONS.get(DyeColor.BLUE);
        for (var support : ZabutonBlock.Support.values()) {
            var state = block.defaultBlockState().setValue(ZabutonBlock.SUPPORT, support);
            var visual = state.getVisualShape(null, BlockPos.ZERO, CollisionContext.empty()).bounds();
            var offset = ZabutonImpl.interactionOffset(state);
            assertEquals(visual.minY, .5 + offset.y, 1e-9);
            assertEquals(visual.maxY, .5 + offset.y + 1 / 16d, 1e-9);
            assertEquals(visual.maxY, block.seatHeight(state), 1e-9);
            assertEquals(support != ZabutonBlock.Support.FLOOR, ZabutonImpl.lowered(state));
        }
    }
}
