package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/** Meeting points in existing dream scenery, without creating terrain or loading chunks. */
public final class DreamResidentSites {
    public static final Identifier STATION = ReverieDreams.id("dream/huaian_station");

    private DreamResidentSites() {}

    public static Optional<BlockPos> origin(Identifier anchor) {
        return STATION.equals(anchor) ? Optional.of(new BlockPos(0, DreamArchipelagoLayout.FLOOR_Y, 0)) : Optional.empty();
    }
}
