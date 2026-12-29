package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public record ResidentChallengeResult(UUID session, Identifier challenge, String difficulty, Outcome outcome,
                                      Map<Identifier, Double> metrics) {
    enum Recording { SAVED, ALREADY_HANDLED, RETRY }

    public enum Outcome implements StringRepresentable {
        WIN, LOSS, EXIT, TIMEOUT, DISCONNECT, INTERRUPTED;
        public static final Codec<Outcome> CODEC = StringRepresentable.fromEnum(Outcome::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final Codec<ResidentChallengeResult> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("session").forGetter(ResidentChallengeResult::session),
            Identifier.CODEC.fieldOf("challenge").forGetter(ResidentChallengeResult::challenge),
            Codec.STRING.fieldOf("difficulty").forGetter(ResidentChallengeResult::difficulty),
            Outcome.CODEC.fieldOf("outcome").forGetter(ResidentChallengeResult::outcome),
            Codec.unboundedMap(Identifier.CODEC, Codec.DOUBLE).fieldOf("metrics").forGetter(ResidentChallengeResult::metrics)
    ).apply(instance, ResidentChallengeResult::new));
    public ResidentChallengeResult { metrics = Map.copyOf(metrics); }
    void publish(ServerPlayer player) {
        var attributes = Map.of(Identifier.parse("reverie_dreams:result"), outcome.getSerializedName(),
                Identifier.parse("reverie_dreams:difficulty"), difficulty,
                Identifier.parse("reverie_dreams:session"), session.toString());
        ResidentQuestEvents.report(player, ResidentQuest.Event.CHALLENGE, challenge, 1,
                ResidentQuestCheck.Snapshot.capture(player).with(attributes, metrics));
    }
}
