package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;

/** Simplified Chinese text for the built-in guidebook pages. */
public final class GuidebookLang {
    private GuidebookLang() {}

    public static void add(TranslationBuilder builder) {
        builder.add("book_page.reverie_dreams.root.title", "梦隐的幻想乡指南");
        builder.add("book_page.reverie_dreams.root.description", "把鼠标停在书签上看章名，点一下就能翻过去。读专题时，点金边书签回到本章。");
        builder.add("guidebook.reverie_dreams.read", "阅读：%s");
        builder.add("guidebook.reverie_dreams.chapter", "返回章节：%s");
        builder.add("guidebook.reverie_dreams.previous", "上一页：%s");
        builder.add("guidebook.reverie_dreams.next", "下一页：%s");
        builder.add("guidebook.reverie_dreams.contents", "返回总目录");
        builder.add("guidebook.reverie_dreams.map_source", "查看幻想乡地图原作介绍");
        builder.add("reverie_dreams.page/basic/getting_started.title", "① 第一天");
        builder.add("reverie_dreams.page/basic/getting_started.content", """
                §6把第一枚小玉装进口袋§r
                凑齐 18 个 Power、18 个 Point 和 4 枚弹幕核心，再添 4 份红色染料和一张弹幕形状图纸，就能照着第三章画一枚小玉。

                §6带块铜锭出门§r
                看见外界神社或废弃鸟居，找找旁边的境界石像。把铜锭供上，听见铃响就穿过鸟居。到了博丽神社，先认一认回程的石像。

                §6翻到想看的那一页§r
                鼠标停在书签上能看章名。点书签切章，读专题时点金边书签回到本章。左右箭头翻页，点「返回总目录」回到首页。
                手册落在家里了？输入 /touhou guidebook 就能读。要再做一本，把书放在工作台中央，周围摆满 8 个 Power。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/gensokyo_altar.title", "② 幻想乡祭坛");
        builder.add("reverie_dreams.page/basic/gensokyo_altar.content", """
                §6先定下正中那一格§r
                在工作台把绿宝石块放在附魔台正上方，合成幻想乡祭坛。找一块九格见方的平地，把祭坛摆在正中央。

                §6立八根柱子§r
                备好 24 块去皮绳文杉。从祭坛往东、南、西、北各走 4 格，各立一根柱子。四角的柱子往里收一格，例如东北那根要往东 3 格、往北 3 格。
                八根柱子都从祭坛底面那一层起，每根摞 3 块。

                §6给柱头祈福§r
                拿纸右键每根柱子最上面那块木头，下面两层保留原样。点错了，用剪刀剪掉祝福。空手右键祭坛，鼠标停在右下角就能查出哪根柱子摆错了。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/danmaku_tutorial.title", "③ 弹幕与武器");
        builder.add("reverie_dreams.page/basic/danmaku_tutorial.content", """
                §6画一枚红色小玉§r
                手持弹幕形状图纸右键。把六乘六方格正中的四格点亮，拼成一个小方块，外面两圈全留暗。点确认，图纸上就记下了小玉的形状。

                §6给小玉上色§r
                打开弹幕工作台，放进刚画好的图纸、4 份红色染料、4 枚弹幕核心、18 个 Power 和 18 个 Point。点一下成品，找块空地，手持小玉右键试射。

                §6想让它拐个弯？§r
                形状图纸管弹丸长什么样，弹幕轨迹模板管它往哪儿飞。每次射击都会磨损弹幕，等冷却结束再打下一发。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/fumo_tutorial.title", "⑧ Fumo 与旅途答疑");
        builder.add("reverie_dreams.page/basic/fumo_tutorial.content", """
                §6给书架留个位置§r
                找 Fumo 商人挑一只玩偶。放下时稍微转转身，就能从十六个朝向里挑一个，让它正好看着门口。右键听听它的声音。

                §6请一位商人来村里§r
                拿 Fumo 销售许可右键村民，消耗一张许可，把他变成 Fumo 商人。原来的交易会随之消失，挑一位还没和你做过买卖的村民吧。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/role_and_partner.title", "④ 伙伴与工作");
        builder.add("reverie_dreams.page/basic/role_and_partner.content", """
                §6带块蛋糕去见她§r
                拿角色卡右键方块，点名字召唤。分组卡能从组里挑一位。给还没有主人的伙伴喂蛋糕，每次有四成机会结交，每次都要用掉一个蛋糕。

                §6把工作点定在田边§r
                空手右键自己的伙伴聊聊天，潜行右键打开管理菜单，能换装备、整理背包，也能看她有哪些动作。
                带她走到田边，再切入「工作中」状态，选「种植作物」。她会记住切入工作时的位置。想搬到另一块田，先退出工作，到新田边再切回来。

                §6带她远行§r
                用空白魂符右键伙伴，把她收进卡里。到了目的地，再右键方块放出。
                伙伴阵亡后，捡起角色存档卡，放在祭坛中央。外围八格各放 2 颗钻石，启动祭坛。取回启用的卡，由原主人右键方块让她回来。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/touhou_mystia.title", "⑤ 田间与灶台");
        builder.add("reverie_dreams.page/basic/touhou_mystia.content", """
                §6一片海带，一个饭团§r
                右键打开料理台，放一片海带。在上方点「饭团」，等做好了再打开取走。这一份用不着米，也用不着生火。
                饿了就拿在手里按住右键吃。想留给朋友，潜行右键把饭团摆上桌。

                §6试试自己的搭配§r
                煮锅、油锅、烧烤架和蒸锅各有拿手菜。投料后看上方有哪些菜名，点下去才开做。每个有料的格子都会用掉一件。
                多添一味能改变菜的属性，味道冲突就会做出黑暗料理。记下满意的搭配，存进快速食谱，下回备齐食材就能照着做。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/beverage.title", "两份糖酿一桶波子汽水");
        builder.add("reverie_dreams.page/basic/beverage.content", """
                §6把糖分开放§r
                右键酒桶，在两个空格里各放一份糖。关上界面，空手潜行右键桶身。留在桶边等上三秒，听见提示音就可以装瓶了。

                §6备九只玻璃瓶§r
                拿玻璃瓶右键，每次装一瓶。这桶波子汽水能装九瓶。妖精雨露一桶装三瓶，气保健一桶装四瓶。取完最后一瓶，桶就能接着用了。

                §6再酿一桶§r
                每个有料的格子一次只取一件。想连做几桶汽水，把糖分成两摞，装完一轮再空手潜行右键启动。
                """.stripTrailing());
        builder.add("reverie_dreams.page/other/compat.title", "查配方和看状态");
        builder.add("reverie_dreams.page/other/compat.content", """
                §6这件东西在哪儿做？§r
                用 JEI、REI 或 RRV 搜物品名，先看配方页上的器具，再数材料。服务器开了 Polydex 也能查。想看眼前方块或生物的状态，把准星对准它，用 Jade 看详情。

                §6和朋友一起玩§r
                装有 Polymer 扩展的 Fabric 服务器能接纳原版客户端。进服时接受服务器资源包，就能看见模组物品的外观。

                §6伙伴的新本领§r
                装好 YSM 联动能给伙伴换外观。装有曲柄联动时，还能在工作模式里安排伙伴摇曲柄。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/altar_crafting.title", "给家门口做八张警戒符");
        builder.add("reverie_dreams.page/basic/altar_crafting.content", """
                §6摆成一个十字§r
                空手右键祭坛。正中放 8 张御札，正上方放 1 份橙色染料，正下方放 2 个 Power。左边放 2 份妖精之尘，右边放 1 份红石粉。四角留空。

                §6收符§r
                关掉界面，空手潜行右键祭坛，再打开，从中间取出 8 张警戒符。把一张贴在门边，敌人靠近时就会响铃。

                §6换一张配方§r
                外围八格从上往下、从左往右读，跳过正中，空格也算一格。多放的核心会回到背包，装不下的掉在脚边。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/danmaku_strengthening.title", "强化台与弹幕绑定");
        builder.add("reverie_dreams.page/basic/danmaku_strengthening.content", """
                §6强化台 · 共用 10 级§r
                左放弹幕，右放材料。首级用 4 份材料，二至五级依次用同色宝玉 1、2、4、6 颗。取出时扣除与目标等级相同的经验等级。
                火药→红：威力 5 级，每级加基础伤害的 20%。
                羽毛→绿：弹速 4 级，每级加 0.25。首级也可用 1 根速度羽毛。
                妖精之尘→紫：分裂 2 级，每级多一束，齐射总威力增加 30%，各束均分。
                红石粉→黄：速射 3 级，每级少等 1 刻。
                紫水晶碎片→蓝：精准 3 级，每级减少 15% 散布。

                §6维护与绑定§r
                弹幕核心重置强化并补满，保留轨迹，返还投入宝玉的一半，向下取整。旧强化可继续使用，重置后再按新规则升级。
                更换弹道会退回旧模板，牛奶桶可拆回模板。武器或工具放左，弹幕放右即可绑定。潜行右键发射，剪刀解绑。Power 补 15%，Power 方块补满。

                §6弹幕太密时§r
                右键符卡可放出卡中记录的弹幕。来不及躲就用一枚 Bomb，把附近的敌方弹幕化成 Point。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/weapons.title", "月都枪械与天狗手盾");
        builder.add("reverie_dreams.page/basic/weapons.content", """
                §6先装满弹匣§r
                新做的弹匣是空的。把对应枪型的空弹匣、1 个 Power 方块和 5 份火药放在一起合成，位置随意。把满弹匣留在背包，持枪潜行轻点右键换弹。

                §6腰射和开镜§r
                右键射击。一式、四式按住连发，二式、三式、五式每次点射一发。
                潜行按住右键约 0.3 秒开镜。开镜后散布变小，移动和转向也会放慢。用左键开火，一式、四式仍能连射。松开右键退镜，等换弹结束再开火。

                §6近身应急§r
                喇叭枪右键最多连发三次，每发花 1 个 Power，剩一个也打得响。
                天狗手盾要提前举。面朝来袭方向按住右键，约 0.35 秒后才能挡住正面的攻击。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/npc_work.title", "田地、牧场与蜂房");
        builder.add("reverie_dreams.page/basic/npc_work.content", """
                §6把工具放在手边§r
                伙伴平时会照看工作点周围水平、垂直各 8 格的地方。田埂、围栏门和水边都留条路，让她走到跟前。

                §6田里和圈里§r
                种田要留一份对应的种子，收获后好补种。繁殖要带动物爱吃的食物，栏里满了就停。剪羊毛要有一把还能用的剪刀，等羊毛长齐再剪。

                §6蜂房和池塘§r
                等蜂巢蓄满蜂蜜，在下方点起营火。带剪刀收蜜脾，带玻璃瓶装蜂蜜。
                钓鱼要有鱼竿，岸边留一块能站稳、也能把钩抛进水里的地方。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/npc_logistics.title", "巡逻、熔炼与演奏");
        builder.add("reverie_dreams.page/basic/npc_logistics.content", """
                §6在门口巡逻§r
                把工作点设在要守的地方，再选「清理怪物」。给伙伴穿上护甲，带好武器。用远程武器时，记得把弹药也交给她。

                §6让熔炉一直烧着§r
                熔炉前留个落脚处。备好原料、燃料和收成品的箱子。炉火灭了，先看煤还有多少，再看看出料口和箱子里有没有空位。

                §6给货物留地方§r
                货物栏和双手、装备分开。默认有 18 格，用到 14 格时，伙伴会去附近能用的容器卸货。

                §6给店里添点音乐§r
                服主把 NBS 曲目放进播放列表后，给伙伴选演奏模式。要她来店里吃饭，就切回「正常」。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/npc_storage.title", "用展示框分拣箱子");
        builder.add("reverie_dreams.page/basic/npc_storage.content", """
                §6先摆三个箱子§r
                在工作区摆好输入箱、分类箱和溢出箱。每只箱子都挂上物品展示框，放一件样品，再给伙伴选「箱子分类」。

                §6拿小麦试一趟§r
                分类箱挂小麦，保持原样。输入箱的样品转四次，溢出箱转六次。把小麦放进输入箱，看看伙伴把它运到哪儿。

                §6每转两次换一种用途§r
                从刚放入样品算起，转 0 或 1 次只收同物品，2 或 3 次收同标签的一类，4 或 5 次供取货，6 或 7 次收溢出的货物。
                同一箱子挂多个框时，让它们用同一种规则。伙伴会留下装备和预留的口粮、工具。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/crops.title", "播种和留苗");
        builder.add("reverie_dreams.page/basic/crops.content", """
                §6从一小块田开始§r
                打草、翻宝箱时收好种子。把种子种进耕地，田里亮度保持在 9 以上。急着下锅的那几株，用骨粉催熟。

                §6收菜时留根§r
                等作物长成，空手右键采收，幼苗就留在原地。田埂上人来人往，换成水田能保湿，也耐踩。

                §6交给伙伴照料§r
                把工作点设在田边，备好对应的种子和放收成的空位。伙伴收割后会照原样补种。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/restaurant.title", "⑥ 夜雀食堂");
        builder.add("reverie_dreams.page/basic/restaurant.content", """
                §6今晚卖饭团和汽水§r
                先在店里挂好夜雀钟，放一本菜单本，摆几把客人走得到的椅子。菜单本和座位都要在钟的范围内，起初水平、垂直各 8 格。

                §6写菜单，敲钟开张§r
                右键菜单本，先各上一道菜和一种饮品。菜单写好，再把做好的饭团和瓶装汽水备在手边。
                潜行右键夜雀钟，选中这本菜单。普通右键敲钟开业。让几位伙伴留在附近，切回「正常」，到饭点她们就会来找座位。

                §6打烊以后§r
                再敲一次钟就停止迎客，已经接下的单还能送完。想把店面扩到院子里，趁打烊在钟的设置里把水平范围调到 2 至 16 格之间。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/restaurant_orders.title", "从问菜到结账");
        builder.add("reverie_dreams.page/basic/restaurant_orders.content", """
                §6等客人坐稳§r
                空手右键问她想吃什么。客人点了饭团和波子汽水，就拿饭团右键她一次，换成汽水再右键一次。每次交一份，两样齐了就结账。等她吃完，座位才会空出来。

                §6只说了口味怎么办§r
                照她喜欢的口味挑料理和饮品，端出去前先看成品属性。要是两样都只说了口味，可以整单交给店员。
                客人指名要了其中一样，或你已经送出第一份，这单就由你亲自送完。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/exploration.title", "⑦ 幻想乡、梦境与月球");
        builder.add("reverie_dreams.page/basic/exploration.content", """
                §6从鸟居去幻想乡§r
                带一枚铜币或一块铜锭，找外界神社或废弃鸟居。主手拿着供品右键境界石像。听到铃声，就在半分钟内穿过完整的鸟居。已经亮起的石像，空手就能再开门。

                §6在枕边入梦§r
                拿梦境枕头潜行右键主世界或幻想乡的床，睡一觉就到槐安驿。出发前给床边留个落脚处，回程时用得上。

                §6去雾之湖等满月§r
                满月夜，潜进幻想乡雾之湖的银色光圈，在水下停留三秒就会到达月海。错过满月，还能从梦里过桥，或去永远亭打听火箭图纸。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/dream_route.title", "从槐安驿到悬梦遗殿");
        builder.add("reverie_dreams.page/basic/dream_route.content", """
                §6先记住回家的床§r
                在梦境的床上睡一觉，醒来就回到入梦的床边。槐安驿里就有床。在梦里睡过一次，下次就能用缝梦梭开门，回到上次睡过的梦中床边。想回现实，还得躺下睡一觉。
                原来的床没了或被堵住，会依次寻找你在主世界的重生点、世界出生点。两处都堵着，就先留在梦里。梦里受致命伤会惊醒，物品和经验都在，只剩三颗心。

                §6顺着西桥往下走§r
                出驿站，向西是竹林，向南是茶园，向东是镜水庭。第一次去外岛，带些干粮、火把和垫脚方块，走西桥。
                靠驿站这头有一处亮灯的竹脚手架。站进去按住潜行，降到蓝色格网。沿网向西北走，让 X 和 Z 一起变小。到了悬梦遗殿下方亮灯的平台，进竹架按住跳跃登岛。

                §6拿到踏梦结§r
                进主厅，沿侧面的木阶上二楼，顺着回廊找到宝箱，里面有踏梦结和梦境水晶碎片。跳起来，手持踏梦结右键，再往前上方蹬一次，就能攀上旁边的断廊。
                踩实地面才能再借力，从高处落下照样会摔伤。踏梦结能带到梦外用，耐久低了用铁砧和梦境水晶碎片修。

                §6下次从营地接着走§r
                在营地铺一块梦境砖块，拿缝梦梭潜行右键脚边的砖。以后在梦里站稳，朝空处潜行按住右键两秒，就能回到这里。两次回访间隔二十秒，砖上要留空。

                §6去晶礁问路§r
                空手从矮到高依次触碰三根共鸣梦晶柱。点错就从最矮的重来。第一次点亮会送你梦境水晶碎片，再摸一次还能重读前往黯梦岛群的线索。

                §6听见弓弦响之前§r
                到黯梦遗迹先找好掩体。潜行右键或挖开入口的噩梦结能拿一枚魇晶，也会惊醒守卫。第一次动核心封藏同样会惊动它。
                看见灵魂粒子就躲到墙后。守卫举弓约一秒半，连射三箭，停约三秒。趁这时穿过空地，退到据点十八格外就能脱身。

                §6把借力转向前方§r
                核心封藏里有两枚魇晶和两枚紫水晶碎片，暗阁里还有一枚魇晶。锻造台从左到右放紫水晶碎片、踏梦结、魇晶各一，做成定向踏梦结。它能把侧向的冲势转向你看的方向，原来的附魔和磨损都会保留。

                §6循着梦里的线索§r
                在槐安驿空手右键讲台，或查看悬梦遗殿上层主箱，就能查到晶礁的落脚点。若箱里的踏梦结已被同伴取走，空手潜行右键原箱可补领一次。三根晶柱全亮后，潜行空手从高到低逆奏能获得迅捷。

                §6沿三座桥探访§r
                西边竹林里，空手依次触碰两盏石灯。南边茶园里，空手碰茶桌，停留三秒。东边镜水庭里，踏过三块记步苔，循着回声寻找对岸的石灯。

                §6岛群深处§r
                倒悬神社的铃在脚下，走下中央楼梯再抬头。无尽回廊的满月会把你送回原地。沉眠列车的车厢里，站在橙色花砖上潜行两秒即可启程。星萤出现时，手持梦晶碎片站稳潜行，等它送来种子。

                §6魇晶的另一种用法§r
                打开封藏庭的核心箱学会强化。主手持缝梦梭、踏梦结、回景镜或梦茧，副手持魇晶，潜行右键锻造台。拿梦茧潜行右键槐安驿前庭的磁石，可以邀请哆来咪切磋。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/moon.title", "三条登月路与信号塔");
        builder.add("reverie_dreams.page/basic/moon.content", """
                §6从月海回来§r
                满月夜到雾之湖，找 X 5500、Z 7470 附近的银色光圈，在圈内潜水三秒。返程随时能走月海的光圈。先记下落点，月球上阵亡按平常的死亡规则处理。

                §6从梦里走到月都§r
                槐安驿西北的悬梦遗殿藏着一条路。依次右键密室、露台、桥头的海晶灯，在桥尽头的门下潜行一秒，就到了月都外。回来时在落点光圈里潜行一秒。

                §6在永远亭换登月火箭图纸§r
                把纸交给永琳，月面信号线圈交给铃仙，最后带月面供能单元回去找永琳。按图纸造好登月火箭，在主世界或幻想乡放下。拿一份火药右键加油，空手登舱，按跳跃起飞。留一份火药给回程。

                §6让信号塔替你找路§r
                进月面信号塔维护间，找到磁石控制台。依次装入 1 个供能单元、1 个信号线圈和 2 枚月面校准晶体，修好后收下指南针。
                启动扫描，稍等片刻再打开控制台。主手拿着指南针选目的地。附近没有信号，就换一座塔再扫。

                §6海门的勘察委托§r
                沿海路走到码头，空手右键接待处的讲台，稍后再点可查信号塔方位。调查研究院、隔离区和未完工楼深处的箱子，或矿道、驻屯地和坠船里的木桶。冰库、海底沉迹与纯化之地的记录藏在磁石中。调查四类后回港领手枪，集齐十类能领狙击步枪。
                """.stripTrailing());
        builder.add("reverie_dreams.page/other/troubleshooting.title", "卡在哪一步了？");
        builder.add("reverie_dreams.page/other/troubleshooting.content", """
                §6石像前的门没开§r
                第一次要用主手供上一枚铜币或一块铜锭。检查鸟居是否完整。铃响后门只开半分钟，错过了再点石像。

                §6工作台没有小玉§r
                拿起图纸看看形状。中央四格亮，外面两圈暗。点确认后，再把图纸放回弹幕工作台。Power 和 Point 各要 18 个。

                §6伙伴还在老地方转§r
                只换工种，工作点还在原处。先让她退出工作，带到新位置再切入「工作中」。

                §6食堂开门却没人坐下§r
                潜行右键夜雀钟，看它连着哪本菜单。菜和饮品各要有一项。把椅子挪进钟的范围，留出过道，让附近伙伴回到「正常」。

                §6酒桶不肯开下一桶§r
                拿玻璃瓶试着再装一次。上一桶取空后，看看两份糖有没有分开放，再空手潜行右键启动。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/workshop.title", "石磨、药研和晒药竹匾");
        builder.add("reverie_dreams.page/basic/workshop.content", """
                §6厨房缺面粉了§r
                手拿小麦右键石磨放入一份，腾出手来，反复右键推磨，直到磨出面粉。想做红色染料，拿一朵虞美人去药研，能研出两份。
                空着的器具用空手右键就能翻配方。放错原料，潜行右键取回。

                §6趁天晴晒药§r
                把竹匾摆在露天，拿药材右键放上去，最多放四份。白天放晴就开始晒，夜里或下雨时停下。
                空手右键打开界面，指向状态图标看进度。空手潜行右键，从最后放的那份开始收。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/restaurant_staff.title", "把后厨交给伙伴");
        builder.add("reverie_dreams.page/basic/restaurant_staff.content", """
                §6从灶台走到餐桌§r
                在夜雀钟范围里摆好厨具、空盘和储物箱。箱里放食材和瓶装饮品。自己从箱边走到厨具、盘子，再走到客人的座位，给店员留出这条路。

                §6分好两份工§r
                带一位伙伴去灶台前，切到「工作中」，选「厨师」。带另一位到上菜的过道，切到「工作中」，选「服务员」。

                §6留一桌给她们§r
                挑一桌只提口味、菜和饮品都还没送的客人。厨师把菜做好装盘，服务员负责端菜送饮品。盘子一直空着就去看食材，菜在盘里迟迟没动就看看过道。
                """.stripTrailing());
        builder.add("reverie_dreams.page/basic/gensokyo_route.title", "博丽神社出发，沿途逛集市");
        builder.add("reverie_dreams.page/basic/gensokyo_route.content", """
                §6先认回家的路§r
                回到博丽神社，空手右键石像就能免费开门。石像不在时，空手右键完整鸟居的门柱。
                亲自穿过鸟居后，用境界符札右键方块，消耗一张开出三分钟的双向隙间。外面通往博丽神社，幻想乡内通往来处。隙间之球能去你亲自到过的维度，朝空处右键选目的地，再右键方块开门。

                §6跟着指南针走§r
                工作台中央放指南针，上下左右各放 1 个 Power。拿着合成的幻想乡指南针右键，选红魔馆、永远亭或守矢神社。手里握着它，跟着方向走。距离只算平面，到了山脚记得抬头找路。

                §6路上留两个空格§r
                到玄武涧西市，主手拿 4 根黄瓜右键商会讲台，交当天的委托换铜锭。空手翻页，手持铜锭订货。
                到天狗聚落，商店里若摆着《文文新闻》，花两枚铜币就能买一份。拿在手里右键就能读。
                """.stripTrailing());
        builder.add("reverie_dreams.page/other/authorized.title", "⑨ 资源来源与授权");
        builder.add("reverie_dreams.page/other/authorized.content", """
                §6Fumo 模型§r
                本模组使用的部分 Fumo 模型由 Nebulaf 创作，并获作者许可用于本模组。授权于 2025 年 3 月 23 日通过站内私信申请，2025 年 6 月 1 日确认。

                §6幻想乡地形§r
                幻想乡维度的固定地形依据大猫凌霜的幻想乡等比例地图工程，参考高度图和合成图生成。地形数据的使用已获原作者授权。
                感谢 Nebulaf 和大猫凌霜的创作与授权。
                """.stripTrailing());
    }
}
