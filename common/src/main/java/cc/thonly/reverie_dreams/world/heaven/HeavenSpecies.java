package cc.thonly.reverie_dreams.world.heaven;

import net.minecraft.world.entity.MobCategory;

public enum HeavenSpecies {
    CRANE("cloud_crane", .72f, 1.55f, 14, 0, true),
    HARE("peach_hare", .5f, .68f, 8, 0, false),
    SPARROW("cloud_sparrow", .38f, .38f, 6, 0, true),
    KOI("mirror_koi", .55f, .38f, 6, 0, true),
    BUTTERFLY("scarlet_butterfly", .38f, .32f, 4, 0, true),
    SKYFISH("cloud_swimmer", .88f, .74f, 20, 3, true),
    STAG("peach_stag", .92f, 1.6f, 28, 5, false),
    ENVOY("dragon_palace_envoy", .64f, 1.78f, 32, 4, true),
    FAIRY("scarlet_cloud_fairy", .62f, 1.1f, 16, 3, true),
    THUNDER("thunder_wisp", .78f, .82f, 22, 5, true),
    BOULDER("floating_crag", .96f, .98f, 32, 6, true),
    SPIRIT("temperament_spirit", .72f, .96f, 24, 4, true),
    RAIJU("heaven_raiju", 1.28f, 1.24f, 80, 7, true);

    public final String id;
    public final float width;
    public final float height;
    final int health;
    final int damage;
    final boolean hovering;

    HeavenSpecies(String id, float width, float height, int health, int damage, boolean hovering) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.hovering = hovering;
    }

    public boolean hostile() {
        return switch (this) {
            case FAIRY, THUNDER, BOULDER, SPIRIT, RAIJU -> true;
            default -> false;
        };
    }

    public int patternCount() {
        return this == KOI ? 3 : 1;
    }

    public MobCategory category() {
        if (hostile()) return MobCategory.MONSTER;
        return this == KOI ? MobCategory.WATER_AMBIENT : MobCategory.CREATURE;
    }
}
