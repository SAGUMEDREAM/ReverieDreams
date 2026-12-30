package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoRiverbed.noise;

/** Shallow river-facing chambers. The cross sections also describe the exposed landings. */
final class GenbuRavineCaves {
    private static final double DIAGONAL = Math.sqrt(0.5);
    private static final BlockState LICHEN = Blocks.GLOW_LICHEN.defaultBlockState()
            .setValue(BlockStateProperties.DOWN, true);
    private static final BlockState VINE = Blocks.CAVE_VINES.defaultBlockState()
            .setValue(BlockStateProperties.AGE_25, 25).setValue(BlockStateProperties.BERRIES, true);

    private GenbuRavineCaves() {}

    static @Nullable Section section(int x, int z, double shore, int ground) {
        if (shore < 1.5 || shore > 33) return null;
        // The east cleft faces the afternoon sun. The deeper west hall bends around a rock pier.
        boolean east = x > z + 7836;
        int dx = x - (east ? 10168 : 10166);
        int dz = z - (east ? 2318 : 2344);
        double in = (dx - dz) * DIAGONAL * (east ? 1 : -1);
        double along = (dx + dz) * DIAGONAL;
        if (in < 1.5 || in > 32 || Math.abs(along) > 15) return null;

        double offset = east ? 2.2 : -2.8;
        double portal = 1 - square(along / (east ? 4.7 : 5.6)) - square(in / 18);
        double hall = 1 - square((in - 17) / (east ? 11 : 13)) - square((along - offset) / (east ? 7 : 9));
        double recess = 1 - square((in - 20) / 5.5) - square((along + offset * 2) / 5);
        double arch = Math.max(portal, Math.max(hall, recess * 0.65));
        arch += 0.13 * noise(x, z, 4, 8357);
        if (arch <= 0) return null;
        if (!east && square((in - 17) / 2.1) + square((along + 5.7) / 1.8) < 1) return null;

        boolean landing = in < 4.8;
        // Carry the river's natural steps across the apron. Extending the level chamber
        // to its downstream corner creates a two-block drop across the bank path.
        int floor = landing ? ground : (east ? 674 : 671);
        int clearance = 2 + (int) Math.round(Math.sqrt(arch) * (east ? 6 : 8));
        // Keep a dry, three-block-wide centre line for entering from either end of the shelf.
        boolean path = Math.abs(along) < 1.65 && in <= 23;
        // Short columns emerge through the moss at the back and sides. Leave the vault
        // at its original height and at least two blocks of space above each ledge.
        int ledge = path || in < 8 ? 0 : Math.clamp(
                (int) Math.round(1.25 - 1.8 * arch + noise(x, z, 4.6, 591)), 0, clearance - 2);
        return new Section(floor + ledge, clearance - ledge, landing, path, in);
    }

    private static double square(double n) { return n * n; }

    record Section(int floor, int clearance, boolean landing, boolean path, double depth) {
        int roof(int top) {
            return landing ? floor : Math.max(top, floor + clearance + 4);
        }

        void carve(BlockState[] blocks, int bottom, int x, int z) {
            int base = floor - bottom;
            double moss = noise(x, z, 3.8, 717) + 0.25 * noise(x, z, 2, 338);
            blocks[base] = (moss > 0 ? Blocks.MOSS_BLOCK : Blocks.TUFF).defaultBlockState();
            if (landing) return;
            int ceiling = base + clearance;
            Arrays.fill(blocks, base + 1, ceiling + 1, Blocks.AIR.defaultBlockState());
            blocks[ceiling + 1] = (moss > 0.32 ? Blocks.MOSS_BLOCK : Blocks.SMOOTH_BASALT).defaultBlockState();
            if (moss > 0.12 && !path) {
                blocks[base + 1] = LICHEN;
            }
            // Break up large moss patches with occasional fruit at different hanging heights.
            if (!path && depth > 7 && clearance > 4 && noise(x, z, 1, 195) > 0.86 - 0.10 * moss) {
                int length = 1 + (int) Math.round(noise(x, z, 1, 197));
                Arrays.fill(blocks, ceiling - length + 1, ceiling + 1, Blocks.CAVE_VINES_PLANT.defaultBlockState());
                blocks[ceiling - length] = VINE;
            } else if (moss < -0.52 && clearance > 4) {
                blocks[ceiling] = Blocks.GLOW_LICHEN.defaultBlockState()
                        .setValue(BlockStateProperties.UP, true);
            }
        }
    }
}
