package cc.thonly.reverie_dreams.world.gensokyo.npc;

/** Quest and challenge deliveries each keep their own receipt alongside the vanilla inventory. */
public interface ResidentQuestReceipt {
    String KEY = "ReverieQuestReceipt";
    String CHALLENGE_KEY = "ReverieChallengeReceipt";

    String reverieDreams$questReceipt();

    void reverieDreams$questReceipt(String value);

    String reverieDreams$challengeReceipt();

    void reverieDreams$challengeReceipt(String value);
}
