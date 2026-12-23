package cc.thonly.reverie_dreams.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/** A shared key belongs to the other mapping unless the player explicitly uses Alt. */
enum DanmakuKeys {
    DASH(RDKeyMappings.DANMAKU_DASH.value()),
    BOMB(RDKeyMappings.DANMAKU_BOMB.value()),
    CAMERA(RDKeyMappings.STG_CAMERA.value());

    // Keep a swallowed press paired with its repeats even when Alt is released first.
    private static final Set<Integer> captured = new HashSet<>();
    private final KeyMapping key;
    private boolean held;
    private boolean chord;

    DanmakuKeys(KeyMapping key) {
        this.key = key;
    }

    private boolean ambiguous() {
        if (key.isUnbound()) return true;
        for (var action : values()) {
            if (action != this && key.same(action.key)) return true;
        }
        return key.saveString().equals("key.mouse.left");
    }

    private boolean shared(Minecraft mc) {
        for (var other : mc.options.keyMappings) {
            if (key == other || !key.same(other)) continue;
            // e.g. F3+B and F3+V do not own the bare keys.
            if (other.getCategory() == KeyMapping.Category.DEBUG && other != mc.options.keyDebugModifier
                    && other != mc.options.keyDebugOverlay) continue;
            return true;
        }
        return false;
    }

    private Component label(Minecraft mc) {
        if (ambiguous()) return Component.translatableWithFallback("hud.reverie_dreams.combat.rebind", "Rebind");
        var label = key.getTranslatedKeyMessage();
        return shared(mc) ? Component.literal("Alt+").append(label) : label;
    }

    static void hint(Minecraft mc) {
        mc.gui.setOverlayMessage(Component.translatableWithFallback("hud.reverie_dreams.combat.keys",
                "Dash %1$s   Bomb %2$s   STG %3$s", DASH.label(mc), BOMB.label(mc), CAMERA.label(mc)), false);
    }

    static boolean keyboard(long window, int action, KeyEvent event) {
        if (window != Minecraft.getInstance().getWindow().handle()) return false;
        int code = event.key() == GLFW.GLFW_KEY_UNKNOWN ? -1 - event.scancode() : event.key();
        if (action == GLFW.GLFW_REPEAT) return captured.contains(code);
        captured.remove(code);
        if (action != GLFW.GLFW_PRESS || !shortcut(window, event.modifiers(), key -> key.matches(event))) return false;
        captured.add(code);
        return true;
    }

    static boolean mouse(long window, MouseButtonEvent event) {
        return shortcut(window, event.modifiers(), key -> key.matchesMouse(event));
    }

    private static boolean shortcut(long window, int modifiers, Predicate<KeyMapping> matches) {
        if ((modifiers & GLFW.GLFW_MOD_ALT) == 0) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow().handle() != window || !DanmakuCombatClient.canControl(mc) || !DanmakuCombatClient.active()) return false;
        for (var control : values()) {
            if (!matches.test(control.key) || control.ambiguous() || !control.shared(mc)) continue;
            control.chord = true;
            return true;
        }
        return false;
    }

    boolean poll(Minecraft mc) {
        if (!mc.isWindowActive()) captured.clear();
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        boolean pressed = clicked && !held;
        held = key.isDown();
        boolean alternate = chord;
        chord = false;
        if (!pressed && !alternate) return false;
        if (ambiguous()) return false;
        return alternate || !shared(mc);
    }
}
