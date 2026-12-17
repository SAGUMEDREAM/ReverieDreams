package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.Optional;

/** Ordered stages share the ordinary condition and settlement contracts. */
public record ResidentQuestFlow(int version, List<Stage> stages, List<Bonus> bonuses, boolean retry,
                                Optional<Identifier> exclusive) {
    static final Codec<ResidentQuestFlow> CODEC = RecordCodecBuilder.<ResidentQuestFlow>create(i -> i.group(
            Codec.intRange(1, 1000000).fieldOf("version").forGetter(ResidentQuestFlow::version),
            Stage.CODEC.listOf(1, 32).fieldOf("stages").forGetter(ResidentQuestFlow::stages),
            Bonus.CODEC.listOf(0, 8).optionalFieldOf("bonuses", List.of()).forGetter(ResidentQuestFlow::bonuses),
            Codec.BOOL.optionalFieldOf("retry", true).forGetter(ResidentQuestFlow::retry),
            Identifier.CODEC.optionalFieldOf("exclusive").forGetter(ResidentQuestFlow::exclusive)
    ).apply(i, ResidentQuestFlow::new)).validate(flow -> flow.stages.stream().map(Stage::id).distinct().count() == flow.stages.size()
            && flow.bonuses.stream().map(Bonus::id).distinct().count() == flow.bonuses.size()
            ? DataResult.success(flow) : DataResult.error(() -> "duplicate stage or bonus ID"));
    public ResidentQuestFlow { stages = List.copyOf(stages); bonuses = List.copyOf(bonuses); }
    public record Stage(Identifier id, String title, ResidentQuest.Condition objectives,
                        Optional<ResidentQuest.Condition> failWhen, long timeout) {
        static final Codec<Stage> CODEC = RecordCodecBuilder.<Stage>create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Stage::id), Codec.STRING.fieldOf("title").forGetter(Stage::title),
                ResidentQuest.CONDITION_CODEC.fieldOf("objectives").forGetter(Stage::objectives),
                ResidentQuest.CONDITION_CODEC.optionalFieldOf("fail_when").forGetter(Stage::failWhen),
                ResidentQuest.ticks(0, 1000000000L).optionalFieldOf("timeout", 0L).forGetter(Stage::timeout)
        ).apply(i, Stage::new)).validate(stage -> stage.title.isBlank() || stage.title.length() > 120
                ? DataResult.error(() -> "invalid stage title") : DataResult.success(stage));
    }
    public record Bonus(Identifier id, ResidentQuest.Condition objectives, List<ResidentQuest.Reward> rewards) {
        static final Codec<Bonus> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Bonus::id),
                ResidentQuest.CONDITION_CODEC.fieldOf("objectives").forGetter(Bonus::objectives),
                ResidentQuest.Reward.CODEC.listOf(0, 8).fieldOf("rewards").forGetter(Bonus::rewards)
        ).apply(i, Bonus::new));
        public Bonus { rewards = List.copyOf(rewards); }
    }
    Stage stage(Identifier id) { return stages.stream().filter(stage -> stage.id.equals(id)).findFirst().orElse(null); }
}
