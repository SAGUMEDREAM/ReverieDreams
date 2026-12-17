package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.block.entity.MusicBlockEntity;
import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.server.dialog.music.MusicSelectionDialog;
import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import cc.thonly.reverie_dreams.util.entity.PlayerHelper;
import cc.thonly.reverie_dreams.util.nbs.NotaUtils;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;

public final class SetMusicCommandService implements CommandService {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("set")
                .then(Commands.argument("file_name", StringArgumentType.string())
                        .suggests((context, builder) -> {
                            NotaUtils.getFileNames().forEach(file -> FilteredSuggestions.file(builder, file));
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            String file = StringArgumentType.getString(context, "file_name");
                            var hit = PlayerHelper.getPlayerLookBlock(player, 8.0);
                            var pos = hit.getBlockPos();
                            if (hit.getType() == HitResult.Type.BLOCK && player.level().hasChunkAt(pos)
                                    && player.level().getBlockEntity(pos) instanceof MusicBlockEntity) {
                                return MusicSelectionDialog.selectBlock(player, pos, file);
                            }
                            return MusicSelectionDialog.selectInstrument(player, InteractionHand.MAIN_HAND, file);
                        }));
    }
}
