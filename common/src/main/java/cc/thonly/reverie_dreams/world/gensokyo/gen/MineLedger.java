package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Opening the shutters is shared. Sample records, payment and the optional rubbing are personal. */
final class MineLedger extends SavedData {
    static final int SOUND = 1, STONE = 2, JEWEL = 4, HOLLOW = 8, FOUND = 16, CLEARED = 32,
            VENT = 64, PAID = 128, RUBBING = 256, NOTES = 512;
    private static final int TRAINING = SOUND | STONE | JEWEL | HOLLOW;

    record Card(int flags, int choice) {
        static final Card EMPTY = new Card(0, 0);
        static final Codec<Card> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 1023).fieldOf("marks").forGetter(Card::flags),
                Codec.intRange(0, 3).fieldOf("orb").forGetter(Card::choice)).apply(i, Card::new));

        boolean has(int mark) { return (flags & mark) == mark; }
        Card mark(int flag) { return new Card(flags | flag, choice); }
        Card next() { return new Card(flags, (choice + 1) % 4); }
        boolean trained() { return has(TRAINING); }
        boolean payable() { return has(TRAINING | FOUND | CLEARED | VENT) && !has(PAID); }
    }

    static final Codec<MineLedger> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("ventilated").forGetter(data -> data.ventilated),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Card.CODEC).fieldOf("cards")
                    .forGetter(data -> Map.copyOf(data.cards))).apply(i, MineLedger::new));
    private static final SavedDataType<MineLedger> TYPE = new SavedDataType<>(
            ReverieDreams.id("rainbow_mine"), () -> new MineLedger(false, Map.of()), CODEC, DataFixTypes.LEVEL);

    private final Map<UUID, Card> cards;
    private boolean ventilated;

    MineLedger(boolean ventilated, Map<UUID, Card> cards) {
        this.ventilated = ventilated;
        this.cards = new HashMap<>(cards);
    }

    static MineLedger get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    boolean ventilated() { return ventilated; }
    Card card(UUID id) { return cards.getOrDefault(id, Card.EMPTY); }

    void save(UUID id, Card card) {
        if (card.equals(card(id))) return;
        cards.put(id, card);
        if (card.has(VENT)) ventilated = true;
        setDirty();
    }
}
