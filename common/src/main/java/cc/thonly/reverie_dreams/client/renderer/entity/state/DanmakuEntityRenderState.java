package cc.thonly.reverie_dreams.client.renderer.entity.state;

import cc.thonly.reverie_dreams.client.renderer.danmaku.OrbRenderBatch;
import cc.thonly.reverie_dreams.client.renderer.danmaku.OrbSpriteCache;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuInstancedRenderer;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class DanmakuEntityRenderState extends EntityRenderState {
    public int opacity = 255;
    public boolean threat;
    public boolean bossEdge;
    public boolean imminent;
    public Vec3 streak = Vec3.ZERO;
    public float halo;
    public OrbSpriteCache.Face[] glowFaces;
    public int glowAlpha;
    public boolean alignToFlight;
    public float flightRotation;
    public Quaternionf flightOrientation;
    public Vec3 trailVelocity = Vec3.ZERO;
    public Vec3 trailAcceleration = Vec3.ZERO;
    public double trailTicks;
    public int trailColor;
    public boolean yinYang;
    public ItemStackRenderState itemRenderState;
    public OrbSpriteCache.Sprite orbSprite;
    public OrbRenderBatch.Frame orbFrame;
    public OrbSpriteCache.Sprite instanceSprite;
    public OrbSpriteCache.Sprite cachedSprite;
    public DanmakuInstancedRenderer.Frame instanceFrame;
    public ItemStack itemStack = ItemStack.EMPTY;
    public DanmakuProperties properties;
    public float scale = 0.5f;
    public boolean tile = false;
    public float xRot;
    public float yRot;
    public float xRotO;
    public float yRotO;
    public float roll;
    public float rollO;
    public float partialTick;
    public boolean display;
}
