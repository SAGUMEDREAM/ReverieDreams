package cc.thonly.reverie_dreams.world.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.Pools;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.List;
import java.util.function.Function;

/** Street reservation families; native jigsaw chooses a house before seeded plot packing. */
public final class HumanVillagePools {
    private HumanVillagePools() {}

    public record Lot(String name, int minX, int maxX, int depth) {
        public ResourceKey<StructureTemplatePool> start() {
            return ResourceKey.create(Registries.TEMPLATE_POOL, ReverieDreams.id("gensokyo/human_village/" + name + "/start"));
        }
    }

    public static final List<Lot> LOTS = List.of(new Lot("homes", -7, 9, 20), new Lot("workshops", -13, 6, 10),
            new Lot("longhouses", -17, 15, 10), new Lot("shops", -14, 9, 32), new Lot("docks", -13, 8, 23),
            new Lot("compact_homes", -7, 5, 14), new Lot("small_homes", -7, 5, 10),
            new Lot("courtyard_homes", -11, 11, 10));

    public static Lot lot(ResourceKey<StructureTemplatePool> key) {
        return LOTS.stream().filter(lot -> lot.start().equals(key)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown human village start pool " + key));
    }

    public static void bootstrap(BootstrapContext<StructureTemplatePool> context) {
        var empty = context.lookup(Registries.TEMPLATE_POOL).getOrThrow(Pools.EMPTY);
        for (var lot : LOTS) {
            var buildings = ResourceKey.create(Registries.TEMPLATE_POOL,
                    ReverieDreams.id("gensokyo/human_village/" + lot.name() + "/buildings"));
            List<Pair<String, Integer>> members = switch (lot.name()) {
                case "homes" -> List.of(Pair.of("house_a", 2), Pair.of("house_c", 2), Pair.of("b_wide_15", 1), Pair.of("b_wide_17", 1));
                case "compact_homes" -> List.of(Pair.of("house_b", 2), Pair.of("b_corner_goods", 1), Pair.of("b_narrow_9", 1), Pair.of("b_narrow_11", 2));
                case "small_homes" -> List.of(Pair.of("house_b", 1), Pair.of("b_mirror", 1), Pair.of("b_narrow_9", 2), Pair.of("b_narrow_11", 2));
                case "workshops" -> List.of(Pair.of("house_d", 1), Pair.of("d_work_live", 2), Pair.of("d_short_16", 2), Pair.of("d_short_18", 2));
                case "longhouses" -> List.of(Pair.of("b_row_3", 1), Pair.of("b_row_3_mirror", 1), Pair.of("b_row_2", 2));
                case "shops" -> List.of(Pair.of("tea_house", 2), Pair.of("tavern", 1));
                case "docks" -> List.of(Pair.of("boat_house", 3), Pair.of("d_work_live", 1));
                case "courtyard_homes" -> List.of(Pair.of("court_tea", 2), Pair.of("court_weaver", 2),
                        Pair.of("court_side", 2), Pair.of("court_family", 2), Pair.of("court_rear_9", 1),
                        Pair.of("court_rear_11", 1), Pair.of("court_pair", 2), Pair.of("court_corner_shop", 1));
                default -> throw new IllegalStateException(lot.name());
            };
            context.register(buildings, new StructureTemplatePool(empty, members.stream()
                    .<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>>map(member -> Pair.of(StructurePoolElement.single("reverie_dreams:gensokyo/human_village_" + member.getFirst()), member.getSecond()))
                    .toList(), StructureTemplatePool.Projection.RIGID));
            context.register(lot.start(), new StructureTemplatePool(empty,
                    List.of(Pair.of(StructurePoolElement.single("reverie_dreams:gensokyo/human_village_socket_" + lot.name()), 1)),
                    StructureTemplatePool.Projection.RIGID));
        }
    }
}
