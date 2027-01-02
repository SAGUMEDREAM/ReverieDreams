package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoHouse;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/** Temporary destinations use the existing residents, preserving home stations and disabled roles. */
final class TenjoVisits {
    private record Seat(Identifier guest, int x, int z) {
        Seat(String role, int x, int z) {
            this(ReverieDreams.id("character/" + role), x, z);
        }
    }

    private static final List<Seat> SEATS = List.of(
            new Seat("komakusa_sannyo", 0, -5),
            new Seat("yamashiro_takane", -2, -3),
            new Seat("kawasiro_nitori", 2, -3),
            new Seat("aya", -5, 0)
    );

    private TenjoVisits() {}

    static void update(ServerLevel level) {
        TenjoHouse house = TenjoHouse.open(level);
        boolean ready = house != null && house.present(level);
        for (Seat seat : SEATS) {
            Identifier id = seat.guest();
            BlockPos destination = null;
            if (ready && !ResidentStation.disabled(level, id)) {
                var guest = ResidentCharacters.get(id);
                var feet = house.pos(seat.x(), 2, seat.z());
                if (guest != null && guest.character().identifier().withPrefix("character/").equals(id)
                        && ResidentCharacters.belongsTo(level, guest) && guest.availability().active(level)
                        && ResidentCharacters.loaded(level, feet, guest.walkRadius() + 1)
                        && ResidentCharacters.safe(level, guest, feet, level.getEntity(ResidentStation.instanceId(level, id)))) {
                    destination = feet;
                }
            }
            ResidentStation.visit(level, id, destination);
        }
    }
}
