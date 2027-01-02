package cc.thonly.reverie_dreams.mixin;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltInDimensions;
import cc.thonly.reverie_dreams.world.dream.DreamGeneratorUpgrade;
import net.minecraft.core.registries.Registries;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoRegenerator;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoWorldLayoutGuard;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaProtection;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateGate;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateService;
import dev.architectury.platform.Platform;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Mixin(MinecraftServer.class)
public class MinecraftServerMixin {
    @Redirect(method = "setInitialSpawn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Climate$Sampler;findSpawnPosition()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos reverie$mapSpawn(Climate.Sampler sampler, ServerLevel level, ServerLevelData data,
            boolean bonusChest, boolean debug, LevelLoadListener listener) {
        // Retain vanilla's safe-column search and bonus chest placement around the authored spawn.
        return GensokyoWorlds.isGensokyo(level)
                && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator
                ? generator.mapData().spawnPos() : sampler.findSpawnPosition();
    }

    @Inject(method = "reloadResources", at = @At("RETURN"))
    private void reverie$reloadStructureVersions(Collection<String> packs, CallbackInfoReturnable<CompletableFuture<Void>> ci) {
        var server = (MinecraftServer) (Object) this;
        ci.getReturnValue().thenRun(() -> server.execute(() -> StructureUpdateService.reloaded(server)));
    }

    @Inject(method = "saveEverything", at = @At("HEAD"))
    private void reverie$flushStructureLedger(boolean suppressLogs, boolean flush, boolean force, CallbackInfoReturnable<Boolean> ci) {
        StructureUpdateService.flush((MinecraftServer) (Object) this);
    }

    @Inject(method = "saveEverything", at = @At("RETURN"))
    private void reverie$acknowledgeThawedActors(boolean suppressLogs, boolean flush, boolean force, CallbackInfoReturnable<Boolean> ci) {
        if (flush && ci.getReturnValueZ())
            StructureUpdateService.saved((MinecraftServer) (Object) this);
    }

    /**
     * 在维度创建之前处理待处理的“重新生成幻想乡”标记。
     * 此时区域文件尚未被打开，可以安全地把旧维度目录整个移走。
     */
    @Inject(method = "createLevels", at = @At("HEAD"))
    private void reverie_dreams$processGensokyoRegeneration(CallbackInfo ci) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        GensokyoMapLoader.configureSharedCache(Platform.getGameFolder(), server.getWorldPath(LevelResource.ROOT));
        if (GensokyoWorlds.isOverworld(server) && !GensokyoFeature.isEnabled())
            throw new IllegalStateException("The Gensokyo world preset requires GensokyoFeature.ENABLED");
        GensokyoWorldLayoutGuard.beforeLevels(server);
        GensokyoRegenerator.processPending(server);
        StructureUpdateGate.restore(server);
    }

    /**
     * No player can be in the Gensokyo dimension yet when createLevels returns.
     * Start the decompression/read of the fixed map off-thread. If a player
     * enters the dimension while it is still running, GensokyoMapLoader.get()
     * joins this task on the server thread.
     */
    @Inject(method = "createLevels", at = @At("TAIL"))
    private void reverie_dreams$preloadGensokyoMap(CallbackInfo ci) {
        if (GensokyoFeature.isEnabled()) {
            GensokyoMapLoader.preloadAsync(GensokyoChunkGenerator.DEFAULT_MAP);
        }
    }

    /**
     * 功能禁用或幻想乡已作为主世界时，不再创建独立幻想乡维度。
     *
     * <p>只过滤 createLevels 遍历的 LevelStem，不动动态注册表本身：
     * 维度 JSON 仍能被正常解析，其他维度不受影响，旧存档也不会因为注册表缺项而崩溃。
     * 玩家如果保存位置在幻想乡，原版 PrepareSpawnTask 会回退到主世界。</p>
     */
    @Redirect(
            method = "createLevels",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/Registry;entrySet()Ljava/util/Set;"
            )
    )
    private Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> reverie_dreams$filterGensokyoLevel(
            Registry<LevelStem> registry) {
        Set<Map.Entry<ResourceKey<LevelStem>, LevelStem>> entries = DreamGeneratorUpgrade.entries(
                registry.entrySet(), ((MinecraftServer) (Object) this).registryAccess().lookupOrThrow(Registries.BIOME));
        if (GensokyoFeature.isEnabled())
            entries = ArenaProtection.instances(entries);
        if (GensokyoFeature.isEnabled() && !GensokyoWorlds.isOverworld((MinecraftServer) (Object) this)) {
            return entries;
        }
        if (entries.stream().noneMatch(entry -> entry.getKey().equals(RDBuiltInDimensions.GENSOKYO))) {
            return entries;
        }
        if (!GensokyoFeature.isEnabled()) GensokyoFeature.logDisabledOnce();
        return entries.stream()
                .filter(entry -> !entry.getKey().equals(RDBuiltInDimensions.GENSOKYO))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

}
