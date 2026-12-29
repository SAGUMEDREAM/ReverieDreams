package cc.thonly.reverie_dreams.client.renderer.danmaku;

import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.nio.ByteBuffer;

/** The original front face, represented by one affine quad instead of its extrusion. */
record DanmakuSpriteQuad(float[] vertices, boolean dyed, boolean translucent, boolean reverseNormal) {
    static final int STRIDE = 80;

    static DanmakuSpriteQuad capture(OrbSpriteCache.Face face, boolean translucent) {
        if (face.normalZ() > -0.999f) return null;
        float[] v = face.vertices();
        if (v.length != 20) return null;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(v[axis] + v[10 + axis] - v[5 + axis] - v[15 + axis]) > 0.00001f) return null;
        }
        var u = new Vector3f(v[5] - v[0], v[6] - v[1], v[7] - v[2]);
        var w = new Vector3f(v[15] - v[0], v[16] - v[1], v[17] - v[2]);
        var normal = u.cross(w);
        if (normal.lengthSquared() < 1.0e-12f) return null;
        return new DanmakuSpriteQuad(v, face.dyed(), translucent,
                normal.dot(face.normalX(), face.normalY(), face.normalZ()) < 0);
    }

    void write(ByteBuffer buffer, Matrix4fc transform, int tint, int light) {
        write(buffer, transform, dyed ? tint : -1, light, 0);
    }

    void write(ByteBuffer buffer, Matrix4fc transform, int color, int light, int flags) {
        float[] v = vertices;
        var origin = transform.transformPosition(v[0], v[1], v[2], new Vector3f());
        var u = transform.transformDirection(v[5] - v[0], v[6] - v[1], v[7] - v[2], new Vector3f());
        var w = transform.transformDirection(v[15] - v[0], v[16] - v[1], v[17] - v[2], new Vector3f());
        buffer.putFloat(origin.x).putFloat(origin.y).putFloat(origin.z);
        buffer.putFloat(u.x).putFloat(u.y).putFloat(u.z);
        buffer.putFloat(w.x).putFloat(w.y).putFloat(w.z);
        for (int i = 0; i < 4; i++) buffer.putFloat(v[i * 5 + 3]).putFloat(v[i * 5 + 4]);
        buffer.putInt(color).putInt(light).putInt(flags | (translucent ? 1 : 0) | (reverseNormal ? 2 : 0));
    }

    boolean edgeOn(Matrix4fc transform) {
        float[] v = vertices;
        var center = transform.transformPosition((v[0] + v[10]) * 0.5f, (v[1] + v[11]) * 0.5f, (v[2] + v[12]) * 0.5f, new Vector3f());
        var normal = transform.transformDirection(0, 0, -1, new Vector3f());
        float facing = normal.dot(center);
        // Near a tangent view the original extrusion carries the visible silhouette.
        return facing * facing <= 0.0064f * normal.lengthSquared() * center.lengthSquared();
    }
}
