package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/** Existing terrace meeting places; no architecture or terrain writes. */
public final class HeavenResidentSites {
    public static final Identifier PAVILION = ReverieDreams.id("heaven/peach_pavilion");
    public static final Identifier CLOUD_COURT = ReverieDreams.id("heaven/cloud_court");

    private HeavenResidentSites() {}

    public static Optional<BlockPos> origin(Identifier anchor) {
        if (PAVILION.equals(anchor)) return Optional.of(new BlockPos(40, HeavenTerrain.MEADOW + 1, 136));
        if (CLOUD_COURT.equals(anchor)) return Optional.of(new BlockPos(-40, HeavenTerrain.MEADOW + 1, 112));
        return Optional.empty();
    }
}
