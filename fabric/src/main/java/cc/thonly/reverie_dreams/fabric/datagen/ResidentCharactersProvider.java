package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentCharacter;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentCharacters;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Character placement in existing authored buildings; no quest definitions. */
public final class ResidentCharactersProvider extends AbstractCodecProvider<Map<Identifier, ResidentCharacter>> {
    public ResidentCharactersProvider(FabricPackOutput output) {
        super(output, PackOutput.Target.DATA_PACK, "gensokyo_characters", ReverieDreams.id("default"), ResidentCharacters.CODEC);
    }

    @Override protected Map<Identifier, ResidentCharacter> createData() {
        var entries = new LinkedHashMap<Identifier, ResidentCharacter>();
        add(entries, NPCRoleTypes.REIMU, "hakurei_shrine", 16, 1, 26, 2);
        // 《茨歌仙》里华扇常来找灵梦，神社是会面地点。
        add(entries, NPCRoleTypes.IBARAKI_KASEN, "hakurei_shrine", 21, 1, 26, 1);
        add(entries, NPCRoleTypes.KOMANO_AUNN, "hakurei_shrine", 26, 1, 24, 1);
        add(entries, NPCRoleTypes.MARISA, "kirisame_residence", 4, 1, 39, 2);
        add(entries, NPCRoleTypes.ALICE, "margatroid_residence", 44, 9, 17, 2);
        add(entries, NPCRoleTypes.CIRNO, "cirno_house", 15, 1, 3, 1);
        // 《红魔乡》二面雾之湖。借用临湖的屋外雪地定位。
        add(entries, NPCRoleTypes.DAIYOUSEI, "cirno_house", 8, 1, 5, 1);
        add(entries, NPCRoleTypes.KAMISHIRASAWA_KEINE, "human_village_terakoya", 25, 5, 32, 1);
        add(entries, NPCRoleTypes.MEIRIN, "scarlet_devil_mansion", 215, 52, 98, 2);
        add(entries, NPCRoleTypes.PATCHOULI, "scarlet_devil_mansion", 96, 1, 98, 2);
        add(entries, NPCRoleTypes.KOAKUMA, "scarlet_devil_mansion", 98, 1, 91, 1);
        add(entries, NPCRoleTypes.SAKUYA, "scarlet_devil_mansion", 100, 52, 121, 2);
        add(entries, NPCRoleTypes.REMILIA, "scarlet_devil_mansion", 67, 87, 151, 3);
        add(entries, NPCRoleTypes.FLANDRE, "scarlet_devil_mansion", 144, 4, 128, 2);
        add(entries, NPCRoleTypes.KOCHIYA_SANAE, "moriya_shrine", 11, 1, 15, 2);
        add(entries, NPCRoleTypes.YASAKA_KANAKO, "moriya_shrine", 46, 3, 15, 1);
        add(entries, NPCRoleTypes.MORIYA_SUWAKO, "moriya_shrine", 35, 3, 20, 1);
        // Use the seed's actual newspaper office and tavern. Sannyo visits her mountain clientele here.
        add(entries, NPCRoleTypes.AYA, "tengu_press_1", 17, 8, 10, 1);
        // Hatate runs an independent paper. Her desk is upstairs in the photography studio.
        add(entries, NPCRoleTypes.HIMEKAIDOU_HATATE, "tengu_studio_1", 5, 11, 9, 1);
        add(entries, NPCRoleTypes.KOMAKUSA_SANNYO, "tengu_tavern_1", 15, 8, 13, 1);
        add(entries, NPCRoleTypes.INUBASHIRI_MOMIZI, "tengu_gate", 6, 1, 2, 1, 1, 0);
        add(entries, NPCRoleTypes.IIZUNAMARU_MEGUMU, "tengu_hall", 21, 20, 36, 1, 1, 0);
        add(entries, NPCRoleTypes.KUDAMAKI_TSUKASA, "tengu_hall", 15, 19, 23, 1);
        add(entries, NPCRoleTypes.ETERNITY_LARVA, "eternity_larva_cave", 11, 1, 15, 1);
        // Beside the maple and on the field margin, clear of the crops.
        add(entries, NPCRoleTypes.AKI_SHIZUHA, "aki_sisters_residence", 25, 1, 12, 1);
        add(entries, NPCRoleTypes.AKI_MINORIKO, "aki_sisters_residence", 42, 1, 20, 1, 0, 1);
        // Both stations are local to the authored house, clear of shoji and veranda posts.
        add(entries, NPCRoleTypes.YOUMU, RDBuiltinLevels.NETHERWORLD,
                ReverieDreams.id("netherworld/hakugyokurou"), new BlockPos(116, 6, 90), 2,
                Optional.of(new BlockPos(0, 0, 2)));
        add(entries, NPCRoleTypes.YUYUKO, RDBuiltinLevels.NETHERWORLD,
                ReverieDreams.id("netherworld/hakugyokurou"), new BlockPos(94, 6, 72), 2,
                Optional.of(new BlockPos(2, 0, 0)));
        // Unique lots in the Lunar Capital plan. The offsets are local to each building.
        add(entries, NPCRoleTypes.WATATSUKI_TOYOHIME, RDBuiltinLevels.THE_MOON,
                ReverieDreams.id("lunar_capital/watatsuki/residence"), new BlockPos(39, 5, 15), 1, Optional.empty());
        // 《儚月抄》中由绵月姐妹收留的月兔，与永远亭的铃仙分开。
        add(entries, NPCRoleTypes.REISEN_II, RDBuiltinLevels.THE_MOON,
                ReverieDreams.id("lunar_capital/watatsuki/residence"), new BlockPos(34, 5, 18), 1, Optional.empty());
        // By the flank of the two rows of trainees, out of the shooting lanes.
        add(entries, NPCRoleTypes.WATATSUKI_YORIHIME, RDBuiltinLevels.THE_MOON,
                ReverieDreams.id("lunar_capital/watatsuki/drill_yard"), new BlockPos(12, 1, 13), 1, Optional.empty());
        add(entries, NPCRoleTypes.KISIN_SAGUME, RDBuiltinLevels.THE_MOON,
                ReverieDreams.id("lunar_capital/houses/one_wing"), new BlockPos(47, 3, 10), 1, Optional.empty());
        add(entries, NPCRoleTypes.HOURAISAN_KAGUYA, "house_of_eternity", 32, 8, 30, 1);
        add(entries, NPCRoleTypes.ERIN, "house_of_eternity", 56, 2, 31, 1);
        add(entries, NPCRoleTypes.REISEN, "house_of_eternity", 50, 2, 39, 1);
        add(entries, NPCRoleTypes.INABA_TEWI, "house_of_eternity", 40, 2, 53, 2);
        add(entries, NPCRoleTypes.HIJIRI_BYAKUREN, "myouren_temple", 165, 6, 127, 2);
        add(entries, NPCRoleTypes.KASODANI_KYOUKO, "myouren_temple", 128, 6, 132, 1);
        add(entries, NPCRoleTypes.TORAMARU_SHOU, "myouren_temple", 142, 6, 94, 1);
        add(entries, NPCRoleTypes.ICHIRIN_UNZAN, "myouren_temple", 127, 6, 117, 1);
        add(entries, NPCRoleTypes.MIZUHASHI_MURASA, "myouren_temple", 177, 6, 120, 1);
        // Temple errand encounter; Nazrin's hut remains associated with Muenzuka.
        add(entries, NPCRoleTypes.NAZRIN, "myouren_temple", 228, 1, 26, 3);
        add(entries, NPCRoleTypes.HOUJUU_NUE, "myouren_temple", 27, 1, 30, 3);
        add(entries, NPCRoleTypes.HUTATSUIWA_MAMIZOU, "myouren_temple", 30, 1, 219, 3);
        add(entries, NPCRoleTypes.TOYOSATOMIMI_NO_MIKO, "shinreibyou", 65, 9, 100, 1);
        add(entries, NPCRoleTypes.MONONOBE_NO_FUTO, "shinreibyou", 44, 9, 80, 1);
        add(entries, NPCRoleTypes.SOGA_NO_TOZIKO, "shinreibyou", 86, 9, 80, 1);
        add(entries, NPCRoleTypes.KAKU_SEIGA, "shinreibyou", 35, 8, 50, 2);
        // Yoshika guards the mausoleum approach for Seiga; she is not temple clergy.
        add(entries, NPCRoleTypes.MIYAKO_YOSHIKA, "dream_palace_mausoleum", 52, 13, 4, 1);
        add(entries, NPCRoleTypes.SUKUNA_SHINMYOUMARU, "shining_needle_castle", 218, 113, 164, 1, 0, 1);
        add(entries, NPCRoleTypes.KOMEIJI_SATORI, "chireiden", 90, 1, 44, 3);
        add(entries, NPCRoleTypes.KOMEIJI_KOISHI, "chireiden", 36, 1, 23, 3);
        add(entries, NPCRoleTypes.KAENBYOU_RIN, "chireiden", 156, 1, 64, 3);
        add(entries, NPCRoleTypes.REIUJI_UTSUH, "nuclear_fusion_furnace", 39, 23, 16, 1);
        // A visitor on the public teahouse approach, not a new shop proprietor.
        add(entries, NPCRoleTypes.HOSHIGUMA_YUGI, "old_capital_house_6", 15, 1, 1, 1, 1, 0);
        add(entries, NPCRoleTypes.MYSTIA_LORELEI, "human_village_mystia_restaurant", 4, 1, 7, 2, 0, 2);
        add(entries, NPCRoleTypes.WRIGGLE_NIGHTBUG, "human_village_mystia_restaurant", 7, 1, 16, 2, 0, 2);
        add(entries, NPCRoleTypes.RUMIA, "human_village_mystia_restaurant", 11, 1, 16, 2, 0, 2);
        // 《文花帖》里的猫群。橙在南廊活动，给西侧入口和庭院台阶留出通路。
        add(entries, NPCRoleTypes.CHEN, "lost_house", 49, 6, 18, 2, 2, 0);
        // 《求闻史纪》中蓝与紫同住。这里是蓝来访时的茶间会面点。
        add(entries, NPCRoleTypes.RAN, "lost_house", 49, 6, 15, 1);
        // A flower-shop visit, not a claim that Yuuka owns the shop or lives here.
        add(entries, NPCRoleTypes.KAZAMI_YUKA, "human_village_yuuka_florist", 16, 2, 9, 1, 1, 1);
        add(entries, NPCRoleTypes.SEIRAN, "human_village_seiran_ringo", 12, 1, 2, 1, 1, 1);
        add(entries, NPCRoleTypes.RINGO, "human_village_seiran_ringo", 10, 1, 22, 1, 1, 1);
        add(entries, NPCRoleTypes.SEKIBANKI, "human_village_curio_shop", 15, 1, 11, 2, 0, 2);
        add(entries, NPCRoleTypes.OKUNODA_MIYOI, "human_village_geidontei", 17, 1, 7, 1, 1, 1);
        add(entries, NPCRoleTypes.SUIKA, "human_village_geidontei", 6, 1, 1, 1, 1, 1);
        add(entries, NPCRoleTypes.SUNNY, "three_fairies_new_house", 59, 56, 68, 2, 2, 0);
        add(entries, NPCRoleTypes.LUNAR, "three_fairies_new_house", 57, 56, 65, 2, 0, 2);
        add(entries, NPCRoleTypes.STAR, "three_fairies_new_house", 60, 56, 65, 2, 0, 2);
        add(entries, NPCRoleTypes.TATARA_KOGASA, "human_village_kogasa_smithy", 4, 1, 6, 1, 1, 1);
        add(entries, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan", 9, 1, 10, 1, 1, 1);
        add(entries, NPCRoleTypes.HIEDA_NO_AKYUU, "human_village_hieda", 26, 2, 28, 1, 1, 1);
        add(entries, NPCRoleTypes.MORICHIKA_RINNOSUKE, "kourindou", 33, 2, 17, 1, 1, 1);
        return entries;
    }

    private static void add(Map<Identifier, ResidentCharacter> entries, NPCRoleType role, String anchor,
                            int x, int y, int z, int radius) {
        add(entries, role, RDBuiltinLevels.GENSOKYO, ReverieDreams.id(anchor), new BlockPos(x, y, z), radius, Optional.empty());
    }

    private static void add(Map<Identifier, ResidentCharacter> entries, NPCRoleType role, String anchor,
                            int x, int y, int z, int radius, int extentX, int extentZ) {
        add(entries, role, RDBuiltinLevels.GENSOKYO, ReverieDreams.id(anchor), new BlockPos(x, y, z), radius,
                Optional.of(new BlockPos(extentX, 0, extentZ)));
    }

    private static void add(Map<Identifier, ResidentCharacter> entries, NPCRoleType role, ResourceKey<Level> dimension,
                            Identifier anchor, BlockPos offset, int radius, Optional<BlockPos> extents) {
        Identifier id = role.getId().withPrefix("character/");
        var value = new ResidentCharacter(ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, role.getId()),
                anchor, offset, radius, 0, extents, "", dimension);
        if (entries.putIfAbsent(id, value) != null) throw new IllegalArgumentException("Duplicate character " + id);
    }

    @Override public String getName() { return "Gensokyo character stations"; }
}
