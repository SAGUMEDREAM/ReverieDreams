package cc.thonly.reverie_dreams.registry.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** First official appearances, with the recurring protagonists and their variants grouped together. */
public final class TouhouCharacterCatalog {
    // https://touhou-project.news/titles/
    // https://omake.thwiki.cc/
    private static final Map<String, Entry> CHARACTERS = index(List.of(
            // TH01–02: recurrent protagonists and alternate looks.
            new Work(0xFF3D3D, "reimu cyan_reimu blue_reimu new_reimu marisa pc98_marisa kanmarisa marisa_hat"),
            // TH04: Lotus Land Story.
            new Work(0x26775E, "kazami_yuka yuuka"),
            // TH05: Mystic Square.
            new Work(0xDE91AB, "alice"),
            // TH06: Embodiment of Scarlet Devil.
            new Work(0xFF1414, "rumia cirno smart_cirno tan_cirno meirin meiling patchouli sakuya remilia flandre flan"),
            // TH07: Perfect Cherry Blossom.
            new Work(0xFF14EB, "letty_whiterock chen lily_white lunasa_prismriver merlin_prismriver lyrica_prismriver youmu yuyuko ran yakumo_yukai yukari"),
            // Ghostly Field Club.
            new Work(0x8848FE, "usami_renko renko maribel_hearn"),
            // TH08: Imperishable Night.
            new Work(0x5E00D1, "wriggle_nightbug mystia_lorelei mystia kamishirasawa_keine inaba_tewi tewi reisen erin eirin houraisan_kaguya kaguya huziwara_no_mokou mokou"),
            // TH07.5: Immaterial and Missing Power.
            new Work(0xFE9148, "suika melon"),
            // Eastern and Little Nature Deity.
            new Work(0xFFE45C, "sunny lunar star"),
            // Bohemian Archive in Japanese Red.
            new Work(0xC94652, "aya"),
            // TH09: Phantasmagoria of Flower View.
            new Work(0x00D15B, "medicine_melancholy onozuka_komachi shikieiki_yamaxanadu eiki"),
            // Silent Sinner in Blue.
            new Work(0xAFCAE6, "watatsuki_toyohime"),
            // TH10: Mountain of Faith.
            new Work(0x69D100, "kagiyama_hina kawasiro_nitori inubashiri_momizi momiji kochiuya_sanae sanae yasaka_kanako moriya_suwako suwako"),
            // TH10.5: Scarlet Weather Rhapsody.
            new Work(0x405FA5, "tenshi"),
            // TH11: Subterranean Animism.
            new Work(0x00A331, "kisume kurodani_yamame mizuhashi_parsee parsee hoshiguma_yugi komeiji_satori satori kaenbyou_rin reiuji_utsuh utsuho komeiji_koishi koishi white_komeiji_koishi"),
            // TH12: Undefined Fantastic Object.
            new Work(0x16FE63, "nazrin tatara_kogasa kogasa ichirin_unzan mizuhashi_murasa toramaru_shou shou hijiri_byakuren houjuu_nue nue"),
            // TH12.5, Wild and Horned Hermit.
            new Work(0x566978, "hatate"),
            new Work(0xBB6481, "kasen"),
            // TH13: Ten Desires.
            new Work(0xFFF9B3, "kasodani_kyouko miyako_yoshika kaku_seiga soga_no_toziko mononobe_no_futo toyosatomimi_no_miko hutatsuiwa_mamizou"),
            // Forbidden Scrollery, TH13.5.
            new Work(0x9B8767, "kosuzu"),
            new Work(0xF0B9CB, "kokoro"),
            // TH14: Double Dealing Character.
            new Work(0xFFC35C, "wakasagihime sekibanki imaizumi_kagerou tsukumo_benben tsukumo_yatsuhashi kijin_seijia seija sukuna_shinmyoumaru horikawa_raiko"),
            // TH15: Legacy of Lunatic Kingdom.
            new Work(0xD60000, "seiran ringo doremy_sweet kisin_sagume clownpiece junko hecatia_lapislazuli"),
            // TH16: Hidden Star in Four Seasons.
            new Work(0x66FF47, "eternity_larva sakata_nemuno komano_aunn yatadera_narumi nishida_satono teireida_mai matara_okina"),
            // TH15.5: Antinomy of Common Flowers.
            new Work(0xA5B6BB, "joon shion cherries_shion"),
            // TH17: Wily Beast and Weakest Creature.
            new Work(0xBD0000, "ebisu_eika ushizaki_urumi niwatari_kutaka kitcho_yachie joutougu_mayumi haniyasushin_keiki kurokoma_saki"),
            // TH18: Unconnected Marketeers.
            new Work(0xF1E635, "goutokuzi_mike yamashiro_takane komakusa_sannyo tamatsukuri_misumaru kudamaki_tsukasa iizunamaru_megumu tenkyu_chimata chimata mcky himemushi_momoyo"),
            // TH19: Unfinished Dream of All Living Ghost.
            new Work(0x6EAA6B, "son_biten mitsugashira_enoko tenkajin_chiyari yomotsu_hisami nippaku_zanmu"),
            // TH20: Fossilized Wonders.
            new Work(0xC5E7F3, "chirizuka_ubame houju_chimi michigami_nareko yuiman_asama iwanaga_ariya watari_nina")
    ));

    private TouhouCharacterCatalog() {
    }

    @Nullable
    public static Entry find(Identifier id) {
        return ReverieDreams.MOD_ID.equals(id.getNamespace()) ? CHARACTERS.get(id.getPath()) : null;
    }

    private static Map<String, Entry> index(List<Work> works) {
        Map<String, Entry> characters = new HashMap<>();
        for (Work work : works) {
            for (String path : work.characterPaths().split(" ")) {
                if (characters.putIfAbsent(path, new Entry(characters.size(), work.eggColor())) != null) {
                    throw new IllegalStateException("Character appears in multiple Touhou work groups: " + path);
                }
            }
        }
        return Map.copyOf(characters);
    }

    public record Entry(int rank, int eggColor) {
    }

    private record Work(int eggColor, String characterPaths) {
    }
}
