package cc.thonly.reverie_dreams.advancement;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.advancement.RDCriteriaTriggers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.criterion.ContextAwarePredicate;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.advancements.criterion.SimpleCriterionTrigger;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public class SimpleTrigger extends SimpleCriterionTrigger<SimpleTrigger.Condition> {
    public static final Identifier ID = ReverieDreams.id("simple_trigger");

    public static Criterion<Condition> of(Identifier powerHandCrank) {
        return RDCriteriaTriggers.SIMPLE_TRIGGER.value().createCriterion(new Condition(powerHandCrank));
    }

    public static void trigger(ServerPlayer player, Identifier identifier) {
        RDCriteriaTriggers.SIMPLE_TRIGGER.value().trigger(player, (condition) -> {
            return condition.location.equals(identifier);
        });
    }

    public Codec<Condition> codec() {
        return Condition.CODEC;
    }

    public record Condition(Identifier location, Optional<ContextAwarePredicate> player) implements SimpleInstance {
        public static final Codec<Condition> CODEC = RecordCodecBuilder.create((instance) -> {
            return instance.group(
                    Identifier.CODEC.fieldOf("trigger").forGetter(Condition::identifier),
                    EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Condition::player)
            ).apply(instance, Condition::new);
        });

        public Condition(Identifier location) {
            this(location, Optional.empty());
        }

        public Identifier identifier() {
            return this.location;
        }
    }
}
