package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkLoads;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.LoggerFactory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

/** Bounded, cancellable landmark warmup; never repaints or resets existing chunks. */
public final class GensokyoPregenerateCommandService implements CommandService {
    private static final Map<MinecraftServer, Job> JOBS = new WeakHashMap<>();

    @Override public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("pregenerate").requires(PermissionPredicates.isGameMasters())
                .then(Commands.literal("cancel").executes(context -> {
                    Job job=JOBS.get(context.getSource().getServer());
                    if(job==null){context.getSource().sendFailure(Component.translatableWithFallback("command.touhou.pregenerate.idle", "No pregeneration job is running."));return 0;}
                    job.close();
                    context.getSource().sendSuccess(() -> Component.translatable("command.touhou.pregenerate.cancelled"),false);
                    return 1;
                }))
                .then(Commands.literal("status").executes(context -> {
                    Job job = JOBS.get(context.getSource().getServer());
                    context.getSource().sendSuccess(() -> Component.translatableWithFallback(
                            "command.touhou.pregenerate.status", "Pregeneration: %s/%s chunks.", job == null ? 0 : job.completed,
                            job == null ? 0 : job.total), false);
                    return job == null ? 0 : 1;
                }))
                .then(Commands.literal("start").then(Commands.argument("id", IdentifierArgument.id()).suggests((context,builder) -> {
                    for(var entry:GensokyoLandmarks.sortedEntries()) FilteredSuggestions.resource(builder,entry.getKey());
                    return builder.buildFuture();
                }).then(Commands.argument("radius", IntegerArgumentType.integer(1,16)).executes(context -> {
                    var source=context.getSource();
                    var landmark=GensokyoLandmarks.get(IdentifierArgument.getId(context,"id")).orElse(null);
                    if(landmark==null){source.sendFailure(Component.translatable("command.touhou.teleport.unknown",IdentifierArgument.getId(context,"id")));return 0;}
                    ServerLevel level=GensokyoWorlds.getLevel(source.getServer());
                    if(level==null){source.sendFailure(Component.translatable("command.touhou.teleport.no_level"));return 0;}
                    if(JOBS.containsKey(source.getServer())){source.sendFailure(Component.translatable("command.touhou.pregenerate.busy"));return 0;}
                    Job job=new Job(source,level,landmark.x()>>4,landmark.z()>>4,IntegerArgumentType.getInteger(context,"radius"));
                    JOBS.put(source.getServer(),job);
                    source.sendSuccess(() -> Component.translatable("command.touhou.pregenerate.started",job.total),false);
                    job.poll();return 1;
                }))));
    }

    private static final class Job {
        final CommandSourceStack source;
        final ServerLevel level;
        final ArrayDeque<ChunkPos> pending=new ArrayDeque<>();
        final int total;
        GensokyoChunkLoads tickets;
        CompletableFuture<?> batch;
        long deadline;
        int batchSize,completed;
        boolean closed;

        Job(CommandSourceStack source,ServerLevel level,int x,int z,int radius){
            this.source=source;this.level=level;
            // Near-to-far rings make the first completed chunks useful immediately.
            for(int r=0;r<=radius;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)
                if(Math.max(Math.abs(dx),Math.abs(dz))==r)pending.addLast(new ChunkPos(x+dx,z+dz));
            total=pending.size();
        }
        void close(){
            if(closed)return;
            closed=true;
            if(tickets!=null)tickets.close();
            JOBS.remove(source.getServer(),this);
        }
        void poll(){
            if(closed)return;
            try {
                var generator=(GensokyoChunkGenerator)level.getChunkSource().getGenerator();
                if(batch!=null){
                    if(!batch.isDone()){
                        if(System.nanoTime()>deadline)throw new IllegalStateException("Warmup chunk load timed out");
                        DelayedTask.create(source.getServer(),1,this::poll);return;
                    }
                    batch.join();
                    tickets.close();tickets=null;batch=null;completed+=batchSize;
                }
                if(pending.isEmpty()){
                    source.sendSuccess(() -> Component.translatable("command.touhou.pregenerate.done",completed),false);
                    close();return;
                }
                if(!generator.generationPriority().busy()){
                    tickets=new GensokyoChunkLoads(level);
                    var requests=new ArrayList<CompletableFuture<?>>();
                    requests.add(generator.prepareAuthoredStructures(level));
                    batchSize=0;
                    while(!pending.isEmpty()&&batchSize<2){requests.add(tickets.load(pending.removeFirst()));batchSize++;}
                    batch=CompletableFuture.allOf(requests.toArray(CompletableFuture[]::new));
                    deadline=System.nanoTime()+120_000_000_000L;
                }
                DelayedTask.create(source.getServer(),1,this::poll);
            }catch(Exception failure){
                source.sendFailure(Component.translatable("command.touhou.pregenerate.failed",completed,total));
                LoggerFactory.getLogger(GensokyoPregenerateCommandService.class).warn("Landmark warmup failed",failure);
                close();
            }
        }
    }
    public static boolean running(MinecraftServer server){return JOBS.containsKey(server);}
    public static void stopped(MinecraftServer server){var job=JOBS.get(server);if(job!=null)job.close();}
}
