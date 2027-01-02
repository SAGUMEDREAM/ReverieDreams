package cc.thonly.reverie_dreams.world.moon.field;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.moon.MoonBiomes;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.List;

import static cc.thonly.reverie_dreams.world.moon.field.LunarSpread.BASINS;
import static cc.thonly.reverie_dreams.world.moon.field.LunarSpread.COMPLEXES;
import static cc.thonly.reverie_dreams.world.moon.field.LunarSpread.REMNANTS;
import static cc.thonly.reverie_dreams.world.moon.field.LunarSpread.SANCTUARIES;
import static cc.thonly.reverie_dreams.world.moon.field.LunarSpread.STATIONS;
import static cc.thonly.reverie_dreams.world.moon.field.LunarSpread.WAYPOINTS;

/** Floor is the walkable foundation layer of the authored template, not the player's feet. */
public enum LunarSite implements StringRepresentable {
    ENGINEERING("moon_empty_building", STATIONS, 0, "supply"),
    PATIO("patio", STATIONS, 0, null),
    SIGNAL("signal_tower", STATIONS, 0, null),
    MINE("lunar_mine", STATIONS, 12, "mine"),
    INSTITUTE("moon_institute", COMPLEXES, 8, "institute"),
    ISOLATION("quarantine_pool", COMPLEXES, 12, "anomaly"),
    GARRISON("lunar_garrison", COMPLEXES, 0, "garrison"),
    LOST("lunar_garrison_lost", COMPLEXES, 0, "lost"),
    GARDEN("lunar_purification", SANCTUARIES, 0, "purification"),
    ICE("lunar_vault", BASINS, 12, "vault"),
    SEA("lunar_abyss", BASINS, 0, "abyss"),
    POST("lunar_outpost", WAYPOINTS, 0, null),
    WRECK("lunar_wreck", WAYPOINTS, 0, "wreck"),
    TREE("copper_tree", REMNANTS, 0, null),
    WELL("moonstone_well", REMNANTS, 0, null),
    DEBRIS("lunar_debris", REMNANTS, 0, null);

    public static final StringRepresentable.EnumCodec<LunarSite> CODEC = StringRepresentable.fromEnum(LunarSite::values);
    public static final Identifier HARBOR = template("lunar_harbor");
    public final LunarSpread spread;
    public final int floor;
    public final ResourceKey<Structure> key;
    public final ResourceKey<StructureTemplatePool> pool;
    public final String signal;

    LunarSite(String id, LunarSpread spread, int floor, String signal) {
        this.spread = spread;
        this.floor = floor;
        this.key = ResourceKey.create(Registries.STRUCTURE, ReverieDreams.id(id));
        this.pool = ResourceKey.create(Registries.TEMPLATE_POOL, key.identifier());
        this.signal = signal;
    }

    @Override public String getSerializedName() { return key.identifier().getPath(); }

    public HolderSet<Biome> biomes(HolderGetter<Biome> lookup) {
        return switch (this) {
            case ICE -> HolderSet.direct(lookup.getOrThrow(MoonBiomes.SHADOW_ICE_CRATER));
            case SEA -> HolderSet.direct(lookup.getOrThrow(RDBuiltinBiomes.MOON_SEA), lookup.getOrThrow(MoonBiomes.LUNAR_OCEAN));
            default -> HolderSet.direct(lookup.getOrThrow(RDBuiltinBiomes.THE_MOON), lookup.getOrThrow(MoonBiomes.BASALT_MARE));
        };
    }

    public List<Identifier> templates() {
        // Keep the old resource paths intact for already serialized jigsaw pieces.
        return switch (this) {
            case PATIO, SIGNAL -> List.of(key.identifier());
            case TREE -> List.of(template("copper_tree"), template("copper_tree_broken"), template("copper_tree_oxidized"));
            default -> List.of(template(getSerializedName()));
        };
    }

    private static Identifier template(String name) { return ReverieDreams.id("lunar_field/" + name); }
}
