package cc.thonly.reverie_dreams.world.gensokyo.update;

import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import net.minecraft.server.level.TicketType;

/**
 * Unique nonpersistent, loading-only ticket. Removing it never removes another mod's ticket.
 */
public final class StructureUpdateTickets {
    public static final TicketType UPDATE = new TicketType(0L, TicketType.FLAG_LOADING);
    public static final TicketType TRAVEL = new TicketType(0L, TicketType.FLAG_LOADING);

    private StructureUpdateTickets() {
    }

    public static void initialize() {
        MCBuiltInRegistries.TICKET_TYPE.register("structure_update", () -> UPDATE);
        MCBuiltInRegistries.TICKET_TYPE.register("gensokyo_travel", () -> TRAVEL);
    }
}
