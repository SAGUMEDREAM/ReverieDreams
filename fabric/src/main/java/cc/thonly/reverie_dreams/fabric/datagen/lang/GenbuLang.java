package cc.thonly.reverie_dreams.fabric.datagen.lang;

import cc.thonly.reverie_dreams.item.prop.GenbuDevice.Type;
import cc.thonly.reverie_dreams.registry.content.item.RDGenbuItems;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

record GenbuLang(FabricLanguageProvider.TranslationBuilder builder, int column) {
    private void text(String key, String... languages) {
        if (languages.length != 4) throw new IllegalArgumentException(key);
        builder.add("genbu.reverie_dreams." + key, languages[column]);
    }

    private void tool(Type type, String zh, String tw, String jp, String en, String tip, String traditional, String japanese, String english) {
        builder.add(RDGenbuItems.CATALOG.get(type).asItem(), new String[]{zh,tw,jp,en}[column]);
        builder.add(type.instructions(), new String[]{tip,traditional,japanese,english}[column]);
    }

    static void add(FabricLanguageProvider.TranslationBuilder builder, int column) {
        var l = new GenbuLang(builder, column);
        l.tool(Type.KIT,"机械维修箱","機械維修箱","機械修理箱","Service Kit",
                "另一只手拿受损河童装备，使用修复 32 点耐久。","另一手拿受損河童裝備，使用修復 32 點耐久。","もう片方の手に持った河童装備の耐久を32回復。","Use to repair 32 durability on a kappa device in the other hand.");
        l.tool(Type.REBREATHER,"水下呼吸器","水下呼吸器","潜水呼吸器","Rebreather",
                "戴在头上，潜水时自动供氧。","戴在頭上，潛水時自動供氧。","頭に装着すると水中で酸素を供給する。","Wear on your head for automatic oxygen underwater.");
        l.tool(Type.ANGLER,"自动钓鱼机","自動釣魚機","自動釣り機","Auto Angler",
                "副手持有，站在露天深水边自动收鱼。","副手持有，站在露天深水邊自動收魚。","副手に持ち、空の見える深い水辺に立つ。","Hold off hand and stand beside deep open water to fish.");
        l.tool(Type.GOGGLES,"工程护目镜","工程護目鏡","技師のゴーグル","Survey Goggles",
                "戴好后潜行，夜视并标出附近控制器。","戴好後潛行，夜視並標出附近控制器。","頭に装着してしゃがむと暗視と操作部の探知。","Wear on your head and crouch to scan nearby controls in the dark.");
        l.tool(Type.DYNAMO,"便携水力发电机","攜帶式水力發電機","携帯水力発電機","Water Dynamo",
                "副手持有，在水中为主手设备充能。","副手持有，在水中為主手設備充能。","副手に持ち、水中で主手の機器を充電。","Hold off hand in water to recharge the device in your main hand.");
        l.tool(Type.ARM,"回收机械臂","回收機械臂","回収アーム","Salvage Arm",
                "装在胸部，潜行将视线内的掉落物拉近。","裝在胸部，潛行將視線內的掉落物拉近。","胸に装着し、しゃがむと見える落とし物を引き寄せる。","Equip on your chest and crouch to draw in loose items in sight.");
        l.tool(Type.CANNON,"河童水炮","河童水炮","河童の水砲","Kappa Water Cannon",
                "使用时发射三束水滴弹幕。","使用時發射三束水滴彈幕。","使うと三方向に水弾を放つ。","Use to fire a fan of three water shots.");
        l.tool(Type.JET,"水压喷射背包","水壓噴射背包","水圧噴射パック","Pressure Jetpack",
                "穿在胸部，在水中或雨里潜行喷射。","穿在胸部，在水中或雨裡潛行噴射。","胸に装着し、水中や雨天でしゃがむと噴射。","Equip on your chest and crouch in rain or water for thrust.");
        l.tool(Type.CLOAK,"光学迷彩背包","光學迷彩背包","光学迷彩パック","Optical Camouflage",
                "穿在胸部，干燥时潜行隐身，着火失效。","穿在胸部，乾燥時潛行隱身，著火失效。","胸に装着し、乾いた所でしゃがむと透明化。炎に弱い。","Equip on your chest. Crouch while dry and unlit to cloak.");
        l.tool(Type.DRONE,"萤灯无人机","螢燈無人機","蛍火ドローン","Firefly Drone",
                "副手持有，放出跟随灯并获得夜视。","副手持有，放出跟隨燈並獲得夜視。","副手に持つと追従灯が飛び、暗視を得る。","Hold off hand for a hovering lamp and night vision.");
        l.text("guide","西市讲台可订货。工坊拉杆供能，沿双梯下楼做实验。","西市講臺可訂貨。工坊拉桿供能，沿雙梯下樓做實驗。","西市の書見台で注文。工房のレバーで通電し、階段で地下実験室へ。","Order at the west market lectern. Power the mill and descend the twin stairs to the lab.");
        l.text("controls","空手翻页，铜锭购入。黄瓜换铜，铁锭检修。","空手翻頁，銅錠購入。小黃瓜換銅，鐵錠檢修。","素手で次へ、銅で購入。胡瓜は換金、鉄は修理。","Empty hand cycles. Pay with copper. Trade cucumbers or service the mill with iron.");
        l.text("offer","%s · 铜锭 %s · 库存 %s · 研究 %s/%s","%s · 銅錠 %s · 庫存 %s · 研究 %s/%s","%s ・ 銅 %s ・ 在庫 %s ・ 研究 %s/%s","%s · Copper %s · Stock %s · Research %s/%s");
        l.text("order","已领到 %s。%s","已領到 %s。%s","%sを入手。%s","Received %s. %s");
        l.text("supply","回收 %s · 零件 %s · 组装 %s · 质检 %s · 食堂 %s · 机况 %s%%","回收 %s · 零件 %s · 組裝 %s · 品管 %s · 食堂 %s · 機況 %s%%","回収 %s ・ 部品 %s ・ 組立 %s ・ 検査 %s ・ 食堂 %s ・ 機調 %s%%","Scrap %s · Parts %s · Assembly %s · Tested %s · Meals %s · Condition %s%%");
        l.text("research","研究 %s/2 · 好感 %s/%s · 试射 %s · 迷彩 %s。持紫水晶碎片登记图纸。","研究 %s/2 · 好感 %s/%s · 試射 %s · 迷彩 %s。持紫水晶碎片登記圖紙。","研究 %s/2 ・ 好感 %s/%s ・ 試射 %s ・ 迷彩 %s。アメジストの欠片で図面登録。","Research %s/2 · Standing %s/%s · Range %s · Cloak %s. Use an amethyst shard to file plans.");
        l.text("power","检查工坊拉杆和水槽。","檢查工坊拉桿和水槽。","工房のレバーと水槽を確認して。","Check the mill lever and the water trough.");
        l.text("range","靶道试射完成。","靶道試射完成。","射撃試験が完了。","Firing trial logged.");
        l.text("cloak","进入黑玻璃舱，在扫描灯下停留。","進入黑玻璃艙，在掃描燈下停留。","黒ガラスの室内で走査灯の下に立って。","Stand beneath the scanner in the tinted chamber.");
        l.text("scanned","迷彩校准完成。","迷彩校準完成。","迷彩調整が完了。","Camouflage calibrated.");
        l.text("filed","已登记第 %s 级图纸，去西市订购新设备吧。","已登記第 %s 級圖紙，去西市訂購新設備吧。","第%s級の図面登録完了。西市で注文できるよ。","Tier %s plans filed. New equipment unlocked at the market.");
        l.text("full","背包已满，交易取消。","背包已滿，交易取消。","持ち物がいっぱい。取引中止。","Inventory full. No charge.");
        l.text("paid","商会已付 %s 枚铜锭。","商會已付 %s 枚銅錠。","商会から銅インゴット%s個を受領。","Guild paid %s copper ingots.");
        l.text("contract","当日委托还需 %s 根黄瓜，报酬 %s 铜锭。","今日委託還需 %s 根小黃瓜，報酬 %s 銅錠。","本日の依頼は胡瓜%s本、報酬は銅%s個。","Daily order costs %s cucumbers for %s copper.");
        l.text("done","今天的委托已经交过了。","今天的委託已經交過了。","本日の依頼は納品済み。","Today's order is already filled.");
        l.text("service","机况 %s%%，低于 80%% 时可用一枚铁锭检修。","機況 %s%%，低於 80%% 時可用一枚鐵錠檢修。","機調 %s%%。80%%未満なら鉄1個で修理可能。","Condition %s%%. Below 80%%, service with an iron ingot.");
        l.text("quiet","工坊值班中","工坊值班中","工房当番","Workshop shift");
        l.text("shortage","黄瓜告急！商会双倍收购。","小黃瓜告急！商會雙倍收購。","胡瓜不足！商会が倍額で買い取り。","Cucumber shortage! Guild payouts doubled.");
        l.text("leak","管线泄压！工程队正在抢修。","管線洩壓！工程隊正在搶修。","配管の圧力低下！技師が修理中。","Pressure leak! Engineers are responding.");
        l.text("salvage","打捞队发现一批外界零件。","打撈隊發現一批外界零件。","回収班が外界の部品を発見。","Divers found a cache of outside-world parts.");
        l.text("exhibition","新品发布会，设备降价。","新品發表會，設備降價。","新製品発表会、機器を割引中。","Product demonstration! Devices discounted.");
        l.text("salute","地下靶场正在试射水弹。","地下靶場正在試射水彈。","地下射場で水弾を試射中。","Water volley trial at the underground range.");
        l.text("glitch","迷彩失调！跟着闪光寻找光学组。","迷彩失調！跟著閃光尋找光學組。","迷彩異常！光を追って光学班を探して。","Cloak failure! Follow the sparks to find the optics crew.");
        l.text("jam","装配臂失控，零件加工暂停。","裝配臂失控，零件加工暫停。","組立アーム暴走、部品加工を停止。","Arm jam! Parts processing suspended.");
        l.text("midnight","深夜实验开始，地下室有蓝光。","深夜實驗開始，地下室有藍光。","深夜実験開始。地下室に青い光。","Night experiments cast a blue light in the basement.");
    }
}
