package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.server.level.ServerPlayer;

/** Use the game's actual boarding and alignment code without creating a saved line in a GameTest. */
public final class RopewayTestRide {
    private RopewayTestRide() {}

    public static void align(RopewayCabin cabin, RopewayPath path, double distance, boolean open) {
        cabin.align(3, path, distance, false, open, path.floor(0).add(0, 0, 4));
    }

    public static boolean board(RopewayCabin cabin, ServerPlayer player, int seat) {
        return cabin.seat(player, seat);
    }

    public static boolean stand(RopewayCabin cabin, ServerPlayer player) {
        return cabin.stand(player);
    }
}
