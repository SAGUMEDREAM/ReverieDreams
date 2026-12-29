package cc.thonly.reverie_dreams.world.gensokyo.npc;

/** Per-character values are authored independently of the shared normal attack family. */
record BossSignature(int vitality, Technique technique, int lanes, int angle, String name) {
    enum Technique {
        ECLIPSE, FREEZE, PALM, ORBIT, STOP, BAT, QUAD, CROSS, DOLL, CHORD, PULSE, CUT, BLOOM, GAP,
        FIREFLY, ECHO, SEAL, COMET, MINE, MIRAGE, PREDICT, QUEST, PHOENIX, WIND, RAIN, TURRET,
        PILLAR, MIND, SUN, BLIND, REVERSE, PURE, WORLDS
    }

    static BossSignature of(String id) {
        return BossRoster.require(id).signature();
    }
}
