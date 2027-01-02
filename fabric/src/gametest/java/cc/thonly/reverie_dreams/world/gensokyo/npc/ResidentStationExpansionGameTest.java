package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.world.gensokyo.AsanagiMeetings;
import cc.thonly.reverie_dreams.world.gensokyo.AsanagiTerrainFixture;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoResidentSites;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.heaven.HeavenStationTerrainFixture;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.gen.ResidentSiteTerrainFixture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ResidentStationExpansionGameTest {
    private static final List<String> ROLES = List.of("kisume", "kurodani_yamame", "mizuhashi_parsee",
            "toutetsu_yuuma", "tenkajin_chiyari", "unzan", "tsukumo_benben", "tsukumo_yatsuhashi",
            "hata_no_kokoro", "tokiko", "anxious_villager",
            "huziwara_no_mokou", "imaizumi_kagerou", "kagiyama_hina", "yamashiro_takane", "medicine_melancholy", "sakata_nemuno", "yatadera_narumi", "shikieiki_yamaxanadu", "onozuka_komachi", "ebisu_eika", "ushizaki_urumi", "goutokuzi_mike", "himemushi_momoyo", "son_biten", "mitsugashira_enoko", "chirizuka_ubame", "houju_chimi", "niwatari_kutaka", "yomotsu_hisami", "tamatsukuri_misumaru", "yakumo_yukai", "clownpiece", "usami_sumireko", "miyadeguchi_mizuchi", "yorigami_shion", "yorigami_joon", "tenshi", "nagae_iku");

    @GameTest(padding = 96, maxTicks = 400)
    public void actualScenerySupportsWorldResidentsWithoutCompanionStateOrDuplicateIdentity(GameTestHelper h) {
        verifyScenes(h, ROLES);
    }

    public void verifyAsanagiAndExistingScenes(GameTestHelper h) {
        var roles = new ArrayList<>(ROLES);
        roles.addAll(List.of("michigami_nareko", "yuiman_asama", "iwanaga_ariya", "watari_nina"));
        verifyScenes(h, roles);
    }

    public void verifyAllMeetingScenes(GameTestHelper h) {
        var roles = new ArrayList<>(ROLES);
        roles.addAll(List.of("michigami_nareko", "yuiman_asama", "iwanaga_ariya", "watari_nina",
                "letty_whiterock", "lily_white", "kijin_seijia", "hecatia_lapislazuli", "bairin_fairy"));
        verifyScenes(h, roles);
    }

    private static void verifyScenes(GameTestHelper h, List<String> roles) {
        var level = h.getLevel();
        var homes = new LinkedHashMap<Identifier, BlockPos>();
        for (int i = 0; i < roles.size(); i++) {
            var id = Identifier.parse("reverie_dreams:character/" + roles.get(i));
            var character = ResidentCharacters.get(id);
            h.assertTrue(character != null, "generated station loaded for " + id);
            var home = h.absolutePos(new BlockPos(3 + i % 4 * 8, 5, 3 + i / 4 * 8));
            level.getChunk(home.getX() >> 4, home.getZ() >> 4);
            level.setChunkForced(home.getX() >> 4, home.getZ() >> 4, true);
            var stencil = new HashMap<BlockPos, BlockState>();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -3; y <= 4; y++)
                stencil.put(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
            if (roles.get(i).equals("kijin_seijia")) {
                stencil.putAll(AsanagiTerrainFixture.around("seija"));
            } else if (AsanagiMeetings.ANCHOR.equals(character.anchor())) {
                String fixture = switch (roles.get(i)) {
                    case "michigami_nareko" -> "nareko";
                    case "yuiman_asama" -> "yuiman";
                    case "iwanaga_ariya" -> "ariya";
                    case "watari_nina" -> "nina";
                    default -> throw new IllegalArgumentException("Missing Asanagi clip " + id);
                };
                stencil.putAll(AsanagiTerrainFixture.around(fixture));
            } else if (GensokyoResidentSites.surface(character.anchor()).isPresent()) {
                stencil.putAll(ResidentSiteTerrainFixture.surfaceAround(character.anchor(), level.getBiome(home)));
            } else if (character.dimension().equals(RDBuiltinLevels.HEAVEN)) {
                stencil.putAll(HeavenStationTerrainFixture.around(level, character.anchor(), character.offset()));
            } else if (character.anchor().getPath().startsWith("old_hell/")) {
                stencil.putAll(ResidentSiteTerrainFixture.around(character.anchor(), character.offset()));
            } else {
                var template = level.getStructureManager().get(character.anchor().withPrefix("gensokyo/")).orElseThrow();
                for (var info : ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks()) {
                    var relative = info.pos().subtract(character.offset());
                    if (Math.abs(relative.getX()) <= 2 && Math.abs(relative.getZ()) <= 2
                            && relative.getY() >= -3 && relative.getY() <= 4) stencil.put(relative, info.state());
                }
            }
            final var center = home;
            stencil.forEach((relative, state) -> level.setBlock(center.offset(relative), state,
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
            if (GensokyoResidentSites.surface(character.anchor()).isPresent()) {
                for (int rise : new int[]{0, -1, 1, -2}) if (ResidentCharacters.safe(level, center.above(rise))) {
                    home = center.above(rise);
                    break;
                }
            }
            h.assertTrue(ResidentCharacters.safe(level, home), "real terrain/template support and collision for " + id
                    + "; support=" + level.getBlockState(home.below()) + "; feet=" + level.getBlockState(home)
                    + "; head=" + level.getBlockState(home.above()));
            homes.put(id, home);
        }
        var probe = h.absolutePos(new BlockPos(43, 5, 3));
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            level.getChunk((probe.getX() >> 4) + x, (probe.getZ() >> 4) + z);
            level.setChunkForced((probe.getX() >> 4) + x, (probe.getZ() >> 4) + z, true);
        }
        h.runAfterDelay(5, () -> {
            var residents = new ArrayList<ResidentEntity>();
            for (var entry : homes.entrySet()) {
                var id = entry.getKey(); var home = entry.getValue(); var character = ResidentCharacters.get(id);
                var origin = home.subtract(character.offset());
                // Rejected scenes must never leave a saved station behind.
                var floor = level.getBlockState(home.below());
                level.setBlock(home.below(), Blocks.AIR.defaultBlockState(), 2);
                ResidentCharacters.install(level, id, character, origin, Mirror.NONE, Rotation.NONE);
                h.assertTrue(ResidentStation.site(level, id) == null, "no unsupported station " + id);
                level.setBlock(home.below(), floor, 2);
                var feet = level.getBlockState(home);
                level.setBlock(home, Blocks.WATER.defaultBlockState(), 2);
                ResidentCharacters.install(level, id, character, origin, Mirror.NONE, Rotation.NONE);
                h.assertTrue(ResidentStation.site(level, id) == null, "no water station " + id);
                level.setBlock(home, feet, 2);
                ResidentCharacters.install(level, id, character, origin, Mirror.NONE, Rotation.NONE);
                h.assertTrue(home.equals(ResidentStation.site(level, id)), "install accepted safe loaded scenery " + id);
                var npc = new ResidentEntity(RDEntityTypes.GENSOKYO_NPC.get(), level);
                npc.bindCharacter(ResidentStation.instanceId(level, id), id, character);
                npc.setPos(Vec3.atBottomCenterOf(home));
                h.assertTrue(level.addFreshEntity(npc), "world actor added " + id);
                residents.add(npc);
                h.assertTrue(npc.isCharacter() && !((Object) npc instanceof NPCSimpleEntity), "world NPC, not companion " + id);
                h.assertTrue(npc.characterSkin().equals(character.role().getSkinType()), "registered skin preserved " + id);
                ResidentCharacters.install(level, id, character, origin, Mirror.NONE, Rotation.NONE);
                h.assertTrue(level.getEntity(ResidentStation.instanceId(level, id)) == npc, "reinstall keeps one actor " + id);
            }
            for (var npc : residents) {
                var id = npc.stationId(); var home = homes.get(id); var character = ResidentCharacters.get(id);
                h.assertTrue(ResidentCharacters.contains(level, character, home, home)
                        && !ResidentCharacters.contains(level, character, home, home.east(3)),
                        "authored walking extent is bounded " + id);
                // These translated fixtures belong to the GameTest overworld, not Gensokyo.
                h.assertFalse(ResidentCharacters.belongsTo(level, character), "fixture cannot change dimension identity " + id);
                npc.tick();
                h.assertTrue(npc.isRemoved(), "world actors cannot persist in the wrong dimension " + id);
            }
            checkSurfaceSearch(h);
            h.succeed();
        });
    }
    private static void checkSurfaceSearch(GameTestHelper h) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(43, 5, 3));
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            var feet = center.offset(x, 0, z);
            level.setBlock(feet.below(), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(feet, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(feet.above(), Blocks.AIR.defaultBlockState(), 2);
        }
        level.setBlock(center, Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(center.above(), Blocks.STONE.defaultBlockState(), 2);
        short[] heights = new short[49];
        Arrays.fill(heights, (short) (center.getY() - 1));
        var map = new GensokyoMapData(1, 75, GensokyoChunkGenerator.DEFAULT_MAP, 7, 7,
                center.getX() - 3, center.getZ() - 3, -64, 384, -63, 3, 0,
                new GensokyoMapData.Spawn(center, 0, 0), List.of(), List.of(Blocks.STONE.defaultBlockState()),
                heights, new byte[49], new short[49], List.of(), Map.of());
        var site = new GensokyoResidentSites.SurfaceSite(center.getX(), center.getZ(), 2);
        var id = Identifier.parse("reverie_dreams:character/huziwara_no_mokou");
        var selected = ResidentCharacters.surfaceHome(level, map, site, id).orElseThrow();
        h.assertTrue(selected.getX() != center.getX() || selected.getZ() != center.getZ(),
                "a two-high blocker requires a neighbouring column without scene edits");
        ResidentStation.installCharacter(level, id, selected);
        level.setBlock(center, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(center.above(), Blocks.AIR.defaultBlockState(), 2);
        var npc = new ResidentEntity(RDEntityTypes.GENSOKYO_NPC.get(), level);
        npc.bindCharacter(ResidentStation.instanceId(level, id), id, ResidentCharacters.get(id));
        npc.setPos(Vec3.atBottomCenterOf(selected));
        h.assertTrue(level.addFreshEntity(npc), "probe resident added");
        h.assertTrue(selected.equals(ResidentCharacters.surfaceHome(level, map, site, id).orElseThrow()),
                "a usable saved site remains stable when the preferred cell clears, ignoring its own actor");
        npc.discard();
        var remote = new GensokyoResidentSites.SurfaceSite(center.getX() + 20000, center.getZ(), 2);
        h.assertTrue(level.getChunkSource().getChunkNow(remote.x() >> 4, remote.z() >> 4) == null, "remote fixture starts unloaded");
        h.assertTrue(ResidentCharacters.surfaceHome(level, map, remote, id).isEmpty(), "unloaded region remains pending");
        h.assertTrue(level.getChunkSource().getChunkNow(remote.x() >> 4, remote.z() >> 4) == null, "search never loads a distant chunk");
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
            level.setBlock(center.offset(x, 0, z), Blocks.WATER.defaultBlockState(), 2);
        h.assertTrue(ResidentCharacters.surfaceHome(level, map, site, id).isEmpty(), "flooded area is rejected");
        h.assertTrue(level.getBlockState(center).is(Blocks.WATER), "search never edits the scene");
        level.setBlock(center.above(3), Blocks.STONE.defaultBlockState(), 2);
        var elevated = ResidentCharacters.surfaceHome(level, map,
                new GensokyoResidentSites.SurfaceSite(center.getX(), center.getZ(), 0), id, 4, BlockPos.ZERO);
        h.assertTrue(elevated.orElseThrow().equals(center.above(4)), "configured vertical offset is honored");
    }

}
