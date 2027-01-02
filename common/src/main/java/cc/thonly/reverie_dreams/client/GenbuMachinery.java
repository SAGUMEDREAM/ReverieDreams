package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.item.prop.GenbuDevice;
import cc.thonly.reverie_dreams.mixin.accessor.BlockDisplayAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.DisplayAccessor;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.AERIAL;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.AXLE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.BELT;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.CLUTCH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.HOOK;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.PRESS;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.STORE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.TOWER;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.installed;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.matches;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.powered;

/** Local display parts have no server IDs, saved entities, collisions or per-frame network traffic. */
public final class GenbuMachinery {
    private static final Map<String, Part> PARTS = new HashMap<>();
    private static final double TURN = Math.PI * 2;
    private static ClientLevel scene;
    private static long shaft;
    private static int nextId = -1700000000;
    private static int frame;

    private static final class Part {
        final Display.BlockDisplay display;
        int seen;

        Part(ClientLevel level, Block block, double x, double y, double z) {
            display = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
            while (level.getEntity(nextId) != null) nextId--;
            display.setId(nextId--);
            display.snapTo(x, y, z);
            ((BlockDisplayAccessor) display).reverie_dreams$setBlockState(block.defaultBlockState());
            level.addEntity(display);
        }
    }

    private GenbuMachinery() {}

    public static void tick(Minecraft client) {
        var level = client.level;
        if (scene != level) {
            PARTS.clear();
            scene = level;
            shaft = 0;
        }
        var player = client.player;
        if (level == null || player == null || client.isPaused()) return;
        frame++;
        if (level.dimension() == RDBuiltinLevels.GENSOKYO && AXLE.closerToCenterThan(player.position(), 110)
                && installed(level)) {
            boolean running = powered(level);
            if (running) shaft++;
            boolean near = AXLE.closerToCenterThan(player.position(), 52);
            // Keep a distant silhouette without paying for the individual movements every tick.
            if (near && running || frame % 4 == 0 || !PARTS.containsKey("hub")) {
                wheel(shaft, running && near);
                if (matches(level, HOOK, Blocks.WAXED_CHISELED_COPPER)) hoist(shaft);
                if (matches(level, BELT, Blocks.WAXED_CHISELED_COPPER)) belt(shaft);
                if (matches(level, AERIAL, Blocks.WAXED_CHISELED_COPPER)) aerial(shaft);
                if (matches(level, PRESS, Blocks.CRAFTER) && matches(level, PRESS.above(3), Blocks.WAXED_CHISELED_COPPER))
                    pump(shaft);
                if (running && matches(level, TOWER, Blocks.SEA_LANTERN) && frame % 6 == 0)
                    steam(TOWER, 1.0);
            } else {
                for (var entry : PARTS.entrySet()) if (!entry.getKey().startsWith("mobile/")) entry.getValue().seen = frame;
            }
            if (STORE.closerToCenterThan(player.position(), 40)) {
                for (var k : level.getEntitiesOfClass(Kappa.class, new AABB(STORE).inflate(13), Kappa::carrying)) {
                    if (k.isInvisible()) continue;
                    var pos = k.position().add(Vec3.directionFromRotation(0, k.yBodyRot).scale(.43));
                    part("mobile/crate" + k.getId(), Blocks.BARREL, pos.x, pos.y+.82, pos.z, .58,.54,.56, 0,0);
                }
            }
        }
        if (player.getOffhandItem().getItem() instanceof GenbuDevice tool && tool.type == GenbuDevice.Type.DRONE
                && !player.isSpectator() && player.isAlive()) drone(player.position(), player.getYRot());
        if (!PARTS.isEmpty()) PARTS.values().removeIf(part -> {
            if (part.seen == frame) return false;
            if (level.getEntity(part.display.getId()) == part.display)
                level.removeEntity(part.display.getId(), Entity.RemovalReason.DISCARDED);
            return true;
        });
    }

