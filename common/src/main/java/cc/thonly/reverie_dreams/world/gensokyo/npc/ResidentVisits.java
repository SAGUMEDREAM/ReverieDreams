package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;
import java.util.Map;

/** Authored encounter hours, not a change of residence or a second copy of a character. */
final class ResidentVisits {
    enum Hours {
        CONCERT, FLOWER_SHOP, SHIP, FEAST, FLOWERS, MOON_MARKET;

        boolean active(long clock, boolean fullMoon, boolean raining) {
            int time = Math.floorMod(clock, 24000);
            long day = Math.floorDiv(clock, 24000);
            return switch (this) {
                case CONCERT -> time >= 14000 && time < 21000;
                case FLOWER_SHOP -> Math.floorMod(day, 4) == 1 && time >= 3000 && time < 9000;
                case SHIP -> time >= 2000 && time < 11000;
                case FEAST -> time >= 13000 && time < 23000;
                // The project has no season calendar. This is a fair-weather outing, not simulated summer.
                case FLOWERS -> !raining && time >= 2000 && time < 10000;
                case MOON_MARKET -> fullMoon && time >= 13000 && time < 23000;
            };
        }
    }

    record Visit(Identifier character, Identifier anchor, BlockPos offset, Hours hours) {}

    private static Visit visit(String character, String anchor, int x, int y, int z, Hours hours) {
        return new Visit(ReverieDreams.id("character/" + character), ReverieDreams.id(anchor), new BlockPos(x, y, z), hours);
    }

    private static final List<Visit> VISITS = List.of(
            visit("lunasa_prismriver", "sunflower_stage", 10, 3, 10, Hours.CONCERT),
            visit("merlin_prismriver", "sunflower_stage", 14, 3, 10, Hours.CONCERT),
            visit("lyrica_prismriver", "sunflower_stage", 18, 3, 10, Hours.CONCERT),
            visit("kazami_yuka", "human_village_yuuka_florist", 16, 2, 9, Hours.FLOWER_SHOP),
            visit("mizuhashi_murasa", "palanquin_ship", 16, 11, 25, Hours.SHIP),
            visit("hutatsuiwa_mamizou", "tanuki_feast", 16, 1, 13, Hours.FEAST),
            visit("eternity_larva", "sunflower_stage", 6, 3, 9, Hours.FLOWERS),
            visit("iizunamaru_megumu", "lunar_rainbow_market", 42, 14, 48, Hours.MOON_MARKET),
            visit("kudamaki_tsukasa", "lunar_rainbow_market", 54, 14, 48, Hours.MOON_MARKET)
    );

    private ResidentVisits() {}

    static List<Visit> all() { return VISITS; }

    static void update(ServerLevel level, Map<Identifier, GensokyoMapData.Anchor> anchors) {
        var generator = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
        for (var visit : VISITS) {
            var character = ResidentCharacters.get(visit.character());
            var anchor = anchors.get(visit.anchor());
            BlockPos destination = null;
            if (character != null && ResidentCharacters.belongsTo(level, character)
                    && !ResidentStation.disabled(level, visit.character()) && anchor != null && anchor.scale() == 1) {
                var feet = StructureTemplate.transform(visit.offset(), Mirror.valueOf(anchor.mirror()),
                        Rotation.valueOf(anchor.rotation()), BlockPos.ZERO).offset(anchor.pos());
                // No chunk requests, including when a schedule changes or a new building is absent in an old save.
                if (ResidentCharacters.loaded(level, feet, character.walkRadius() + 1)) {
                    boolean fullMoon = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, feet) == MoonPhase.FULL_MOON;
                    var buildings = generator.prepareAuthoredStructures(level).getNow(null);
                    if (visit.hours().active(level.getOverworldClockTime(), fullMoon, level.isRaining())
                            && buildings != null && buildings.readyForAdventure(feet, false) && ResidentCharacters.safe(level, feet))
                        destination = feet;
                }
            }
            ResidentStation.visit(level, visit.character(), destination);
        }
    }
}
