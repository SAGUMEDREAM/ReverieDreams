package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.client.camera.STGCameraController;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import cc.thonly.reverie_dreams.networking.payload.SpiritSnapshot;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions.LockCamera;
import cc.thonly.reverie_dreams.item.weapon.WeaponOfTheMoon;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import net.minecraft.client.CameraType;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuResources;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals.Gate;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Action;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaOpponent;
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
    private static int blinkTicks;
    private static final DanmakuDashBuffer dashBuffer = new DanmakuDashBuffer();
    private static final DanmakuReticle reticle = new DanmakuReticle();
    private static int awaitingLock;
    private static float lastYaw, lastPitch;
    private static int freeLookTicks;
    private static int cooldownDuration = DanmakuCombat.COOLDOWN;
    private static DanmakuCombatPacket.Status status;
    private static LocalPlayer spiritOwner;
    private static int spirit, maximum = 100, revealTicks;
    private static int bombs;
    private static boolean bombCooling;
    private static Gate gate = Gate.OPEN;
    private static int focusTicks;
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
        if (mc.getWindow().handle() != window || !canControl(mc) || !DanmakuCombat.canLock(mc.player)) return false;
        awaitingLock = active() ? 0 : 40;
        if (!mc.player.isPassenger()) {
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
            if (cue.effect() == DanmakuCombatPacket.Effect.PRECISE && Keepsake.YUKARI.wornBy(owner)) blinkTicks = 40;
            feedback.play(owner, cue.effect());
        }
    }

    public static void receive(CombatVisuals.Mobility mobility) {
        if (locked != null && locked.getId() == mobility.target()) {
            gate = mobility.gate();
            if (gate != Gate.OPEN) dashBuffer.clear();
        }
    }

    public static LivingEntity lockTarget() {
        return active() ? locked : null;
    }

    public static void receive(SpiritSnapshot snapshot) {
        spiritOwner = Minecraft.getInstance().player;
        maximum = Math.max(1, snapshot.maximum());
        spirit = Math.clamp(snapshot.current(), 0, maximum);
        if (snapshot.reveal()) revealTicks = 60;
    }

    public static void receive(DanmakuCombatPacket.Status status) {
        // Legacy servers only send the combat balance.
        if (spiritOwner != Minecraft.getInstance().player) {
            maximum = 100;
            spirit = status.spirit();
        }
        LivingEntity previous = locked;
        LocalPlayer previousOwner = owner;
        Minecraft mc = Minecraft.getInstance();
        locked = mc.level != null && status.targetId() >= 0
                && mc.level.getEntity(status.targetId()) instanceof LivingEntity target ? target : null;
        owner = locked == null ? null : mc.player;
        if (previous != locked || previousOwner != owner) {
            if (previous == null || previousOwner != owner) {
                CombatEffects.resetChains();
                focusTicks = 0;
            }
            gate = Gate.OPEN;
            blinkTicks = 0;
            dashBuffer.clear();
            freeLookTicks = 0;
            if (owner != null) {
                lastYaw = owner.getYRot();
                lastPitch = owner.getXRot();
            }
        }
        if (awaitingLock > 0 && status.targetId() < 0 && canControl(mc) && DanmakuCombat.canLock(mc.player)) {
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
            if (status.grazes() > before.grazes()) {
                feedback.graze();
                CombatEffects.grazes(status.grazes() - before.grazes());
            }
            if (status.flightTicks() >= 0 && status.flightTicks() < before.flightTicks()) feedback.flight(owner);
        }
        DanmakuCombatClient.status = status;
        if (owner != null) countBombs();
    }

    public static boolean active() {
        return locked != null && owner == Minecraft.getInstance().player && owner != null
                && locked.level() == owner.level() && !locked.isRemoved() && locked.isAlive()
                && DanmakuCombat.canLock(owner);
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
        LockCamera mode = DanmakuRenderOptions.current().lockCamera();
        // Keep a stable playfield in STG. Leave mouse input and other cameras in control.
        if (mode == LockCamera.FREE || gate == Gate.OBSCURED || WeaponOfTheMoon.isAiming(owner)
                || STGCameraController.Instance.get().isEnabled() || mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT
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
                double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
                double halfHeight = Math.toRadians(mc.options.fov().get() * .5);
                double halfWidth = Math.atan(Math.tan(halfHeight) * aspect);
                owner.setYRot(yaw + followStep(mode, aim.yaw() - yaw, halfWidth, 12));
                owner.setXRot(pitch + followStep(mode, aim.pitch() - pitch, halfHeight, 6));
            }
        }
        lastYaw = owner.getYRot();
        lastPitch = owner.getXRot();
    }

    static float followStep(LockCamera mode, float error, double halfFov, float limit) {
        if (mode == LockCamera.FREE) return 0;
        float angle = Mth.wrapDegrees(error);
        if (mode == LockCamera.SOFT) {
            // Perspective projection: the central 70% of the viewport is a dead zone.
            float edge = (float) Math.toDegrees(Math.atan(.70 * Math.tan(halfFov)));
            float excess = Math.max(0, Math.abs(angle) - edge);
            return Math.copySign(Math.min(limit * .4f, excess * .20f), angle);
        }
        if (Math.abs(angle) <= 1) return 0;
        return Math.clamp(angle * 0.36f, -limit, limit);
    }

    public static void tick(Minecraft mc) {
        if (mc.player != spiritOwner) {
            spiritOwner = null;
            revealTicks = 0;
        } else if (revealTicks > 0 && !mc.isPaused()) revealTicks--;
        CombatEffects.tick(mc);
        SpellcardOverlay.tick(mc);
        boolean bomb = DanmakuKeys.BOMB.poll(mc);
        boolean dash = DanmakuKeys.DASH.poll(mc);
        if (awaitingLock > 0) awaitingLock--;
        reticle.tick(mc, lockTarget(), gate);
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
        if (blinkTicks > 0 && !mc.isPaused()) blinkTicks--;
        if (locked == null) blinkTicks = 0;
        focusTicks = owner.isShiftKeyDown() ? Math.min(focusTicks + 1, 10000) : 0;
        countBombs();
        if (!canControl(mc)) {
            dashBuffer.clear();
            return;
        }
        trackTarget(mc);
        if (!DanmakuCombat.armed(owner)) {
            dashBuffer.clear();
            return;
        }
        if (bomb) {
            if (gate == Gate.OBSCURED) mc.gui.setOverlayMessage(Component.translatable("reverie_dreams.combat.obscured"), false);
            else if (bombs == 0) hint(mc, "no_bomb", "No Bomb in inventory");
            else if (bombCooling) hint(mc, "bomb_cooldown", "Bomb on cooldown");
            else NetworkManager.sendToServer(new DanmakuCombatPacket(Action.BOMB, 0, 0));
        }
        if (dash) {
            if (blinkTicks > 0 && (gate == Gate.OPEN || gate == Gate.AIR_SPENT) && Keepsake.YUKARI.wornBy(owner)) {
                dashBuffer.offer(0, mc.options.keyUp.isDown(), mc.options.keyDown.isDown(),
                        mc.options.keyLeft.isDown(), mc.options.keyRight.isDown());
                var direction = dashBuffer.poll(0, DanmakuResources.DASH_COST);
                if (direction != null) NetworkManager.sendToServer(new DanmakuCombatPacket(Action.DASH, direction.forward(), direction.right()));
                blinkTicks = 0;
                return;
            }
            if (gate != Gate.OPEN) {
                String reason = switch (gate) {
                    case OBSCURED -> "obscured";
                    case AIR_SPENT -> "air";
                    default -> "dash_blocked";
                };
                mc.gui.setOverlayMessage(Component.translatable("reverie_dreams.combat." + reason), false);
            } else if (spirit < DanmakuResources.DASH_COST) hint(mc, "spirit", "Dash needs 20 spirit");
            else if (!dashBuffer.offer(cooldown, mc.options.keyUp.isDown(), mc.options.keyDown.isDown(),
                    mc.options.keyLeft.isDown(), mc.options.keyRight.isDown())) {
                hint(mc, "cooldown", "Dash on cooldown");
            }
        }
        var input = dashBuffer.poll(cooldown, spirit);
        if (input != null) NetworkManager.sendToServer(new DanmakuCombatPacket(Action.DASH, input.forward(), input.right()));
    }

    public static void submit(PoseStack poses, Vec3 camera, SubmitNodeCollector output) {
        Minecraft mc = Minecraft.getInstance();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        SpellcardOverlay.submit(poses, camera, output, partial);
        CombatEffects.submit(poses, camera, output, partial);
        if (feedback == null || !active() || gate == Gate.OBSCURED || mc.getCameraEntity() != owner) return;
        feedback.submit(owner, locked, camera, poses, output, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    public static void draw(GuiGraphicsExtractor g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        SpellcardOverlay.draw(g, mc, partial);
        CombatEffects.draw(g, mc, partial);
        if (mc.options.hideGui || mc.player == null || mc.getCameraEntity() != mc.player) return;
        int gap = feedback == null ? 0 : feedback.lockRadius(partial) - 9;
        reticle.draw(g, mc, lockTarget(), gate, gap, partial);
        if (!active() || mc.getCameraEntity() != owner || !DanmakuCombat.armed(owner)) {
            if (revealTicks > 0 && spiritOwner == mc.player) drawResources(g, mc, 9, false);
            return;
        }
        // Boss selection, opening instructions and the exit link are still visible in the left chat column.
        int panelX = locked instanceof ArenaOpponent opponent && opponent.isDuel() ? g.guiWidth() - 109 : 9;
        drawResources(g, mc, panelX, true);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (feedback != null) feedback.draw(g, cx, cy, partial);
        if (gate == Gate.OBSCURED || reticle.covered()) {
            String key = gate == Gate.OBSCURED ? "obscured" : "cover";
            g.text(mc.font, Component.translatable("reverie_dreams.combat." + key),
                    panelX, g.guiHeight() - 120, GOLD);
        }
        if (gate != Gate.OBSCURED && owner.isShiftKeyDown() && !DanmakuReticle.scoped(owner)) {
            int x = cx, y = cy;
            if (!mc.options.getCameraType().isFirstPerson()) {
                Vec3 body = mc.gameRenderer.projectPointToScreen(owner.getPosition(partial).add(0, owner.getBbHeight() * .5, 0));
                x = (int) Math.round((1 + body.x) * cx);
                y = (int) Math.round((1 - body.y) * cy);
            }
            CombatEffects.focus(g, x, y, focusTicks + partial);
        }
    }

    private static final int INK = 0xff28192e;
    private static final int PAPER = 0xfffff9e8;
    private static final int GOLD = 0xffffdf8b;
    private static final int VERMILION = 0xffee4952;
    private static final int JADE = 0xff74d6cd;

    private static void diamond(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x - 2, y - 1, x + 3, y + 2, INK);
        g.fill(x - 1, y - 2, x + 2, y + 3, INK);
        g.fill(x - 1, y, x + 2, y + 1, color);
        g.fill(x, y - 1, x + 1, y + 2, color);
    }

    private static void drawResources(GuiGraphicsExtractor g, Minecraft mc, int x, boolean combat) {
        int y = g.guiHeight() - (combat ? 115 : 103);
        boolean ribbon = combat && status.flightTicks() >= 0;
        int bottom = y + (combat ? (ribbon ? 55 : 41) : 18);
        g.fill(x - 5, y - 3, x + 105, bottom, 0xd4111426);
        g.fill(x - 3, y - 5, x + 103, y - 3, 0xd4111426);
        g.fill(x - 3, bottom, x + 103, bottom + 2, 0xd4111426);
        g.fill(x, y - 5, x + 100, y - 4, 0xffaa8656);
        diamond(g, x, y - 5, GOLD);
        diamond(g, x + 100, y - 5, GOLD);
        g.text(mc.font, SPIRIT, x, y, 0xffc7f5e4);
        String amount = spirit + "/" + maximum;
        g.text(mc.font, amount, x + 100 - mc.font.width(amount), y, 0xffffffff);
        g.fill(x, y + 10, x + 100, y + 14, 0xff30465e);
        int fill = (int) (100L * spirit / maximum);
        if (fill > 0) {
            g.fill(x, y + 10, x + fill, y + 14, JADE);
            g.fill(x, y + 10, x + fill, y + 11, 0xffc7f5e4);
        }
        int cost = DanmakuResources.DASH_COST;
        if (maximum <= 25 * cost) {
            for (int i = cost; i < maximum; i += cost) {
                int tick = x + i * 100 / maximum;
                g.fill(tick - 1, y + 10, tick, y + 14, INK);
            }
        }
        if (!combat) return;
        String count = "Bomb " + bombs;
        g.text(mc.font, count, x + 100 - mc.font.width(count), y + 18,
                bombCooling || bombs == 0 ? 0xffbaa9a9 : 0xffffeed8);
        g.text(mc.font, GRAZE.copy().append(" " + status.grazes()), x, y + 18, PAPER);
        boolean ready = gate == Gate.OPEN && cooldown == 0 && spirit >= cost;
        int color = ready ? JADE : VERMILION;
        y += 12;
        int width = 84 - Math.clamp(cooldown, 0, cooldownDuration) * 84 / cooldownDuration;
        for (int i = 0; i < 4; i++) {
            g.fill(x + i, y + 25 - i * 2, x + 3 + i, y + 27 - i * 2, color);
            g.fill(x + 5 + i, y + 25 - i * 2, x + 8 + i, y + 27 - i * 2, color);
        }
        g.fill(x + 16, y + 21, x + 100, y + 24, 0xff30465e);
        if (width > 0) g.fill(x + 16, y + 21, x + 16 + width, y + 24, color);
        if (ribbon) {
            g.text(mc.font, FLIGHT, x, y + 30, 0xfff4b9ad);
            g.fill(x + 36, y + 32, x + 100, y + 36, 0xff681f34);
            g.fill(x + 36, y + 32, x + 36 + 64 * status.flightTicks() / DanmakuResources.FLIGHT_TICKS,
                    y + 36, 0xffe77879);
        }
    }
}
