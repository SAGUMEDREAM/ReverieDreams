package cc.thonly.reverie_dreams.world.gensokyo.tenjo;

import cc.thonly.reverie_dreams.mixin.accessor.BlockDisplayAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.DisplayAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** A hanging kiseru identifies the active hall. All parts share one chunk and never enter a save. */
public final class TenjoEvening {
    private TenjoEvening() {}

    private record Part(Block material, float x, float y, float z, float width, float height, float depth) {}

    // Relative to the middle of the doorway. The red stem curls into a jade head with a brass bowl.
    private static final List<Part> PIPE = List.of(
            new Part(Blocks.DARK_OAK_PLANKS, -1.13f, .23f, 0, .06f,.56f,.06f),
            new Part(Blocks.DARK_OAK_PLANKS, .79f, .23f, 0, .06f,.56f,.06f),
            new Part(Blocks.GOLD_BLOCK, -1.6f, 0, 0, .49f,.13f,.15f),
            new Part(Blocks.RED_TERRACOTTA, -.35f, 0, 0, 2.05f,.18f,.18f),
            new Part(Blocks.GOLD_BLOCK, -1.13f, 0, 0, .10f,.24f,.24f),
            new Part(Blocks.GOLD_BLOCK, .56f, 0, 0, .14f,.25f,.25f),
            new Part(Blocks.WARPED_PLANKS, .88f, .02f, 0, .55f,.42f,.40f),
            new Part(Blocks.WAXED_OXIDIZED_COPPER, 1.17f, .09f, 0, .42f,.42f,.45f),
            new Part(Blocks.GOLD_BLOCK, .95f, .29f, 0, .16f,.27f,.18f),
            new Part(Blocks.GOLD_BLOCK, .80f, .40f, 0, .25f,.09f,.12f),
            new Part(Blocks.SHROOMLIGHT, 1.21f, .15f, .23f, .12f,.11f,.04f),
            new Part(Blocks.WAXED_OXIDIZED_COPPER, 1.42f, -.06f, 0, .44f,.20f,.34f),
            new Part(Blocks.GOLD_BLOCK, 1.66f, .07f, 0, .30f,.46f,.32f),
            new Part(Blocks.GILDED_BLACKSTONE, 1.66f, .30f, 0, .41f,.11f,.40f),
            new Part(Blocks.MAGMA_BLOCK, 1.66f, .36f, 0, .28f,.03f,.28f),
            new Part(Blocks.CRIMSON_PLANKS, .80f, -.42f, 0, .13f,.47f,.13f),
            new Part(Blocks.GOLD_BLOCK, .80f, -.52f, 0, .16f,.08f,.16f)
    );

    private static final class Ornament extends Display.BlockDisplay {
        Ornament(ServerLevel level, BlockPos hook, Part part) {
            super(EntityType.BLOCK_DISPLAY, level);
            addTag("tenjo_pipe");
            setPos(hook.getX() + .5, hook.getY() + .5, hook.getZ() + .5);
            var display = (DisplayAccessor) (Display) this;
            ((BlockDisplayAccessor) (Display.BlockDisplay) this).reverie_dreams$setBlockState(part.material.defaultBlockState());
            var scale = new Vector3f(part.width, part.height, part.depth);
            var offset = new Vector3f(part.x, part.y, part.z).fma(-.5f, scale);
            display.reverie_dreams$setTransformation(new Transformation(offset, new Quaternionf(), scale, new Quaternionf()));
            display.reverie_dreams$setBrightnessOverride(new Brightness(14, 15));
        }

        @Override public boolean shouldBeSaved() { return false; }
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0 || !GensokyoFeature.isEnabled()) return;
        var level = GensokyoWorlds.getLevel(server);
        if (level == null) return;
        TenjoHouse current = TenjoHouse.open(level);
        for (TenjoHouse house : TenjoHouse.values()) {
            BlockPos hook = house.pos(0, 5, 10);
            if (!level.areEntitiesLoaded(ChunkPos.pack(hook))) continue;
            var parts = level.getEntitiesOfClass(Ornament.class, new AABB(hook));
            boolean open = current == house && house.present(level) && level.isEmptyBlock(hook)
                    && level.players().stream().anyMatch(p -> hook.closerToCenterThan(p.position(), 96));
            if (!open || parts.size() != PIPE.size()) {
                for (var part : parts) part.discard();
                if (!open) continue;
                for (Part part : PIPE) level.addFreshEntity(new Ornament(level, hook, part));
            }
            level.sendParticles(ParticleTypes.SMOKE, hook.getX() + 2.16, hook.getY() + .92,
                    hook.getZ() + .5, 1, .018, .025, .018, .01);
            int beat = Math.floorMod(server.getTickCount(), 180);
            if (beat == 0 || beat == 10) {
                level.playSound(null, house.table(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS,
                        .65f, beat == 0 ? .8f : 1.25f);
            }
        }
    }
}