    /** Rotate about each part's geometric centre, not the model's lower northwest corner. */
    private static void part(String key, Block block, double x, double y, double z,
                             double width, double height, double depth, double roll, double yaw) {
        var part = PARTS.get(key);
        if (part == null || part.display.isRemoved() || scene.getEntity(part.display.getId()) != part.display) {
            part = new Part(scene, block, x,y,z);
            PARTS.put(key, part);
        }
        part.seen = frame;
        var entity = part.display;
        entity.setPos(x,y,z);
        var scale = new Vector3f((float)width, (float)height, (float)depth);
        var rotation = new Quaternionf().rotationY((float)yaw).rotateZ((float)roll);
        var origin = rotation.transform(new Vector3f(scale).mul(-.5F));
        ((DisplayAccessor)entity).reverie_dreams$setTransformation(
                new Transformation(origin, rotation, scale, new Quaternionf()));
    }

    private static void wheel(long tick, boolean active) {
        double x = AXLE.getX()+.5, y = AXLE.getY()+.5, z = AXLE.getZ()-1;
        double angle = -TURN * (tick % 400)/400;
        // Double cheeks, through paddles and bolted spokes around the existing stone shaft.
        for (int i = 0; i < 16; i++) {
            double a = angle + TURN*i/16, dx = Math.cos(a), dy = Math.sin(a);
            for (int side : new int[]{-1, 1}) {
                part("rim"+i+"/"+side, Blocks.DARK_OAK_PLANKS, x+dx*5.27, y+dy*5.27, z+side*1.04,
                        .65,2.2,.46,a,0);
            }
            part("blade"+i, Blocks.STRIPPED_SPRUCE_LOG, x+dx*5.76, y+dy*5.76,z,.92,.32,2.75,a,0);
            if (i%2 == 0) {
                part("spoke"+i, Blocks.WAXED_EXPOSED_CUT_COPPER, x+dx*2.95,y+dy*2.95,z,4.9,.46,1.55,a,0);
                part("cap"+i, Blocks.WAXED_CUT_COPPER, x+dx*5.28,y+dy*5.28,z+1.33,.76,.65,.3,a,0);
            }
        }
        part("hub", Blocks.WAXED_WEATHERED_CUT_COPPER, x,y,z,2.35,2.35,2.9,angle,0);
        part("collar", Blocks.WAXED_CHISELED_COPPER, x,y,z+1.6,1.67,1.67,.8,angle,0);
        if (active && tick%3 == 0) {
            scene.addParticle(ParticleTypes.SPLASH, x-4.85, y-2.38,z+.55, -.08,.16,.08);
            scene.addParticle(ParticleTypes.SPLASH, x+4.85, y-2.38,z+.12, .08,.14,-.06);
            if (tick % 75 == 0) scene.playLocalSound(AXLE, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS,.28F,.58F,false);
        }
    }

    private static double ease(double t) {
        t = Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }

    private static void hoist(long tick) {
        // The trolley only travels at full lift. Leave head clearance above the marked apron.
        double t = (tick%320)/320.0;
        double lift = ease(t*8)-ease((t-.36)*8)+ease((t-.52)*8)-ease((t-.86)*8);
        double travel = ease((t-.125)*4.4)-ease((t-.65)*5);
        double x = HOOK.getX()+.5+3.7*travel, top = HOOK.getY(), z = HOOK.getZ()+.5;
        double y = top-4.85 + 2.1*lift;
        part("trolley",Blocks.YELLOW_TERRACOTTA,x,top-.25,z,1.55,.48,1.6,0,0);
        for (int side : new int[]{-1,1}) {
            double length = top-.48-(y+.85);
            part("cable"+side,Blocks.POLISHED_DEEPSLATE,x,top-.48-length/2,z+side*.47,.11,length,.11,0,0);
            part("strap"+side,Blocks.WAXED_CUT_COPPER,x+side*.65,y,z,.18,1.46,1.85,0,0);
        }
        part("hook",Blocks.WAXED_CHISELED_COPPER,x,y+.84,z,.76,.46,1.14,0,0);
        part("cargo",Blocks.STRIPPED_OAK_LOG,x,y,z,2.14,1.37,1.78,0,0);
    }

