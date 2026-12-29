package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuAim;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.SpellCastOrigin;
import cc.thonly.reverie_dreams.data.danmaku.trajectory.PlayerTrajectory;
import cc.thonly.reverie_dreams.item.danmaku.CombatTechniqueItem;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.item.danmaku.SpellcardItem;
import cc.thonly.reverie_dreams.item.weapon.LunarWeaponType;
import cc.thonly.reverie_dreams.item.weapon.WeaponOfTheMoon;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals.Gate;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaOpponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Client feedback only. A candidate has no lock status, resources or input privileges. */
final class DanmakuReticle {
    private static final Identifier CANDIDATE = texture("candidate");
    private static final Identifier LOCKED = texture("locked");
    private static final Identifier OBSCURED = texture("obscured");
    private static final Identifier RELEASE = texture("release");
    private static final Identifier DIRECTION = texture("direction");
    private static final int FADE_TICKS = 7;

    private LocalPlayer viewer;
    private LivingEntity candidate;
    private LivingEntity selected;
    private Vec3 lastSeen;
    private boolean covered;
    private int fade;

    private static Identifier texture(String name) {
        return ReverieDreams.id("textures/gui/aim/" + name + ".png");
    }

    static boolean scoped(LocalPlayer player) {
        return WeaponOfTheMoon.isAiming(player) && player.getUseItem().getItem() instanceof WeaponOfTheMoon gun
                && gun.getWeaponType() == LunarWeaponType.SNIPER;
    }

    private static Vec3 muzzle(LocalPlayer player) {
        var stack = player.isUsingItem() ? player.getUseItem() : player.getMainHandItem();
        if (!stack.is(RDItemTags.DANMAKU_SHOOTERS)) stack = player.getOffhandItem();
        if (stack.getItem() instanceof SpellcardItem || stack.getItem() instanceof CombatTechniqueItem)
            return SpellCastOrigin.bodyMuzzle(player);
        if (stack.getItem() instanceof DanmakuItem) {
            var properties = stack.get(RDDataComponentTypes.DANMAKU_PROPERTIES.value());
            if (properties != null && BuiltInRegistryProviders.DANMAKU_TRAJECTORY.getValue(properties.templateId())
                    instanceof PlayerTrajectory) return SpellCastOrigin.bodyMuzzle(player);
        }
        return player.getEyePosition();
    }

    boolean covered() {
        return covered;
    }

