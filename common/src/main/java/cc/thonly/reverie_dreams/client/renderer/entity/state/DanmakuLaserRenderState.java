package cc.thonly.reverie_dreams.client.renderer.entity.state;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class DanmakuLaserRenderState extends EntityRenderState {
    public boolean traveling;
    public float pitch;
    public float yaw;
    public float beamLength;
    public float beamWidth;
    public int color;
    public boolean active;
    public float remaining;
}
