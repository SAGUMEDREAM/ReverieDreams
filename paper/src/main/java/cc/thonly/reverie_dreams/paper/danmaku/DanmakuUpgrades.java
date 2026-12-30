package cc.thonly.reverie_dreams.paper.danmaku;

import java.util.ArrayList;
import java.util.List;

/** The rank ledger is the only source of orb credit. Never infer payments from projectile stats. */
public record DanmakuUpgrades(int power, int speed, int split, int rapid, int precision) {
    public static final int CAPACITY = 10;
    public static final DanmakuUpgrades NONE = new DanmakuUpgrades(0, 0, 0, 0, 0);

    public enum Stat {
        POWER(5, "minecraft:gunpowder", "red"),
        SPEED(4, "minecraft:feather", "green"),
        SPLIT(2, "reverie_dreams:fairy_dust", "purple"),
        RAPID(3, "minecraft:redstone", "yellow"),
        PRECISION(3, "minecraft:amethyst_shard", "blue");

        public final int limit;
        public final String starter, orb;

        Stat(int limit, String starter, String colour) {
            this.limit = limit;
            this.starter = starter;
            this.orb = "reverie_dreams:" + colour + "_orb";
        }

        public Cost cost(int target) {
            if (target < 1 || target > limit) throw new IllegalArgumentException("Invalid rank " + target);
            int amount = switch (target) {
                case 1, 4 -> 4;
                case 2 -> 1;
                case 3 -> 2;
                case 5 -> 6;
                default -> throw new IllegalArgumentException("Unknown rank");
            };
            return new Cost(target == 1 ? starter : orb, amount);
        }
    }

    public record Cost(String id, int amount) {}
    public record Upgrade(Stat stat, Cost material, int levels, DanmakuUpgrades result) {}

    public DanmakuUpgrades {
        int[] ranks = {power, speed, split, rapid, precision};
        for (Stat stat : Stat.values()) {
            int rank = ranks[stat.ordinal()];
            if (rank < 0 || rank > stat.limit) throw new IllegalArgumentException("Invalid " + stat + " rank " + rank);
        }
        if (power + speed + split + rapid + precision > CAPACITY) throw new IllegalArgumentException("Capacity exceeded");
    }

    public static DanmakuUpgrades decode(int[] values) {
        if (values == null) return NONE;
        if (values.length != 5) throw new IllegalArgumentException("Expected five danmaku ranks");
        return new DanmakuUpgrades(values[0], values[1], values[2], values[3], values[4]);
    }

    public int[] encode() { return new int[]{power, speed, split, rapid, precision}; }
    public int total() { return power + speed + split + rapid + precision; }
    public int rank(Stat stat) {
        return switch (stat) {
            case POWER -> power;
            case SPEED -> speed;
            case SPLIT -> split;
            case RAPID -> rapid;
            case PRECISION -> precision;
        };
    }

    public Upgrade upgrade(String material, int count) {
        if (total() == CAPACITY) return null;
        for (Stat stat : Stat.values()) {
            int target = rank(stat) + 1;
            if (target > stat.limit) continue;
            Cost cost = stat == Stat.SPEED && target == 1 && material.equals("reverie_dreams:speed_feather")
                    ? new Cost(material, 1) : stat.cost(target);
            if (!cost.id.equals(material) || count < cost.amount) continue;
            int[] next = encode();
            next[stat.ordinal()] = target;
            return new Upgrade(stat, cost, target, decode(next));
        }
        return null;
    }

    /** Carry half an orb into the next colour, in the order defined by DanmakuStrengthening. */
    public List<Cost> refunds() {
        var result = new ArrayList<Cost>();
        int carry = 0;
        for (Stat stat : Stat.values()) {
            for (int level = 2; level <= rank(stat); level++) carry += stat.cost(level).amount;
            if (carry >= 2) result.add(new Cost(stat.orb, carry / 2));
            carry %= 2;
        }
        return List.copyOf(result);
    }

    public int cooldown(int baseTicks) { return Math.max(1, baseTicks - rapid); }
    public float spreadFactor() { return 1f - .15f * precision; }
    public float yawOffset(int lane) { return (lane - split * .5f) * 6f * spreadFactor(); }
    public float damage(float base) { return base * (1f + .20f * power) * (1f + .30f * split) / (1 + split); }
    public float actualSpeed(float base) { return base + .25f * speed; }
}
