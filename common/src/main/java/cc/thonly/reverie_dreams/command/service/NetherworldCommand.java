package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.netherworld.NetherworldGate;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class NetherworldCommand {
    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("netherworld").requires(PermissionPredicates.isGameMasters())
                .then(Commands.literal("teleport").executes(ctx -> teleport(ctx.getSource())));
    }

    private static int teleport(CommandSourceStack source) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        var target = source.getServer().getLevel(RDBuiltinLevels.NETHERWORLD);
        if (target == null) {
            source.sendFailure(Component.translatable("command.touhou.teleport.failed"));
            return 0;
        }
        var destination = DreamTravel.findSafeLanding(player, target, NetherworldGate.ARRIVAL, 2).orElse(null);
        if (destination == null) {
            source.sendFailure(Component.translatable("command.touhou.teleport.no_safe_position",
                    RDBuiltinLevels.NETHERWORLD.identifier()));
            return 0;
        }
        if (!player.teleportTo(target, destination.x, destination.y, destination.z, Set.of(), 180, 0, true)) {
            source.sendFailure(Component.translatable("command.touhou.teleport.failed"));
            return 0;
        }
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.setPortalCooldown(60);
        source.sendSuccess(() -> Component.translatable("commands.teleport.success.location.single",
                player.getDisplayName(), destination.x, destination.y, destination.z), true);
        return 1;
    }

    private NetherworldCommand() {}
}
