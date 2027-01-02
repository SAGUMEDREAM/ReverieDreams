package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.ReverieDreamsClient;
import dev.architectury.platform.Platform;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;

/**
 * Keep the public Iris API independent of the optional OpenGL instancing bridge.
 */
public final class IrisShaderStatus {
    private static MethodHandle shadow;
    private static BooleanSupplier active = locateApi();

    private IrisShaderStatus() {
    }

    public static boolean active() {
        return active.getAsBoolean();
    }

    static MethodHandle shadowQuery() {
        return shadow;
    }

    /** A missing query must never turn a shadow map into a color pass. */
    public static boolean colorPass() {
        if (shadow == null) return false;
        try {
            return !(boolean) shadow.invokeExact();
        } catch (Throwable failure) {
            shadow = null;
            ReverieDreamsClient.LOGGER.warn("Cannot identify the Iris shadow pass, disabling danmaku glow", failure);
            return false;
        }
    }

    private static BooleanSupplier locateApi() {
        if (!Platform.isModLoaded("iris")) {
            return () -> false;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            Method status = api.getMethod("isShaderPackInUse");
            shadow = MethodHandles.publicLookup().unreflect(api.getMethod("isRenderingShadowPass")).bindTo(instance);
            return () -> {
                try {
                    return Boolean.TRUE.equals(status.invoke(instance));
                } catch (ReflectiveOperationException | LinkageError ex) {
                    return fallback(ex);
                }
            };
        } catch (ReflectiveOperationException | LinkageError ex) {
            fallback(ex);
            return () -> true;
        }
    }

    private static boolean fallback(Throwable failure) {
        shadow = null;
        ReverieDreamsClient.LOGGER.warn("Iris shader status is unavailable; using stock orb rendering", failure);
        active = () -> true;
        return true;
    }
}
