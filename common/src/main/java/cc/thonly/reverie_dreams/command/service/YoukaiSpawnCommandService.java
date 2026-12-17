package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.EntityBiomeSpawns;
import cc.thonly.reverie_dreams.world.LandEntitySpawnRules;
import cc.thonly.reverie_dreams.world.region.NaturalSpawnRegions;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.gamerules.GameRules;

/** Read-only snapshots. A weight share is never presented as a measured encounter rate. */
public final class YoukaiSpawnCommandService implements CommandService {
    @Override public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("youkai")
                .executes(ctx -> report(ctx.getSource(), "youkai_cat", BlockPos.containing(ctx.getSource().getPosition())))
                .then(Commands.argument("entity", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            EntityBiomeSpawns.RULES.stream().filter(rule -> !rule.fairy()).forEach(rule ->
                                    builder.suggest(rule.entity().get().builtInRegistryHolder().key().identifier().getPath()));
                            return builder.buildFuture();
                        })
                        .executes(ctx -> report(ctx.getSource(), StringArgumentType.getString(ctx, "entity"),
                                BlockPos.containing(ctx.getSource().getPosition())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(ctx -> report(ctx.getSource(),
                                StringArgumentType.getString(ctx, "entity"), BlockPosArgument.getLoadedBlockPos(ctx, "pos")))));
    }

    private static int report(CommandSourceStack source, String name, BlockPos pos) {
        var rule = EntityBiomeSpawns.RULES.stream().filter(entry -> !entry.fairy()
                && (entry.entity().get().builtInRegistryHolder().key().identifier().toString().equals(name)
                || entry.entity().get().builtInRegistryHolder().key().identifier().getPath().equals(name))).findFirst();
        if (rule.isEmpty()) {
            source.sendFailure(Component.translatable("command.touhou.youkai.unknown", name));
            return 0;
        }
        ServerLevel level = source.getLevel();
        if (!level.hasChunkAt(pos)) {
            source.sendFailure(Component.translatable("command.touhou.youkai.chunk_unloaded"));
            return 0;
        }
        EntityType<?> type = rule.get().entity().get();
        var category = type.getCategory();
        var table = level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), category, pos).unwrap();
        int total = table.stream().mapToInt(entry -> entry.weight()).sum();
        int weight = table.stream().filter(entry -> entry.value().type() == type).mapToInt(entry -> entry.weight()).sum();
        source.sendSuccess(() -> Component.translatable("command.touhou.youkai.table", type.getDescription(),
                pos.toShortString(), weight, total), false);
        var state = level.getChunkSource().getLastSpawnState();
        if (state != null) {
            int count = state.getMobCategoryCounts().getInt(category);
            int cap = category.getMaxInstancesPerChunk() * state.getSpawnableChunkCount() / 289;
            source.sendSuccess(() -> Component.translatable("command.touhou.youkai.category", category.getName(), count, cap,
                    Component.translatable("command.touhou.youkai." + (count >= cap ? "full" : "available"))), false);
        } else source.sendSuccess(() -> Component.translatable("command.touhou.youkai.no_state"), false);
        if (type == RDEntityTypes.YOUKAI_CAT.value() || type == RDEntityTypes.YOUKAI_TANUKI.value()
                || type == RDEntityTypes.YOUKAI_FOX.value()) {
            var rejection = LandEntitySpawnRules.forestYoukaiRejection(type, level, pos);
            source.sendSuccess(() -> Component.translatable("command.touhou.youkai.local", LandEntitySpawnRules.forestYoukaiCount(level, pos),
                    LandEntitySpawnRules.FOREST_YOUKAI_LOCAL_LIMIT,
                    Component.translatable("command.touhou.youkai.reason." + rejection.name().toLowerCase(java.util.Locale.ROOT))), false);
        } else if (type == RDEntityTypes.GOBLIN.value()) {
            var rejection = LandEntitySpawnRules.goblinRejection(type, level, pos);
            source.sendSuccess(() -> Component.translatable("command.touhou.youkai.reason." + rejection.name().toLowerCase(java.util.Locale.ROOT)), false);
        } else {
            boolean accepted = SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.NATURAL, pos, RandomSource.create(0));
            source.sendSuccess(() -> Component.translatable("command.touhou.youkai.probe", accepted), false);
        }
        boolean region = NaturalSpawnRegions.denies(type, level, EntitySpawnReason.NATURAL, pos);
        var nearest = level.getNearestPlayer(pos.getX() + .5, pos.getY(), pos.getZ() + .5, -1, false);
        double distance = nearest == null ? -1 : Math.sqrt(nearest.distanceToSqr(pos.getX() + .5, pos.getY(), pos.getZ() + .5));
        source.sendSuccess(() -> Component.translatable("command.touhou.youkai.context", region,
                level.getGameRules().get(GameRules.SPAWN_MOBS), String.format(java.util.Locale.ROOT, "%.1f", distance)), false);
        source.sendSuccess(() -> Component.translatable("command.touhou.youkai.caveat"), false);
        return 1;
    }
}
