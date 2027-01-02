package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData.Role;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Seeded building-instance slots; the saved population, never loaded-entity counts, owns vacancies. */
final class TenguSettlementResidents {
    private static final String LEGACY = "rd_tengu_settlement_actor:";
    private static final int SEARCH_RADIUS = 5;
    private record PopulationPlan(GensokyoMapData source, List<Candidate> candidates) {}
    private static final Map<ServerLevel, PopulationPlan> PLANS = new WeakHashMap<>();
    record Candidate(Identifier id, GensokyoMapData.Anchor anchor, Role role, boolean crow, int ordinal,
                     String legacyTag, String legacyName) {
        boolean matchesTags(Set<String> tags) {
            return tags.contains(TenguResidents.SLOT_TAG + id)
                    || legacyTag != null && tags.contains(legacyTag)
                    && tags.stream().noneMatch(tag -> tag.startsWith(TenguResidents.SLOT_TAG));
        }
    }
    private TenguSettlementResidents() {}

    static void tick(ServerLevel level, GensokyoMapData map) {
        if (level.getGameTime() % 20 != 0) return;
        var cached = PLANS.get(level);
        if (cached == null || cached.source() != map) {
            cached = new PopulationPlan(map, plan(map.anchors()));
            PLANS.put(level, cached);
        }
        var plan = cached.candidates();
        if (plan.isEmpty()) return;
        var population = level.getDataStorage().computeIfAbsent(TenguResidentData.TYPE);
        var bounds = new AABB(TenguSettlementPlan.MIN_X, level.getMinY(), TenguSettlementPlan.MIN_Z,
                TenguSettlementPlan.MIN_X + TenguSettlementPlan.WIDTH, level.getMaxY(),
                TenguSettlementPlan.MIN_Z + TenguSettlementPlan.DEPTH);
        var loaded = level.getEntitiesOfClass(Tengu.class, bounds, Tengu::isAlive);
        int arrivals = 0;
        for (var candidate : plan) {
            var old = population.resident(candidate.id());
            if (old != null && !old.deceased()) continue; // Includes unloaded, moved and tamed residents.
            if (!population.canSpawn(candidate.id(), level.getGameTime())) continue;
            // Recover an already-saved entity if a crash saved entity chunks before the ledger.
            // Its exact slot tag takes precedence over creating another body for that slot.
            Tengu legacy = loaded.stream()
                    .filter(t -> t.isCrow() == candidate.crow() && candidate.matchesTags(t.entityTags()) && !t.isTame())
                    .min(Comparator.comparing(Tengu::getUUID)).orElse(null);
            if (legacy == null && (arrivals >= 2 || !level.isPositionEntityTicking(candidate.anchor().pos()))) continue;
            var slot = resolve(level, candidate);
            if (slot == null) continue;
            if (legacy != null) {
                clearLegacyName(legacy, candidate);
                TenguResidents.bind(legacy, slot);
                continue;
            }
            var type = candidate.crow() ? RDEntityTypes.CROW_TENGU.value() : RDEntityTypes.WHITE_WOLF_TENGU.value();
            Tengu entity = (Tengu) type.create(level, EntitySpawnReason.STRUCTURE);
            if (entity == null) continue;
            entity.snapTo(Vec3.atBottomCenterOf(slot.home()));
            if (!level.noCollision(entity) || !level.getEntities(entity, entity.getBoundingBox()).isEmpty()) continue;
            entity.finalizeSpawn(level, level.getCurrentDifficultyAt(slot.home()), EntitySpawnReason.STRUCTURE, null);
            if (candidate.crow() && candidate.role() != Role.REPORTER)
                entity.getInventory().setMainHand(ItemStack.EMPTY);
            entity.setPersistenceRequired();
            // Commit the reservation only after insertion succeeds. A failed insert cannot consume a slot.
            if (!level.addFreshEntity(entity)) continue;
            if (!TenguResidents.bind(entity, slot)) {
                entity.discard(); // Only this just-created, unclaimed entity.
                continue;
            }
            if (candidate.legacyTag() != null) entity.addTag(candidate.legacyTag());
            arrivals++;
        }
        // Old generated English labels are migration inputs only, never newly displayed.
        for (var actor : loaded)
            for (var candidate : plan)
                if (candidate.legacyTag() != null && actor.entityTags().contains(candidate.legacyTag()))
                    clearLegacyName(actor, candidate);
    }

