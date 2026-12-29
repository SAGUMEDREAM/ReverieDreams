package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuWorkplaces;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureRevision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;

/** A wet, engaged mill pulses the original press. Vanilla owns recipes, consumption and output. */
record GenbuWaterworks(BlockPos clutch, BlockPos intake, BlockPos press, @Nullable BlockPos signal) {
    static GenbuWaterworks resolve(ServerLevel level) {
        var mill = GenbuWorkplaces.MILL;
        var positions = new HashMap<String, BlockPos>();
        for (var point : StructureRevision.load(level, mill.template()).metadata().functionPoints()) {
            positions.put(point.id(), mill.pos().offset(point.pos()));
        }
        var lab = GenbuWorkplaces.OBSERVATORY;
        var signal = StructureRevision.load(level, lab.template()).metadata().functionPoints().stream()
                .filter(point -> point.id().equals("signal"))
                .map(point -> lab.pos().offset(point.pos())).findFirst().orElse(null);
        return new GenbuWaterworks(positions.get("switch"), positions.get("intake"), positions.get("press"), signal);
    }

    // The receiver indicates water power, even when the press is idle. Never load chunks or replace a player's blocks.
    private void indicatePower(ServerLevel level, boolean powered) {
        if (signal == null || !level.isPositionEntityTicking(signal)) return;
        var bulb = level.getBlockState(signal);
        if (bulb.is(Blocks.WAXED_COPPER_BULB) && bulb.getValue(BlockStateProperties.LIT) != powered
                && level.getBlockState(signal.below()).is(Blocks.WAXED_CHISELED_COPPER)) {
            level.setBlockAndUpdate(signal, bulb.setValue(BlockStateProperties.LIT, powered));
        }
    }

    void tick(ServerLevel level) {
        // Old chunks, unloaded banks and a dismantled control panel stay inert.
        if (clutch == null || intake == null || press == null || !level.isPositionEntityTicking(clutch)
                || !level.isPositionEntityTicking(intake) || !level.isPositionEntityTicking(press)
                || !level.isPositionEntityTicking(press.south())) return;
        var lever = level.getBlockState(clutch);
        boolean powered = lever.is(Blocks.LEVER) && lever.getValue(LeverBlock.POWERED)
                && level.getBlockState(clutch.south()).is(Blocks.WAXED_CHISELED_COPPER)
                && level.getFluidState(intake).is(FluidTags.WATER);
        indicatePower(level, powered);
        if (!powered) return;

        level.sendParticles(ParticleTypes.BUBBLE, intake.getX() + .5, intake.getY() + .5,
                intake.getZ() + .5, 12, .5, .25, .3, .03);
        var button = level.getBlockState(press.above());
        if (!button.is(Blocks.STONE_BUTTON) || button.getValue(ButtonBlock.POWERED)
                || button.getValue(BlockStateProperties.ATTACH_FACE) != AttachFace.FLOOR
                || !(level.getBlockEntity(press) instanceof CrafterBlockEntity machine)
                || machine.getBlockState().getValue(BlockStateProperties.ORIENTATION) != FrontAndTop.SOUTH_UP
                || machine.isTriggered() || machine.isEmpty()
                || !(level.getBlockEntity(press.south()) instanceof BarrelBlockEntity barrel)) return;
        var input = machine.asCraftInput();
        var recipe = CrafterBlock.getPotentialResults(level, input);
        if (recipe.isEmpty()) return;

        // Reserve one empty slot per stack, including containers returned by the recipe.
        int needed = 1;
        for (var remainder : recipe.get().value().getRemainingItems(input)) {
            if (!remainder.isEmpty()) needed++;
        }
        for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
            if (barrel.getItem(slot).isEmpty() && --needed == 0) {
                ((ButtonBlock) button.getBlock()).press(button, level, press.above(), null);
                level.playSound(null, press, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, .42f, .75f);
                return;
            }
        }
    }
}
