package cc.thonly.reverie_dreams.command.service.debug;

import cc.thonly.reverie_dreams.command.CommandService;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceOrIdArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SeededContainerLoot;
import net.minecraft.world.level.storage.loot.LootTable;

@Slf4j
public final class DebugLootChestCommandService implements CommandService {
    private final HolderLookup.Provider registryAccess;

    public DebugLootChestCommandService(HolderLookup.Provider registryAccess) {
        this.registryAccess = registryAccess;
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("chest")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("loot_table", ResourceOrIdArgument.lootTable(CommandBuildContext.simple(registryAccess, FeatureFlagSet.of())))
                        .executes(context -> {
                            CommandSourceStack source = context.getSource();
                            ServerPlayer player = source.getPlayerOrException();
                            try {
                                Holder<LootTable> holder = ResourceOrIdArgument.getLootTable(context, "loot_table");
                                var key = holder.unwrapKey().orElse(null);
                                if (key == null) {
                                    source.sendFailure(net.minecraft.network.chat.Component.translatable("command.failed"));
                                    return 0;
                                }
                                ItemStack itemStack = Items.CHEST.getDefaultInstance();
                                itemStack.set(DataComponents.CONTAINER_LOOT, new SeededContainerLoot(key, 0L));
                                if (!player.getInventory().add(itemStack)) player.drop(itemStack, false);
                                return 1;
                            } catch (Exception err) {
                                log.error("Error: ", err);
                                source.sendFailure(net.minecraft.network.chat.Component.translatable("command.failed"));
                                return 0;
                            }
                        }));
    }
}
