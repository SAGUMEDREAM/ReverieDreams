package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.world.netherworld.NetherSpirit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Animated light volumes with fitted faces and articulated fore- and hindwings. */
public final class NetherSpiritRenderer extends EntityRenderer<NetherSpirit, NetherSpiritRenderer.State> {
    private static final Identifier LIGHT = Identifier.withDefaultNamespace("textures/block/white_concrete.png");

    public static final class State extends EntityRenderState {
        NetherSpirit.Kind kind;
        boolean lit;
        float yaw;
        float time;
    }

    public NetherSpiritRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(NetherSpirit entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.kind = entity.kind();
        state.lit = entity.lit();
        state.yaw = entity.getYRot(partialTick);
        state.time = state.ageInTicks + entity.getId() * 7 % 100;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, state.boundingBoxHeight * .5F + .047F * Math.sin(state.time * .13), 0);
        pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(LIGHT), (m, v) -> {
            var glow = new Glow(m, v);
            switch (state.kind) {
                case RETURNING_BUTTERFLY -> glow.butterfly(state.time);
                case GRAVE_LANTERN -> glow.lantern(state.lit, state.time);
                default -> glow.flame(state.kind == NetherSpirit.Kind.FERRY_SPIRIT, state.time);
            }
        });
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private record Glow(PoseStack.Pose pose, VertexConsumer vertices) {
        // Each pair of lobes shares a hinge along the thorax. Sweep and camber change with each beat.
        void butterfly(float t) {
            int plum = 0xff643659;
            float flap = .43F + .46F * (float) Math.sin(t * .48);
            for (int side : new int[]{-1, 1}) {
                wing(side, flap, .19F, .165F, .175F, .19F, 0xffffa5df);
                wing(side, flap + .09F, .13F, -.115F, .125F, .125F, 0xffffc9cb);
                for (int i = 0; i < 2; i++) {
                    float x = side * (.006F + .039F * i);
                    float y = .094F + .074F * i;
                    float z = .012F + .049F * i;
                    panel(x, y, z, x + .055F * side, y + .08F, z + .05F, .009F, i == 0 ? plum : 0xffffcb75);
                }
            }
            band(-.165F, 0, -.092F, plum, .025F, .042F, 0, plum);
            band(.025F, .042F, 0, plum, .119F, .031F, .038F, 0xffa74470);
            band(.119F, .031F, .038F, 0xffa74470, .142F, 0, .05F, 0xffffc781);
        }

        void wing(int side, float flap, float cx, float cy, float rx, float ry, int petal) {
            float tilt = (float) Math.sin(flap), span = (float) Math.cos(flap);
            for (int i = 0; i < 12; i++) {
                for (int layer = 0; layer < 2; layer++) {
                    for (int k = 0; k < 4; k++) {
                        float angle = (float) ((i + (k == 1 || k == 2 ? 1 : 0)) * Math.PI / 6);
                        boolean outer = k < 2;
                        float radius = layer == 0 ? (outer ? 1 : .78F) : (outer ? .78F : 0);
                        float dx = rx * (float) Math.cos(angle) * radius;
                        float dy = ry * (float) Math.sin(angle) * radius;
                        float x = cx + dx + (cy > 0 ? .38F : -.38F) * dy;
                        float y = cy + dy + (cy > 0 ? .55F : -.42F) * dx;
                        float z = y * .42F + tilt * x + .026F * (1 - radius);
                        int color = layer == 0 ? (outer ? 0xff722d65 : 0xffbc538d) : (outer ? petal : 0xfffff6d4);
                        vertex(vertices, pose, side * x * span, y, z, x, y, color);
                    }
                }
            }
        }

        void flame(boolean ferry, float t) {
            int edge = ferry ? 0xff477bc2 : 0xff9376bf;
            int mid = ferry ? 0xff65e6e6 : 0xffffb4cf;
            int core = ferry ? 0xffd9ffff : 0xfffff3cd;
            float width = ferry ? .29F : .225F;
            float sway = .065F * (float) Math.sin(.17 * t);
            float high = ferry ? .16F : .22F;
            band(-.21F, .06F, 0, edge, -.12F, width * .83F, 0, mid);
            band(-.12F, width * .83F, 0, mid, .035F, width, 0, core);
            band(.035F, width, 0, core, high, width * .61F, -.025F, mid);
            band(high, width * .61F, -.025F, mid, high + .095F, .062F, -.09F, edge);
            band(high + .095F, .062F, -.09F, edge, high + .185F + sway, 0, -.14F + sway, mid);
            for (int side : new int[]{-1, 1}) {
                float x = side * width * .255F;
                panel(x, -.066F, flameFace(width, -.066F), x, .022F, flameFace(width, .022F), .024F, 0xff433653);
                panel(x, -.016F, flameFace(width, -.016F) + .001F, x, .008F, flameFace(width, .008F) + .001F, .013F, 0xffffffff);
                // Twin tapering ribbons bend independently with the hovering flame.
                for (int i = 0; i < 7; i++) {
                    ribbon(side, i, ferry, t, core, mid);
                }
            }
        }

        // The front of an octagonal ring is at its apothem, interpolated between the two rings.
        float flameFace(float width, float y) {
            return width * (.83F + .17F * ((y + .12F) / .155F)) * .92388F + .001F;
        }

        void ribbon(int side, int i, boolean ferry, float t, int core, int mid) {
            for (int k = 0; k < 4; k++) {
                float p = (i + (k == 1 || k == 2 ? 1 : 0)) / 7F;
                float x = side * (.07F + .14F * p) + .08F * p * (float) Math.sin(t * .21 - 5 * p);
                float y = -.105F + (ferry ? .10F : -.19F) * p + .07F * (float) Math.sin(t * .18 + side - 6 * p);
                float z = -.085F - p * (ferry ? .85F : .5F);
                float w = (k < 2 ? -1 : 1) * .05F * (1 - p);
                vertex(vertices, pose, x + w * side, y + w, z, p, k < 2 ? 0 : 1, i < 3 ? core : mid);
            }
        }

        void lantern(boolean lit, float t) {
            int frame = 0xff40324c;
            int brass = 0xffd98c50;
            int shade = lit ? 0xfffe8541 : 0xff9c485c;
            int heart = lit ? 0xfffff3a7 : 0xffef9472;
            band(-.31F, 0, 0, brass, -.24F, .24F, 0, frame);
            band(-.24F, .24F, 0, frame, -.18F, .24F, 0, frame);
            band(-.18F, .208F, 0, shade, .01F, .245F, 0, heart);
            band(.01F, .245F, 0, heart, .21F, .208F, 0, shade);
            band(.21F, .3F, 0, frame, .25F, .3F, 0, brass);
            band(.25F, .3F, 0, frame, .34F, .09F, 0, frame);
            band(.34F, .09F, 0, brass, .405F, 0, 0, brass);
            float swing = .045F * (float) Math.sin(t * .14);
            band(-.46F, .047F, swing, shade, -.29F, .02F, 0, brass);
            for (int side : new int[]{-1, 1}) {
                float x = side * .045F;
                panel(x, -.027F, .221F, x, .01F, .2275F, .021F, frame);
                panel(x, .01F, .2275F, x, .057F, .2195F, .021F, frame);
                panel(side * .068F, -.18F, .1932F, side * .082F, .01F, .2275F, .009F, frame);
                panel(side * .082F, .01F, .2275F, side * .068F, .21F, .1932F, .009F, frame);
            }
        }

        void band(float y, float r, float z, int color, float y2, float r2, float z2, int color2) {
            for (int i = 0; i < 8; i++) {
                float a = (float) (Math.PI * .25 * (i - .5));
                float b = a + (float) Math.PI * .25F;
                float ax = (float) Math.sin(a), az = (float) Math.cos(a);
                float bx = (float) Math.sin(b), bz = (float) Math.cos(b);
                vertex(vertices, pose, ax * r, y, z + az * r, 0, 1, color);
                vertex(vertices, pose, bx * r, y, z + bz * r, 1, 1, color);
                vertex(vertices, pose, bx * r2, y2, z2 + bz * r2, 1, 0, color2);
                vertex(vertices, pose, ax * r2, y2, z2 + az * r2, 0, 0, color2);
            }
        }

        void panel(float x, float y, float z, float x2, float y2, float z2, float w, int color) {
            vertex(vertices, pose, x - w, y, z, 0, 1, color);
            vertex(vertices, pose, x + w, y, z, 1, 1, color);
            vertex(vertices, pose, x2 + w, y2, z2, 1, 0, color);
            vertex(vertices, pose, x2 - w, y2, z2, 0, 0, color);
        }
    }

    private static void vertex(VertexConsumer v, PoseStack.Pose pose, float x, float y, float z, float u, float texV, int color) {
        v.addVertex(pose, x, y, z).setColor(color).setUv(u, texV).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xf000f0).setNormal(pose, 0, 1, 0);
    }
}