    private static void clearLegacyName(Tengu actor, Candidate candidate) {
        if (candidate.legacyName() != null && actor.getCustomName() != null
                && candidate.legacyName().equals(actor.getCustomName().getString())) {
            actor.setCustomName(null);
            actor.setCustomNameVisible(false);
        }
    }

    static List<Candidate> plan(List<GensokyoMapData.Anchor> anchors) {
        var result = new ArrayList<Candidate>();
        var buildings = anchors.stream().filter(a -> "template".equalsIgnoreCase(a.type()) && a.template() != null
                && a.template().getNamespace().equals("reverie_dreams") && a.scale() == 1 && a.integrity() == 1
                && TenguSettlementPlan.inside(a.pos().getX(), a.pos().getZ()))
                .sorted(Comparator.comparingInt((GensokyoMapData.Anchor a) -> priority(a.template().getPath()))
                        .thenComparingInt(a -> a.id().hashCode()).thenComparing(a -> a.id().toString())).toList();
        for (var anchor : buildings) {
            String name = anchor.template().getPath().replace("gensokyo/", "");
            Role role = switch (name) {
                case "tengu_gate", "tengu_guardhouse", "tengu_watchtower" -> Role.GUARD;
                case "tengu_tavern" -> Role.TAVERN;
                case "tengu_press" -> Role.REPORTER;
                default -> TenguSettlementCatalog.TEMPLATES.get(TenguSettlementPlan.Role.SHOP).contains(name) ? Role.SHOPKEEPER
                        : TenguSettlementCatalog.TEMPLATES.get(TenguSettlementPlan.Role.HOME).contains(name)
                        || name.startsWith("tengu_cliff_") ? Role.RESIDENT : null;
            };
            if (role == null) continue;
            // The second resident at a paper works is a courier, leaving the original shopkeeper at their counter.
            boolean logistics = name.startsWith("tengu_paper") || name.equals("tengu_kura");
            boolean staffed = logistics || role == Role.TAVERN || role == Role.GUARD;
            int count = staffed ? 2 : role == Role.RESIDENT ? 1 + Math.floorMod(anchor.id().hashCode(), 2) : 1;
            for (int ordinal = 0; ordinal < count && result.size() < TenguResidentData.MAX_POPULATION; ordinal++) {
                String legacy = switch (name) {
                    case "tengu_gate" -> "gate_guard";
                    case "tengu_tavern" -> "tavern_keeper";
                    case "tengu_press" -> "press_reporter";
                    default -> null;
                };
                String oldName = switch (name) {
                    case "tengu_gate" -> "White Wolf Tengu - Gate Guard";
                    case "tengu_tavern" -> "Crow Tengu - Tavern Keeper";
                    case "tengu_press" -> "Crow Tengu - Press Reporter";
                    default -> null;
                };
                Identifier id = Identifier.fromNamespaceAndPath(anchor.id().getNamespace(),
                        "tengu_population/" + anchor.id().getPath() + "/" + ordinal);
                boolean crow = role != Role.GUARD && (role != Role.RESIDENT
                        || Math.floorMod(anchor.id().hashCode() + ordinal, 3) != 0);
                Role occupation = staffed && ordinal == 1 && role != Role.GUARD ? Role.RESIDENT : role;
                result.add(new Candidate(id, anchor, occupation, crow, ordinal, legacy == null || ordinal != 0 ? null : LEGACY + legacy,
                        ordinal == 0 ? oldName : null));
            }
        }
        return List.copyOf(result);
    }

