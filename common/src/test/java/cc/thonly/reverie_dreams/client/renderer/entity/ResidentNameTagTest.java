package cc.thonly.reverie_dreams.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResidentNameTagTest {
    @Test void fullThrough32ThenSmoothlyFadesUntil48() {
        for (double d : new double[]{0,16,31.99,32}) assertEquals(1F, ResidentNameTag.opacity(d*d));
        assertEquals(0.5F, ResidentNameTag.opacity(40*40), 0.00001F);
        for (double d : new double[]{48,64,1000,Double.NaN,Double.POSITIVE_INFINITY})
            assertEquals(0F, ResidentNameTag.opacity(d*d));
        float previous = 1;
        for (double d=32; d<=48; d+=0.125) {
            float a=ResidentNameTag.opacity(d*d);
            assertTrue(a<=previous && a>=0 && previous-a<0.02F);
            previous=a;
        }
    }

    @Test void textAndBackgroundFadeTogetherWithoutChangingPlacement() {
        var poses=new PoseStack();
        var calls=new ArrayList<Call>();
        ResidentNameTag.submit(state(40),80,0.25F,poses,collector(calls),camera());
        assertEquals(2,calls.size());
        assertEquals(Font.DisplayMode.SEE_THROUGH,calls.get(0).mode());
        assertEquals(64,calls.get(0).alpha());
        assertEquals(32,calls.get(0).background()>>>24);
        assertEquals(Font.DisplayMode.NORMAL,calls.get(1).mode());
        assertEquals(128,calls.get(1).alpha());
        assertEquals(0,calls.get(1).background());
        for (var c:calls) {
            assertEquals(-40F,c.x());
            assertEquals(0.025F,c.pose().m00(),0.00001F);
            assertEquals(-0.025F,c.pose().m11(),0.00001F);
            assertEquals(2.3F,c.pose().m31(),0.00001F);
        }
        assertEquals(new Matrix4f(),poses.last().pose());
    }

    @Test void hiddenNamesDoNotSubmitPotentiallyOpaqueFallbackColors() {
        for (double d:new double[]{47.9,48,64}) {
            var calls=new ArrayList<Call>();
            ResidentNameTag.submit(state(d),80,0.25F,new PoseStack(),collector(calls),camera());
            assertTrue(calls.isEmpty());
        }
        var s=state(1);
        s.nameTag=null;
        var calls=new ArrayList<Call>();
        ResidentNameTag.submit(s,80,0.25F,new PoseStack(),collector(calls),camera());
        s.nameTag=Component.literal("NPC");
        s.nameTagAttachment=null;
        ResidentNameTag.submit(s,80,0.25F,new PoseStack(),collector(calls),camera());
        assertTrue(calls.isEmpty());
    }

    @Test void discreteNamesRemainOneDepthTestedPass() {
        var s=state(32);
        s.isDiscrete=true;
        var calls=new ArrayList<Call>();
        ResidentNameTag.submit(s,80,0.25F,new PoseStack(),collector(calls),camera());
        assertEquals(1,calls.size());
        assertEquals(Font.DisplayMode.NORMAL,calls.getFirst().mode());
        assertEquals(128,calls.getFirst().alpha());
    }

    private static CameraRenderState camera() {
        var c=new CameraRenderState();
        c.orientation=new Quaternionf();
        return c;
    }
    private static EntityRenderState state(double d) {
        var s=new EntityRenderState();
        s.nameTag=Component.literal("NPC");
        s.nameTagAttachment=new Vec3(0,1.8,0);
        s.distanceToCameraSq=d*d;
        return s;
    }
    private record Call(float x,Font.DisplayMode mode,int alpha,int background,Matrix4f pose) {}
    private static SubmitNodeCollector collector(List<Call> calls) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
            new Class[]{SubmitNodeCollector.class},(proxy,method,args)->{
                if (method.getName().equals("submitText"))
                    calls.add(new Call((float)args[1],(Font.DisplayMode)args[5],(int)args[7]>>>24,
                        (int)args[8],new Matrix4f(((PoseStack)args[0]).last().pose())));
                return null;
            });
    }
}