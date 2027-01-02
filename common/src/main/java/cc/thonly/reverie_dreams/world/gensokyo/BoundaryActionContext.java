package cc.thonly.reverie_dreams.world.gensokyo;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * Marks the current server thread as executing a player block interaction, so
 * the Level.setBlock guard can distinguish player-caused writes from world
 * generation and non-player block changes.
 */
public final class BoundaryActionContext {
    private static final ThreadLocal<Boolean> PLAYER_ACTION = ThreadLocal.withInitial(() -> false);

    private static final ThreadLocal<Boolean> PLACING = new ThreadLocal<>();

    public static void enterUse(ItemStack stack) {
        enter();
        PLACING.set(stack.getItem() instanceof BlockItem);
    }

    public static boolean placing() {
        return Boolean.TRUE.equals(PLACING.get());
    }

    private BoundaryActionContext() {
    }

    public static void enter() {
        PLAYER_ACTION.set(true);
    }

    public static void exit() {
        PLAYER_ACTION.remove();
        PLACING.remove();
    }

    public static boolean active() {
        return Boolean.TRUE.equals(PLAYER_ACTION.get());
    }
}