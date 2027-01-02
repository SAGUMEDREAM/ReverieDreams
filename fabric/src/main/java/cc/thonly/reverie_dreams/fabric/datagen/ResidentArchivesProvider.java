package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCodecProvider;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentArchive;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentArchives;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;

import java.util.List;

/** Sourced summaries and explicit identity limits; host locations are project design. */
public final class ResidentArchivesProvider extends AbstractCodecProvider<List<ResidentArchive>> {
    public ResidentArchivesProvider(FabricPackOutput output) {
        super(output, PackOutput.Target.DATA_PACK, "character_archives", ReverieDreams.id("default"), ResidentArchives.CODEC);
    }

    @Override public String getName() { return "Sourced character archives"; }

    @Override protected List<ResidentArchive> createData() {
        return List.of(
                entry(NPCRoleTypes.YOUKI, NPCRoleTypes.YOUMU, "netherworld/hakugyokurou",
                        "魂魄妖忌", "人物记录 · 去向未明",
                        "妖忌是妖梦的前任师长，去向未明；存在相关作者答复",
                        "去向未明，不能把失踪当死亡；本页不推定其现居地。",
                        "https://thwiki.cc/%E9%AD%82%E9%AD%84%E5%A6%96%E5%BF%8C", "908897"),
                entry(NPCRoleTypes.LAYLA_PRISMRIVER, NPCRoleTypes.LUNASA_PRISMRIVER, "ghost_mansion",
                        "蕾拉·普莉兹姆利巴", "人物历史档案",
                        "原来的普莉兹姆利巴四姐妹与现存三名骚灵不同，蕾拉已不在世",
                        "蕾拉与现存的三名骚灵并非同一身份，不将她视为第四名现存骚灵。",
                        "https://thwiki.cc/%E8%95%BE%E6%8B%89%C2%B7%E6%99%AE%E8%8E%89%E5%85%B9%E5%A7%86%E5%88%A9%E5%B7%B4", "909302"),
                entry(NPCRoleTypes.FORTUNE_TELLER, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "易者", "人物历史档案",
                        "铃奈庵中的易者被灵梦消灭，通称来自职业",
                        "记录对应已结束的旧案，不代表现存的占卜摊主。",
                        "https://thwiki.cc/%E7%A2%8E%E7%89%87%E8%A7%92%E8%89%B2%E5%88%97%E8%A1%A8#%E6%98%93%E8%80%85", "937844"),
                entry(NPCRoleTypes.HIJIRI_MYOUREN, NPCRoleTypes.HIJIRI_BYAKUREN, "myouren_temple",
                        "圣命莲", "人物历史档案",
                        "命莲是白莲的弟弟，早于白莲去世。",
                        "命莲寺的名称不意味着命莲本人仍常住于此。",
                        "https://thwiki.cc/%E7%A2%8E%E7%89%87%E8%A7%92%E8%89%B2%E5%88%97%E8%A1%A8#%E5%91%BD%E8%8E%B2", "937844"),
                entry(NPCRoleTypes.HATA_NO_KAWAKATSU, NPCRoleTypes.HATA_NO_KOKORO, "human_village_gentouza",
                        "秦河胜", "人物历史档案",
                        "猿乐之祖，秦心的面具前身相关历史人物",
                        "秦河胜与秦心为不同人物；面具传承不等同人物身份延续。",
                        "https://thwiki.cc/%E7%A2%8E%E7%89%87%E8%A7%92%E8%89%B2%E5%88%97%E8%A1%A8#%E7%A7%A6%E6%B2%B3%E8%83%9C", "937844"),
                entry(NPCRoleTypes.SATSUKI_RIN, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "冴月麟", "参考图录 · 通称或画题",
                        "红魔乡程序残留的未实装自机，没有确认的官方造型",
                        "官方造型未确认；爱好者形象不能作为原作立绘依据。",
                        "https://thwiki.cc/%E5%86%B4%E6%9C%88%E9%BA%9F", "976162"),
                entry(NPCRoleTypes.JACKET_GIRL, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "夹克子", "参考图录 · 通称或画题",
                        "蓬莱人形封面/制品版碟面少女的爱好者通称，属于印象图",
                        "夹克子是爱好者通称；封面故事人物与画中少女的对应关系未定。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E4%BA%BA%E5%BD%A2#%E5%B0%81%E9%9D%A2%E8%A7%92%E8%89%B2", "960601"),
                entry(NPCRoleTypes.LABEL_GIRL, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "标签子", "参考图录 · 通称或画题",
                        "标签子对应蓬莱人形C62碟面少女的通称Label子，缺正式姓名。",
                        "标签子为通称；与夹克子的关系尚未确定，不据此断定是同一人或姊妹。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E4%BA%BA%E5%BD%A2#%E5%B0%81%E9%9D%A2%E8%A7%92%E8%89%B2", "960601"),
                entry(NPCRoleTypes.GO_GIRL, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "围棋少女", "参考图录 · 通称或画题",
                        "绘描的幻视板中下围棋少女，称呼来自画面，没有正式人物传记",
                        "通称来自画面题材，不能据此确定种族、能力或居所。",
                        "https://thwiki.cc/%E7%BB%98%E6%8F%8F%E7%9A%84%E5%B9%BB%E8%A7%86%E6%9D%BF#%E7%BB%98%E7%94%BB%E5%86%85%E5%AE%B9", "958645"),
                entry(NPCRoleTypes.HERMIT_GIRL, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "仙人少女", "参考图录 · 通称或画题",
                        "同一绘画中因背景像仙山而被称为仙人少女，仙人身份属推测",
                        "仙人身份源自画面推测；未确认与华扇或何仙姑等人物的关系。",
                        "https://thwiki.cc/%E7%BB%98%E6%8F%8F%E7%9A%84%E5%B9%BB%E8%A7%86%E6%9D%BF#%E7%BB%98%E7%94%BB%E5%86%85%E5%AE%B9", "958645"),
                entry(NPCRoleTypes.BEERKO, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "啤酒子", "参考图录 · 通称或画题",
                        "秋叶原啤酒节ZUN绘制的角色形象，啤酒子并非正式名称",
                        "啤酒子并非正式名称；活动形象不自动属于幻想乡居民。",
                        "https://thwiki.cc/%E7%A7%8B%E5%8F%B6%E5%8E%9F%E5%95%A4%E9%85%92%E8%8A%82#%E5%95%A4%E9%85%92%E5%AD%90", "959936"),
                entry(NPCRoleTypes.FUTURE_MIKO, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "未来世纪的金发巫女", "参考图录 · 通称或画题",
                        "蓬莱少女绘中的画题未来世纪的金发巫女",
                        "画题不证明人物来自科学世纪，也不代表灵梦的未来身份。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E5%B9%BB%E6%83%B3/ZUN%E6%9C%AC%E4%BA%BA%E7%9A%84%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E7%9A%84%E9%A1%B5%E9%9D%A2#%3D-10", "971775"),
                entry(NPCRoleTypes.SWEEPING_MAID, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "扫除的女仆", "参考图录 · 通称或画题",
                        "蓬莱少女绘中的画题扫除的女仆，背景年代未定",
                        "人物所属年代与雇主未定，不能据此认定为红魔馆成员或咲夜。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E5%B9%BB%E6%83%B3/ZUN%E6%9C%AC%E4%BA%BA%E7%9A%84%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E7%9A%84%E9%A1%B5%E9%9D%A2#%3D-7", "971775"),
                entry(NPCRoleTypes.MOONLIGHT_REVIVAL, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "月光的反魂", "参考图录 · 通称或画题",
                        "蓬莱少女绘画题月光的反魂，不是已确认人物本名",
                        "反魂二字不足以确定人物生死、种族、能力或与幽幽子的关系。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E5%B9%BB%E6%83%B3/ZUN%E6%9C%AC%E4%BA%BA%E7%9A%84%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E7%9A%84%E9%A1%B5%E9%9D%A2#%3D-13", "971775"),
                entry(NPCRoleTypes.SHINTO_FANTASY, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "神道国幻想", "参考图录 · 通称或画题",
                        "蓬莱少女绘画题神道国幻想，原作者描述过神秘金发巫女题材",
                        "画题并非已确认的神社或神职；外貌相似不等同于魔理沙。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E5%B9%BB%E6%83%B3/ZUN%E6%9C%AC%E4%BA%BA%E7%9A%84%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E7%9A%84%E9%A1%B5%E9%9D%A2#%3D-19", "971775"),
                entry(NPCRoleTypes.HAKUSAN_ASCETIC, NPCRoleTypes.MOTOORI_KOSUZU, "human_village_suzunaan",
                        "白山修验", "参考图录 · 通称或画题",
                        "蓬莱少女绘画题白山修验，涉及修行巫女题材",
                        "画题不证明人物是真实白山神明或已确认仙人，其身份与所属未定。",
                        "https://thwiki.cc/%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E5%B9%BB%E6%83%B3/ZUN%E6%9C%AC%E4%BA%BA%E7%9A%84%E8%93%AC%E8%8E%B1%E5%B0%91%E5%A5%B3%E7%BB%98%E7%9A%84%E9%A1%B5%E9%9D%A2#%3D-16", "971775")
        );
    }

    private static ResidentArchive entry(NPCRoleType subject, NPCRoleType host, String anchor,
                                         String title, String kind, String facts, String caution,
                                         String source, String revision) {
        return new ResidentArchive(key(subject), key(host), ReverieDreams.id(anchor), title, kind,
                facts, caution, source, revision);
    }

    private static ResourceKey<NPCRoleType> key(NPCRoleType role) {
        return ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, role.identify());
    }
}
