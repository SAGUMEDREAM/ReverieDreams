package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;

public final class FireflyLight {
    private static LayerLightEventListener engine;
    private static BlockPos source;

    private FireflyLight() {}

    public static int emission(Object listener, long pos, int vanilla) {
        return engine == listener && source != null && source.asLong() == pos ? Math.max(12, vanilla) : vanilla;
    }

    /** The local renderer owns the light. Never place or save light blocks in the world. */
    public static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            engine = null;
            source = null;
            return;
        }
        var lights = client.level.getLightEngine();
        var current = lights.getLayerListener(LightLayer.BLOCK);
        if (current != engine) {
            engine = current;
            source = null;
        }
        var owner = client.player;
        BlockPos next = owner.isAlive() && !owner.isSpectator() && client.level.isDarkOutside()
                && Keepsake.WRIGGLE.wornBy(owner) ? owner.blockPosition().above() : null;
        if (next == null && source == null || next != null && next.equals(source)) return;
        var old = source;
        source = next;
        if (old != null) current.checkBlock(old);
        if (next != null) current.checkBlock(next);
    }
}
