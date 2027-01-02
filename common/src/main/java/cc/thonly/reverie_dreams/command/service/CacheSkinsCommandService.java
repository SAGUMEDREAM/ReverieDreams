package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;

@Slf4j
public final class CacheSkinsCommandService implements CommandService {
    private boolean running;

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("cache")
                .requires(PermissionPredicates.isGameMasters())
                .executes(context -> start(context.getSource()));
    }

    private int start(CommandSourceStack source) {
        if (running) {
            source.sendFailure(Component.literal("Skin cache is already running."));
            return 0;
        }
        var skins = new ArrayList<SkinType>();
        BuiltInRegistryProviders.SKIN_TYPE_MERGED.forEach(skins::add);
        if (skins.isEmpty()) {
            source.sendFailure(Component.literal("No skins to cache."));
            return 0;
        }

        var server = source.getServer();
        running = true;
        CompletableFuture<Integer> batch = CompletableFuture.completedFuture(0);
        for (SkinType skin : skins) {
            batch = batch.thenComposeAsync(count -> skin.cacheProperty(server).thenApply(success -> {
                if (!success) {
                    log.warn("No signed skin available for {}", skin.getId());
                }
                return success ? count + 1 : count;
            }), server);
        }
        batch.whenCompleteAsync((count, failure) -> {
            running = false;
            if (failure != null) {
                log.error("Skin cache batch failed", failure);
                source.sendFailure(Component.literal("Skin cache failed. See the server log."));
                return;
            }
            Component summary = Component.literal("Cached %d/%d skins, %d unavailable."
                    .formatted(count, skins.size(), skins.size() - count));
            if (count == skins.size()) {
                source.sendSuccess(() -> summary, false);
            } else {
                source.sendFailure(summary);
            }
        }, server);
        // Brigadier returns the number accepted. Only the completion handler reports success.
        return skins.size();
    }
}