    private static int priority(String template) {
        return switch (template) {
            case "gensokyo/tengu_gate", "gensokyo/tengu_tavern", "gensokyo/tengu_press" -> 0;
            default -> template.contains("house_") || template.contains("row_") || template.contains("cliff_") ? 2 : 1;
        };
    }

    private static TenguResidentData.Slot resolve(ServerLevel level, Candidate candidate) {
        var anchor = candidate.anchor();
        var metadata = BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(anchor.template()).orElse(null);
        if (metadata == null) return null;
        var points = metadata.value().functionPoints();
        BlockPos min = points.stream().filter(p -> p.id().equals("body_min")).map(p -> p.pos()).findFirst().orElse(null);
        BlockPos max = points.stream().filter(p -> p.id().equals("body_max")).map(p -> p.pos()).findFirst().orElse(null);
        BlockPos entrance = points.stream().filter(p -> p.id().equals("entrance")).map(p -> p.pos()).findFirst().orElse(null);
        if (min == null || max == null || entrance == null) return null;
        int x = (min.getX() + max.getX()) / 2, z = (min.getZ() + max.getZ()) / 2;
        BlockPos center = new BlockPos(x + candidate.ordinal() * 2, min.getY() + 1, z);
        BlockPos home = findStandable(level, transform(anchor, center));
        if (home == null) home = findStandable(level, transform(anchor, entrance));
        if (home == null) return null;
        BlockPos post = findStandable(level, transform(anchor, entrance.offset(0, 1, 2)));
        if (post == null || post.distSqr(home) > 100) post = home;
        BlockPos walk = findStandable(level, transform(anchor, entrance.offset(2, 1, -2)));
        if (walk == null || walk.distSqr(post) > 100) walk = home.distSqr(post) <= 100 ? home : post;
        if (candidate.ordinal() == 1 && (anchor.template().getPath().startsWith("gensokyo/tengu_paper")
                || anchor.template().getPath().equals("gensokyo/tengu_kura"))) {
            // Keep the takeoff point on the street, outside the workshop roof.
            post = walk;
            home = walk;
        }
        return new TenguResidentData.Slot(candidate.id(), anchor.id(), candidate.role(), candidate.crow(), home, post, walk);
    }

    static BlockPos transform(GensokyoMapData.Anchor anchor, BlockPos local) {
        return StructureTemplate.transform(local, Mirror.valueOf(anchor.mirror()), Rotation.valueOf(anchor.rotation()),
                BlockPos.ZERO).offset(anchor.pos());
    }

    private static BlockPos findStandable(ServerLevel level, BlockPos origin) {
        for (int radius = 0; radius <= SEARCH_RADIUS; radius++)
            for (int dx = -radius; dx <= radius; dx++)
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    for (int dy = 0; dy <= 4; dy++) {
                        BlockPos feet = origin.offset(dx, dy == 0 ? 0 : (dy % 2 == 0 ? -dy / 2 : (dy + 1) / 2), dz);
                        LevelChunk chunk = level.getChunkSource().getChunkNow(feet.getX() >> 4, feet.getZ() >> 4);
                        if (chunk == null || !level.isPositionEntityTicking(feet)) continue;
                        var below = chunk.getBlockState(feet.below());
                        var body = chunk.getBlockState(feet);
                        var head = chunk.getBlockState(feet.above());
                        if (!body.getCollisionShape(level, feet).isEmpty()
                                || !head.getCollisionShape(level, feet.above()).isEmpty()
                                || !body.getFluidState().isEmpty() || !head.getFluidState().isEmpty()
                                || !below.isFaceSturdy(level, feet.below(), Direction.UP)
                                || below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.CAMPFIRE)
                                || below.is(Blocks.SOUL_CAMPFIRE) || below.is(Blocks.CACTUS)
                                || below.is(Blocks.POWDER_SNOW) || body.is(Blocks.FIRE)
                                || body.is(Blocks.SOUL_FIRE) || body.is(Blocks.SWEET_BERRY_BUSH)
                                || body.is(Blocks.WITHER_ROSE)) continue;
                        return feet;
                    }
                }
        return null;
    }
}