    private static void belt(long tick) {
        for (int i = 0; i < 4; i++) {
            double t = (tick+i*45)%180/180.0;
            double scale = Math.min(1, Math.min(t,1-t)*18);
            if (scale < .05) continue;
            part("part"+i, i%2 == 0 ? Blocks.RAW_COPPER_BLOCK : Blocks.BARREL,
                    BELT.getX()+.3+8.4*t, BELT.getY()+1.5+.32*scale, BELT.getZ()+.5,
                    .72*scale,.64*scale,.69*scale,0,0);
        }
    }

    private static void pump(long tick) {
        double extension = .42+.76*(.5-.5*Math.cos(TURN*(tick%60)/60));
        double x = PRESS.getX()+.5, top = PRESS.getY()+3, z = PRESS.getZ()+.5;
        part("piston",Blocks.IRON_BLOCK,x,top-extension/2,z,.36,extension,.36,0,0);
        part("die",Blocks.WAXED_CUT_COPPER,x,top-extension,z,.84,.3,.84,0,0);
        double a = .85*Math.sin(TURN*(tick%120)/120);
        part("gauge",Blocks.RED_CONCRETE,CLUTCH.getX()+.5-.27*Math.sin(a),CLUTCH.getY()+1.3+.27*Math.cos(a),
                CLUTCH.getZ()+.94,.09,.57,.075,a,0);
        double valve = TURN * (tick%150)/150;
        for (int i=0; i<3; i++) {
            part("handwheel"+i,Blocks.WAXED_EXPOSED_CUT_COPPER,CLUTCH.getX()+.5,CLUTCH.getY()+.5,
                    CLUTCH.getZ()+2.07,1.05,.105,.11,valve+i*Math.PI/3,0);
        }
        part("valveNut",Blocks.WAXED_WEATHERED_CUT_COPPER,CLUTCH.getX()+.5,CLUTCH.getY()+.5,
                CLUTCH.getZ()+2.14,.26,.26,.2,valve,0);
        if (tick%60 == 28) steam(PRESS, 1.4);
    }

    private static void steam(BlockPos at, double h) {
        for (int i = 0; i < 3; i++) scene.addParticle(ParticleTypes.CLOUD,
                at.getX()+.5,at.getY()+h,at.getZ()+.5,(i-1)*.025,.074,0);
    }

    private static void aerial(long tick) {
        double a = TURN*(tick%180)/180;
        double x = AERIAL.getX()+.5, y = AERIAL.getY()+1.34, z = AERIAL.getZ()+.5;
        part("sweep",Blocks.WAXED_WEATHERED_CUT_COPPER,x,y,z,4.1,.46,.48,0,a);
        // Brass tube and cyan objective turn on the same vertical bearing as the antenna.
        part("scope",Blocks.WAXED_CUT_COPPER,x+.55*Math.sin(a),y+.52,z+.55*Math.cos(a),.58,.64,2.6,0,a);
        part("hood",Blocks.POLISHED_DEEPSLATE,x+1.76*Math.sin(a),y+.52,z+1.76*Math.cos(a),.9,.9,.52,0,a);
        part("objective",Blocks.SEA_LANTERN,x+2.04*Math.sin(a),y+.52,z+2.04*Math.cos(a),.71,.71,.085,0,a);
        for (int i : new int[]{-1,1}) {
            part("ear"+i,Blocks.SEA_LANTERN,x+i*1.75*Math.cos(a),y+.48,z-i*1.75*Math.sin(a),.34,1.45,.34,0,a);
        }
    }

    private static void drone(Vec3 center, float yaw) {
        double a = Math.toRadians(-yaw), y = center.y+2.15+.12*Math.sin(frame*.1);
        double x = center.x+.78*Math.cos(a), z = center.z-.78*Math.sin(a);
        part("mobile/lamp",Blocks.SEA_LANTERN,x,y,z,.31,.33,.31,0,a);
        part("mobile/case",Blocks.WAXED_WEATHERED_CUT_COPPER,x,y+.2,z,.55,.14,.42,0,a);
        for (int i : new int[]{-1,1}) {
            part("mobile/fan"+i,Blocks.POLISHED_DEEPSLATE,x+i*.32*Math.cos(a),y+.31,z-i*.32*Math.sin(a),
                    .47,.045,.08,0,frame*.76);
        }
    }
}
