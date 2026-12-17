package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import java.util.Locale;

/** Shared progress references the ordinary quest format; rewards remain personal. */
public record ResidentSharedTask(Scope scope, Identifier quest, int rotationDays, int minimumContribution) {
    public enum Scope implements StringRepresentable {
        TEAM, WORLD;
        static final Codec<Scope> CODEC = StringRepresentable.fromEnum(Scope::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final Codec<ResidentSharedTask> CODEC = RecordCodecBuilder.<ResidentSharedTask>create(i -> i.group(
            Scope.CODEC.fieldOf("scope").forGetter(ResidentSharedTask::scope), Identifier.CODEC.fieldOf("quest").forGetter(ResidentSharedTask::quest),
            Codec.intRange(0, 365).optionalFieldOf("rotation_days", 0).forGetter(ResidentSharedTask::rotationDays),
            Codec.intRange(1, 1000000).optionalFieldOf("minimum_contribution", 1).forGetter(ResidentSharedTask::minimumContribution)
    ).apply(i, ResidentSharedTask::new)).validate(definition -> (definition.scope == Scope.WORLD) == (definition.rotationDays > 0)
            ? DataResult.success(definition) : DataResult.error(() -> "world activities require game-day rotation; teams use no rotation"));
}
