package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest;
import java.util.List;
import java.util.Locale;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.COIL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.CUCUMBERS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.DELAY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.DETECTOR;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.LEATHER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.LENS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.NET;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.PICKLES;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.RADIO;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.RAIL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.RATIONS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.RECEIVER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.RESERVOIR;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.SCOPE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.SENDER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.SHRIMP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.TONIC;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementRequest.WRAPPING;

public enum KappaProfession {
    SALVAGER(25, 24, 2, NET, SHRIMP, LEATHER),
    ENGINEER(20, 30, 5, COIL, RAIL, DETECTOR, SENDER, RECEIVER),
    OPTICAL(10, 26, 2, LENS, SCOPE, DELAY),
    MERCHANT(15, 24, 2, WRAPPING, TONIC, RADIO),
    COOK(15, 24, 2, PICKLES, CUCUMBERS, RATIONS),
    GUARD(15, 40, 8, RESERVOIR, RATIONS, LEATHER);

    private final int weight;
    public final int health, armor;
    public final SettlementRequest request;
    public final List<SettlementRequest> offers;

    KappaProfession(int weight, int health, int armor, SettlementRequest request, SettlementRequest... offers) {
        this.weight = weight;
        this.health = health;
        this.armor = armor;
        this.request = request;
        this.offers = List.of(offers);
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String label() { return "entity.reverie_dreams.kappa." + id(); }
    public String model(int style) { return "kappa_" + id() + "_0" + (1 + Math.floorMod(style, 4)); }

    public static KappaProfession roll(int value) {
        int n = Math.floorMod(value, 100);
        for (var job : values()) if ((n -= job.weight) < 0) return job;
        throw new IllegalStateException("Kappa occupation weights must total 100");
    }

    public static KappaProfession parse(String name) {
        for (var job : values()) if (job.id().equals(name)) return job;
        return SALVAGER;
    }

    public static int requiredStanding(SettlementRequest product) {
        return switch (product) {
            case SENDER, RECEIVER, RADIO -> 8;
            case DELAY, DETECTOR, LEATHER -> 5;
            default -> 0;
        };
    }

    public enum Period { DAWN, WORK, LUNCH, SOCIAL, REST }

    public Period period(long time) {
        long tick = Math.floorMod(time, 24_000);
        if (tick < 1000 || tick >= 23000) return Period.DAWN;
        if (tick >= 15000) return this == GUARD ? Period.WORK : Period.REST;
        if (tick >= 12000) return Period.SOCIAL;
        return tick >= 6000 && tick < 8000 ? Period.LUNCH : Period.WORK;
    }
}
