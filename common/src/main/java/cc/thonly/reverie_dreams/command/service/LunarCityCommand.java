package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class LunarCityCommand {
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("moon").requires(PermissionPredicates.isGameMasters())
                .then(Commands.literal("city").then(Commands.literal("teleport")
                        .executes(ctx -> teleport(ctx.getSource()))));
    }

    private static int teleport(CommandSourceStack source) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        var moon = source.getServer().getLevel(RDBuiltinLevels.THE_MOON);
        if (moon == null || !(moon.getChunkSource().getGenerator() instanceof MoonChunkGenerator generator)
                || generator.lunarCoast() == null) {
            source.sendFailure(Component.translatable("commands.locate.structure.not_found", "reverie_dreams:lunar_city"));
            return 0;
        }
        var site = generator.lunarCoast();
        for (var candidate : BlockPos.spiralAround(site.arrival(), 4, Direction.EAST, Direction.SOUTH)) {
            var pos = candidate.immutable();
            if (!moon.getWorldBorder().isWithinBounds(pos)
                    || !moon.getBlockState(pos.below()).isFaceSturdy(moon, pos.below(), Direction.UP)
                    || !moon.getFluidState(pos).isEmpty() || !moon.getFluidState(pos.above()).isEmpty()) continue;
            var feet = Vec3.atBottomCenterOf(pos);
            if (!moon.noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(feet))) continue;
            if (!player.teleportTo(moon, feet.x, feet.y, feet.z, Set.of(),
                    180.0F + 90.0F * site.turns(), 0.0F, true)) {
                source.sendFailure(Component.translatable("command.touhou.teleport.failed"));
                return 0;
            }
            player.fallDistance = 0;
            player.setDeltaMovement(Vec3.ZERO);
            source.sendSuccess(() -> Component.translatable("commands.teleport.success.location.single",
                    player.getDisplayName(), pos.getX(), pos.getY(), pos.getZ()), true);
            return 1;
        }
        source.sendFailure(Component.translatable("command.touhou.teleport.no_safe_position", "reverie_dreams:lunar_city"));
        return 0;
    }

    private LunarCityCommand() {}
}
