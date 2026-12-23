package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.client.camera.STGCameraController;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import net.minecraft.client.CameraType;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuResources;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Action;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import dev.architectury.networking.NetworkManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class DanmakuCombatClient {
    private static LocalPlayer owner;
    private static LivingEntity locked;
    private static DanmakuFeedback feedback;
    private static int cooldown;
    private static final DanmakuDashBuffer dashBuffer = new DanmakuDashBuffer();
    private static int awaitingLock;
    private static float lastYaw, lastPitch;
    private static int freeLookTicks;
    private static int cooldownDuration = DanmakuCombat.COOLDOWN;
    private static DanmakuCombatPacket.Status status;
    private static int bombs;
    private static boolean bombCooling;
    private static final Component SPIRIT = Component.translatableWithFallback("hud.reverie_dreams.spirit", "Spirit");
    private static final Component GRAZE = Component.translatableWithFallback("hud.reverie_dreams.graze", "Graze");
    private static final Component FLIGHT = Component.translatableWithFallback("hud.reverie_dreams.flight", "Flight");

    private DanmakuCombatClient() {}

    static boolean canControl(Minecraft mc) {
        return mc.player != null && mc.getCameraEntity() == mc.player && mc.isWindowActive()
                && mc.mouseHandler.isMouseGrabbed() && !mc.isPaused() && !mc.options.keyDebugModifier.isDown() && mc.screen == null && mc.getOverlay() == null
                && NetworkManager.canServerReceive(DanmakuCombatPacket.INPUT);
    }

    public static boolean keyboard(long window, int action, KeyEvent event) {
        return DanmakuKeys.keyboard(window, action, event);
    }

    public static boolean mouse(long window, MouseButtonEvent event) {
        return DanmakuKeys.mouse(window, event);
    }

    private static void hint(Minecraft mc, String key, String fallback) {
        mc.gui.setOverlayMessage(Component.translatableWithFallback("hud.reverie_dreams.combat." + key, fallback), false);
    }

    public static boolean toggle(long window) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow().handle() != window || !canControl(mc) || !DanmakuCombat.armed(mc.player)) return false;
        awaitingLock = active() ? 0 : 40;
        if (awaitingLock > 0 && !mc.player.isPassenger()) {
            // A click can precede the next vanilla movement update after a flick.
            var player = mc.player;
            player.connection.send(new ServerboundMovePlayerPacket.Rot(
                    player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
        }
        NetworkManager.sendToServer(new DanmakuCombatPacket(Action.TOGGLE_LOCK, 0, 0));
        return true;
    }

    public static void receive(DanmakuCombatPacket.Cue cue) {
        if (feedback != null && active() && locked.getId() == cue.targetId()
                && Minecraft.getInstance().getCameraEntity() == owner) {
            feedback.play(owner, cue.effect());
        }
    }

    public static void receive(DanmakuCombatPacket.Status status) {
        LivingEntity previous = locked;
        LocalPlayer previousOwner = owner;
        Minecraft mc = Minecraft.getInstance();
        locked = mc.level != null && status.targetId() >= 0
                && mc.level.getEntity(status.targetId()) instanceof LivingEntity target ? target : null;
        owner = locked == null ? null : mc.player;
        if (previous != locked || previousOwner != owner) {
            dashBuffer.clear();
            freeLookTicks = 0;
            if (owner != null) {
                lastYaw = owner.getYRot();
                lastPitch = owner.getXRot();
            }
        }
        if (awaitingLock > 0 && status.targetId() < 0 && canControl(mc) && DanmakuCombat.armed(mc.player)) {
            hint(mc, "miss", "No target in sight");
        }
        awaitingLock = 0;
        if (status.cooldown() > cooldown + 1 || cooldown == 0 && status.cooldown() > 0) {
            cooldownDuration = status.cooldown();
        }
        cooldown = status.cooldown();
        if (!active() || mc.getCameraEntity() != owner) {
            feedback = null;
        } else if (feedback == null || previous != locked || previousOwner != owner) {
            feedback = new DanmakuFeedback(owner);
            DanmakuKeys.hint(mc);
        } else {
            var before = DanmakuCombatClient.status;
            if (status.grazes() > before.grazes()) feedback.graze();
            if (status.flightTicks() >= 0 && status.flightTicks() < before.flightTicks()) feedback.flight(owner);
        }
        DanmakuCombatClient.status = status;
        if (owner != null) countBombs();
    }

    public static boolean active() {
        return locked != null && owner == Minecraft.getInstance().player && owner != null
                && locked.level() == owner.level() && !locked.isRemoved() && locked.isAlive()
                && DanmakuCombat.armed(owner);
    }

    private static void countBombs() {
        var bomb = RDItems.BOMB.asItem();
        ItemStack sample = owner.getOffhandItem();
        bombs = sample.is(bomb) ? sample.getCount() : 0;
        for (ItemStack stack : owner.getInventory().getNonEquipmentItems()) {
            if (!stack.is(bomb)) continue;
            sample = stack;
            bombs += stack.getCount();
        }
        bombCooling = bombs > 0 && owner.getCooldowns().isOnCooldown(sample);
    }

    private static void trackTarget(Minecraft mc) {
        float yaw = owner.getYRot(), pitch = owner.getXRot();
        // Keep a stable playfield in STG. Leave mouse input and other cameras in control.
        if (STGCameraController.Instance.get().isEnabled() || mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT
                || owner.isPassenger() || owner.isFallFlying() || owner.isSleeping()
                || Math.abs(Mth.wrapDegrees(yaw - lastYaw)) > 0.25f || Math.abs(pitch - lastPitch) > 0.25f) {
            freeLookTicks = 6;
        }
        if (freeLookTicks > 0) {
            freeLookTicks--;
        } else if (owner.hasLineOfSight(locked)) {
            Vec3 delta = locked.getBoundingBox().getCenter().subtract(owner.getEyePosition());
            if (delta.horizontalDistance() > 0.45) {
                var aim = DanmakuCombat.Aim.towards(delta);
                owner.setYRot(yaw + followStep(aim.yaw() - yaw, 12));
                owner.setXRot(pitch + followStep(aim.pitch() - pitch, 6));
            }
        }
        lastYaw = owner.getYRot();
        lastPitch = owner.getXRot();
    }

    static float followStep(float error, float limit) {
        float angle = Mth.wrapDegrees(error);
        if (Math.abs(angle) <= 1) return 0;
        return Math.clamp(angle * 0.36f, -limit, limit);
    }

    public static void tick(Minecraft mc) {
        boolean bomb = DanmakuKeys.BOMB.poll(mc);
        boolean dash = DanmakuKeys.DASH.poll(mc);
        if (awaitingLock > 0) awaitingLock--;
        if (!active()) {
            dashBuffer.clear();
            owner = null;
            locked = null;
            feedback = null;
            return;
        }
        if (mc.getCameraEntity() != owner) feedback = null;
        else if (feedback != null && !mc.isPaused()) feedback.tick(owner, locked);
        if (cooldown > 0 && !mc.isPaused()) cooldown--;
        countBombs();
        if (!canControl(mc)) {
            dashBuffer.clear();
            return;
        }
        trackTarget(mc);
        if (bomb) {
            if (bombs == 0) hint(mc, "no_bomb", "No Bomb in inventory");
            else if (bombCooling) hint(mc, "bomb_cooldown", "Bomb on cooldown");
            else NetworkManager.sendToServer(new DanmakuCombatPacket(Action.BOMB, 0, 0));
        }
        if (dash) {
            if (status.spirit() < DanmakuResources.DASH_COST) hint(mc, "spirit", "Dash needs 20 spirit");
            else if (!dashBuffer.offer(cooldown, mc.options.keyUp.isDown(), mc.options.keyDown.isDown(),
                    mc.options.keyLeft.isDown(), mc.options.keyRight.isDown())) {
                hint(mc, "cooldown", "Dash on cooldown");
            }
        }
        var input = dashBuffer.poll(cooldown, status.spirit());
        if (input != null) NetworkManager.sendToServer(new DanmakuCombatPacket(Action.DASH, input.forward(), input.right()));
    }

    public static void submit(PoseStack poses, Vec3 camera, SubmitNodeCollector output) {
        Minecraft mc = Minecraft.getInstance();
        if (feedback == null || !active() || mc.getCameraEntity() != owner) return;
        feedback.submit(owner, locked, camera, poses, output, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    public static void draw(GuiGraphicsExtractor g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.getCameraEntity() != owner || mc.options.hideGui) return;
        drawResources(g, mc);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (feedback != null) feedback.draw(g, cx, cy, partial);
        if (owner.hasLineOfSight(locked)) {
            Vec3 pos = locked.getPosition(partial);
            Vec3 point = mc.gameRenderer.projectPointToScreen(pos.add(0, locked.getBbHeight() * .5, 0));
            if (point.z >= 0 && point.z <= 1 && Math.abs(point.x) <= 1 && Math.abs(point.y) <= 1) {
                Vec3 head = mc.gameRenderer.projectPointToScreen(pos.add(0, locked.getBbHeight(), 0));
                int x = (int) Math.round((1 + point.x) * cx);
                int y = (int) Math.round((1 - point.y) * cy);
                int top = (int) Math.round((1 - head.y) * cy);
                int gap = feedback == null ? 0 : feedback.lockRadius(partial) - 9;
                int radius = Math.clamp(Math.round((y - top) * locked.getBbWidth() / locked.getBbHeight()), 7, 40);
                drawLock(g, x, y, radius + 3 + gap, Math.max(9, Math.min(y - 12, top - 8)));
            }
            if (owner.isShiftKeyDown()) {
                int x = cx, y = cy;
                if (!mc.options.getCameraType().isFirstPerson()) {
                    Vec3 body = mc.gameRenderer.projectPointToScreen(owner.getPosition(partial).add(0, owner.getBbHeight() * .5, 0));
                    x = (int) Math.round((1 + body.x) * cx);
                    y = (int) Math.round((1 - body.y) * cy);
                }
                g.fill(x - 3, y - 3, x + 4, y + 4, 0xff6d2429);
                g.fill(x - 2, y - 2, x + 3, y + 3, 0xffffeed8);
                g.fill(x - 1, y - 1, x + 2, y + 2, 0xffbd4940);
            }
        }
    }

    private static final int INK = 0xff28192e;
    private static final int PAPER = 0xfffff9e8;
    private static final int GOLD = 0xffffdf8b;
    private static final int VERMILION = 0xffee4952;
    private static final int JADE = 0xff74d6cd;

    // Folded paper vanes, mirrored about the target. The centre stays open for bullets.
    private static void drawLock(GuiGraphicsExtractor g, int x, int y, int radius, int top) {
        for (int sign = -1; sign <= 1; sign += 2) {
            int tip = x + sign * radius;
            for (int i = -6; i <= 6; i++) {
                int offset = Math.abs(i);
                int u = tip + sign * offset;
                int v = y + i;
                g.fill(u - 3, v, u + 4, v + 1, INK);
                if (offset == 6) continue;
                g.fill(u - 2, v, u + 3, v + 1, i < 0 ? PAPER : GOLD);
                int fold = u + sign;
                g.fill(fold - 1, v, fold + 2, v + 1, i < 0 ? VERMILION : 0xffba2540);
            }
        }
        float fraction = Math.clamp(locked.getHealth() / locked.getMaxHealth(), 0f, 1f);
        g.fill(x - 19, top - 2, x + 20, top + 2, INK);
        g.fill(x - 17, top - 1, x + 18, top + 1, 0xff693044);
        int end = x - 17 + Math.round(35 * fraction);
        if (end > x - 17) {
            g.fill(x - 17, top - 1, end, top + 1, VERMILION);
            g.fill(x - 17, top - 1, end, top, 0xffffa08b);
        }
        diamond(g, x - 19, top, GOLD);
        diamond(g, x + 19, top, GOLD);
        for (int i = 0; i < 4; i++) {
            g.fill(x - 4 + i, top + 2 + i, x + 5 - i, top + 3 + i, INK);
            if (i < 3) g.fill(x - 2 + i, top + 2 + i, x + 3 - i, top + 3 + i, GOLD);
        }
    }

    private static void diamond(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x - 2, y - 1, x + 3, y + 2, INK);
        g.fill(x - 1, y - 2, x + 2, y + 3, INK);
        g.fill(x - 1, y, x + 2, y + 1, color);
        g.fill(x, y - 1, x + 1, y + 2, color);
    }

    private static void drawResources(GuiGraphicsExtractor g, Minecraft mc) {
        int x = 9, y = g.guiHeight() - 103;
        boolean ribbon = status.flightTicks() >= 0;
        int bottom = y + (ribbon ? 43 : 29);
        g.fill(x - 5, y - 3, x + 105, bottom, 0xd4111426);
        g.fill(x - 3, y - 5, x + 103, y - 3, 0xd4111426);
        g.fill(x - 3, bottom, x + 103, bottom + 2, 0xd4111426);
        g.fill(x, y - 5, x + 100, y - 4, 0xffaa8656);
        diamond(g, x, y - 5, GOLD);
        diamond(g, x + 100, y - 5, GOLD);
        g.text(mc.font, SPIRIT, x, y, 0xffc7f5e4);
        String spirit = Integer.toString(status.spirit());
        g.text(mc.font, spirit, x + 48 - mc.font.width(spirit), y, 0xffffffff);
        g.text(mc.font, "Bomb " + bombs, x + 59, y, bombCooling || bombs == 0 ? 0xffbaa9a9 : 0xffffeed8);
        int cost = DanmakuResources.DASH_COST;
        for (int i = 0; i < DanmakuResources.MAX_SPIRIT; i += cost) {
            int fill = Math.clamp(status.spirit() - i, 0, cost) * (cost - 1) / cost;
            g.fill(x + i, y + 10, x + i + cost - 1, y + 14, 0xff30465e);
            if (fill > 0) {
                g.fill(x + i, y + 10, x + i + fill, y + 14, JADE);
                g.fill(x + i, y + 10, x + i + fill, y + 11, 0xffc7f5e4);
            }
        }
        g.text(mc.font, GRAZE.copy().append(" " + status.grazes()), x, y + 18, PAPER);
        boolean ready = cooldown == 0 && status.spirit() >= cost;
        int color = ready ? JADE : VERMILION;
        int width = 32 - Math.clamp(cooldown, 0, cooldownDuration) * 32 / cooldownDuration;
        for (int i = 0; i < 4; i++) {
            g.fill(x + 55 + i, y + 25 - i * 2, x + 58 + i, y + 27 - i * 2, color);
            g.fill(x + 60 + i, y + 25 - i * 2, x + 63 + i, y + 27 - i * 2, color);
        }
        g.fill(x + 68, y + 21, x + 100, y + 24, 0xff30465e);
        if (width > 0) g.fill(x + 68, y + 21, x + 68 + width, y + 24, color);
        if (ribbon) {
            g.text(mc.font, FLIGHT, x, y + 30, 0xfff4b9ad);
            g.fill(x + 36, y + 32, x + 100, y + 36, 0xff681f34);
            g.fill(x + 36, y + 32, x + 36 + 64 * status.flightTicks() / DanmakuResources.FLIGHT_TICKS,
                    y + 36, 0xffe77879);
        }
    }
}
