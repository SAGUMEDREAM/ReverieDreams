package cc.thonly.reverie_dreams.component;

import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/** Only ranks paid at the strengthening table are refundable. Old stats carry no implicit orb credit. */
public record DanmakuUpgrades(int power, int speed, int split, int rapid, int precision) {
    public static final int CAPACITY = 10;
    public static final DanmakuUpgrades NONE = new DanmakuUpgrades(0, 0, 0, 0, 0);

    public enum Stat {
        POWER(5), SPEED(4), SPLIT(2), RAPID(3), PRECISION(3);

        public final int limit;

        Stat(int limit) {
            this.limit = limit;
        }

        private Codec<Integer> ranks() {
            return Codec.intRange(0, limit);
        }
    }

    public static final Codec<DanmakuUpgrades> CODEC = RecordCodecBuilder.<DanmakuUpgrades>create(instance -> instance.group(
            Stat.POWER.ranks().fieldOf("power").forGetter(DanmakuUpgrades::power),
            Stat.SPEED.ranks().fieldOf("speed").forGetter(DanmakuUpgrades::speed),
            Stat.SPLIT.ranks().fieldOf("split").forGetter(DanmakuUpgrades::split),
            Stat.RAPID.ranks().fieldOf("rapid").forGetter(DanmakuUpgrades::rapid),
            Stat.PRECISION.ranks().fieldOf("precision").forGetter(DanmakuUpgrades::precision)
    ).apply(instance, DanmakuUpgrades::new)).validate(ranks -> ranks.total() <= CAPACITY
            ? DataResult.success(ranks) : DataResult.error(() -> "Danmaku upgrade capacity exceeded"));

    public static DanmakuUpgrades of(ItemStack stack) {
        return stack.getOrDefault(RDDataComponentTypes.DANMAKU_UPGRADES.value(), NONE);
    }

    public int total() {
        return power + speed + split + rapid + precision;
    }

    public int rank(Stat stat) {
        return switch (stat) {
            case POWER -> power;
            case SPEED -> speed;
            case SPLIT -> split;
            case RAPID -> rapid;
            case PRECISION -> precision;
        };
    }

    public boolean canRaise(Stat stat) {
        return total() < CAPACITY && rank(stat) < stat.limit;
    }

    public DanmakuUpgrades raise(Stat stat) {
        if (!canRaise(stat)) throw new IllegalArgumentException("Cannot raise " + stat);
        return new DanmakuUpgrades(power + (stat == Stat.POWER ? 1 : 0),
                speed + (stat == Stat.SPEED ? 1 : 0), split + (stat == Stat.SPLIT ? 1 : 0),
                rapid + (stat == Stat.RAPID ? 1 : 0), precision + (stat == Stat.PRECISION ? 1 : 0));
    }

    public int cooldown(int ticks) {
        return Math.max(1, ticks - rapid);
    }

    public float spreadFactor() {
        return 1f - 0.15f * precision;
    }

    public float yawOffset(int index) {
        return (index - split * 0.5f) * 6f * spreadFactor();
    }

    /** Each additional lane raises total potential damage by 30%, shared between all lanes. */
    public DanmakuProperties applyTo(DanmakuProperties current, DanmakuProperties base) {
        float volley = base.damage() * (1f + 0.20f * power) * (1f + 0.30f * split);
        return current.withDamage(volley / (1 + split)).withCount(1 + split)
                .withSpeed(base.actualSpeed() + 0.25f * speed).withSpeedVersion(DanmakuProperties.CURRENT_SPEED_VERSION);
    }
}
