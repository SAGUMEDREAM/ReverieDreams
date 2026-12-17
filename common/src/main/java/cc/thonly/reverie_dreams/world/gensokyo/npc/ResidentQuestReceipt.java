package cc.thonly.reverie_dreams.world.gensokyo.npc;

/** A single delivery receipt is persisted atomically with vanilla inventory data. */
public interface ResidentQuestReceipt {
    String KEY = "ReverieQuestReceipt";

    String reverieDreams$questReceipt();

    void reverieDreams$questReceipt(String value);
}