    void tick(Minecraft mc, @Nullable LivingEntity target, Gate gate) {
        LocalPlayer player = mc.player;
        if (viewer != player || player == null || mc.getCameraEntity() != player) {
            viewer = player;
            selected = candidate = null;
            lastSeen = null;
            fade = 0;
            covered = false;
            if (player == null || mc.getCameraEntity() != player) return;
        }
        if (mc.isPaused()) return;
        if (target != selected) {
            fade = target == null && lastSeen != null ? FADE_TICKS : 0;
            if (target != null) lastSeen = null;
            selected = target;
        } else if (fade > 0 && --fade == 0) lastSeen = null;

        covered = false;
        if (target != null) {
            candidate = null;
            if (gate != Gate.OBSCURED && player.hasLineOfSight(target)) {
                lastSeen = target.getBoundingBox().getCenter();
                covered = !DanmakuAim.clear(player, muzzle(player), lastSeen);
            }
        } else if (fade > 0 || mc.screen != null || mc.options.hideGui || !DanmakuCombat.armed(player)
                || scoped(player)) {
            candidate = null;
        } else if ((player.tickCount & 1) == 0) {
            candidate = DanmakuAim.preview(player);
            if (candidate != null && !DanmakuAim.clear(player, muzzle(player), candidate.getBoundingBox().getCenter()))
                candidate = null;
        }
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc, @Nullable LivingEntity locked, Gate gate, int gap, float partial) {
        if (mc.screen != null || viewer == null || viewer != mc.player || scoped(viewer)) return;
        boolean fading = locked == null && fade > 0;
        boolean blocked = locked != null && (gate == Gate.OBSCURED || !viewer.hasLineOfSight(locked));
        LivingEntity entity = locked == null ? candidate : locked;
        Vec3 center;
        if (blocked || fading) {
            if (lastSeen == null || selected != locked) return;
            center = lastSeen;
        } else {
            if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.isInvisibleTo(viewer)) return;
            center = entity.getPosition(partial).add(0, entity.getBbHeight() * .5, 0);
        }
        var point = mc.gameRenderer.projectPointToScreen(center);
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        if (point.z < 0 || point.z > 1 || Math.abs(point.x) > 1 || Math.abs(point.y) > 1) {
            if (locked != null && !blocked) pointer(g, center, point, cx, cy);
            return;
        }
        int x = (int) Math.round((1 + point.x) * cx);
        int y = (int) Math.round((1 - point.y) * cy);
        if (fading) {
            float remain = Math.max(0, fade - partial) / FADE_TICKS;
            mark(g, RELEASE, x, y, Math.round(6 * (1 - remain)), (Math.round(255 * remain) << 24) | 0xffffff);
            return;
        }
        if (blocked) {
            mark(g, OBSCURED, x, y, 0, -1);
            return;
        }
        double height = entity.getBbHeight();
        var head = mc.gameRenderer.projectPointToScreen(center.add(0, height * .5, 0));
        int top = (int) Math.round((1 - head.y) * cy);
        int spread = Math.clamp((int) Math.round((y - top) * entity.getBbWidth() / Math.max(.1, height)) - 8, 0, 30);
        if (locked == null) {
            mark(g, CANDIDATE, x, y, spread, -1);
            return;
        }
        int breath = Math.round((float) Math.sin((viewer.tickCount + partial) * .145f));
        mark(g, covered ? OBSCURED : LOCKED, x, y, Math.max(0, spread + gap + breath), -1);
        if (!(locked instanceof ArenaOpponent)) {
            int bar = Math.max(5, Math.min(y - 20, top - 6));
            int hp = Math.round(28 * Math.clamp(locked.getHealth() / locked.getMaxHealth(), 0f, 1f));
            g.fill(x - 15, bar - 1, x + 15, bar + 2, 0xd52b182d);
            if (hp > 0) g.fill(x - 14, bar, x - 14 + hp, bar + 1, covered ? 0xffbca8cc : 0xffff7669);
        }
    }

    // Keep the 8px seal centered and the paper folds pixel-sharp even on large targets.
    private static void mark(GuiGraphicsExtractor g, Identifier texture, int x, int y, int spread, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x - 16 - spread, y - 16, 0, 0, 12, 32, 32, 32, color);
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x - 4, y - 16, 12, 0, 8, 32, 32, 32, color);
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 4 + spread, y - 16, 20, 0, 12, 32, 32, 32, color);
    }

    private void pointer(GuiGraphicsExtractor g, Vec3 center, Vec3 point, int cx, int cy) {
        double dx = point.x * cx, dy = -point.y * cy;
        if (point.z < 0 || point.z > 1 || !Double.isFinite(dx + dy)) {
            Vec3 local = center.subtract(viewer.getEyePosition()).yRot((float) Math.toRadians(viewer.getYRot()));
            dx = Math.abs(local.x) < .01 ? 0 : -local.x;
            dy = Math.max(.01, -local.z);
        }
        double scale = Math.min((cx - 14) / Math.abs(dx), (cy - 46) / Math.abs(dy));
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx + (int) Math.round(dx * scale), cy + (int) Math.round(dy * scale));
        pose.rotate((float) Math.atan2(dx, -dy));
        g.blit(RenderPipelines.GUI_TEXTURED, DIRECTION, -16, -16, 0, 0, 32, 32, 32, 32);
        pose.popMatrix();
    }
}
