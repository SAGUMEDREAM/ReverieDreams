package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.*;
import static cc.thonly.reverie_dreams.registry.content.item.RDTenguItems.*;

final class TenguIndustryLang {
    static void add(FabricLanguageProvider.TranslationBuilder b, int i) {
        b.add(VAT.asBlock(), new String[]{"造纸槽","造紙槽","紙漉き槽","Paper Vat"}[i]);
        b.add(RACK.asBlock(), new String[]{"晾纸架","晾紙架","紙干し台","Paper Drying Rack"}[i]);
        b.add(PRESS.asBlock(), new String[]{"天狗印刷机","天狗印刷機","天狗の印刷機","Tengu Printing Press"}[i]);
        b.add(MAIL.asBlock(), new String[]{"天狗信箱","天狗信箱","天狗の郵便箱","Tengu Mailbox"}[i]);
        b.add(SHOGI.asBlock(), new String[]{"天狗将棋","天狗將棋","天狗将棋","Tengu Shogi"}[i]);
        b.add(VENT.asBlock(), new String[]{"天狗风口","天狗風口","天狗の吹き出し口","Tengu Wind Vent"}[i]);
        b.add(BELL.asBlock(), new String[]{"哨戒钟","哨戒鐘","哨戒の鐘","Sentry Bell"}[i]);
        b.add(WET_PAPER.asItem(), new String[]{"湿和纸","濕和紙","濡れた和紙","Wet Washi"}[i]);
        b.add(ALBUM.asItem(), new String[]{"相册","相簿","写真帳","Photo Album"}[i]);
        b.add(SCOPE.asItem(), new String[]{"白狼天狗望远镜","白狼天狗望遠鏡","白狼天狗の望遠鏡","White Wolf Tengu Spyglass"}[i]);
        b.add(MANTLE.asItem(), new String[]{"天狗羽衣","天狗羽衣","天狗の羽衣","Tengu Feather Mantle"}[i]);
        b.add(GETA.asItem(), new String[]{"天狗下駄","天狗下駄","天狗の下駄","Tengu Geta"}[i]);
        String key = "tengu.reverie_dreams.";
        b.add(NEWSPAPER.asItem(), new String[]{"文文新闻","文文新聞","文々。新聞","Bunbunmaru News"}[i]);
        b.add(NEWSSTAND.asBlock(), new String[]{"街头阅报架","街頭閱報架","街角の新聞棚","Street Newsstand"}[i]);
        b.add(KITE.asItem(), new String[]{"和纸风筝","和紙風箏","和紙の凧","Washi Kite"}[i]);
        b.add("entity.reverie_dreams.washi_kite", new String[]{"和纸风筝","和紙風箏","和紙の凧","Washi Kite"}[i]);
        b.add(key+"subscribe", new String[]{"已订阅文文新闻。上两排备好铜币，送到后每期扣 2 枚","已訂閱文文新聞。上兩排備好銅幣，送到後每期扣 2 枚","文々。新聞を購読。上二段に銅貨を置くと配達時に2枚支払います","Subscribed. Leave coins in the upper rows. Pay 2 copper on delivery."}[i]);
        b.add(key+"cancel", new String[]{"已退订文文新闻","已退訂文文新聞","文々。新聞の購読を解除しました","Newspaper subscription cancelled."}[i]);
        b.add(key+"newsstand", new String[]{"左上格展示当期。空手阅读，潜行整理，手持报纸上架","左上格展示當期。空手閱讀，潛行整理，手持報紙上架","左上が表紙。素手で読む、スニークで整理、新聞を持って掲示","Top left is on display. Empty hand to read, sneak to sort, use a paper to post."}[i]);
        b.add(key+"archive_full", new String[]{"报架已满或报纸没有内容","報架已滿或報紙沒有內容","棚が満杯か、新聞が空です","The rack is full or the paper is blank."}[i]);
        b.add(key+"kite", new String[]{"按住使用放线，迎风跑动或借上升气流爬升，松手收回","按住使用放線，迎風跑動或借上升氣流爬升，鬆手收回","長押しで糸を伸ばし、走るか上昇気流で高く揚げる。離すと回収","Hold to fly. Move or catch an updraft to climb. Release to reel in."}[i]);
        String news = key + "news.";
        b.add(news+"issue", new String[]{"文文新闻 · 第%s期","文文新聞 · 第%s期","文々。新聞 第%s号","Bunbunmaru No. %s"}[i]);
        b.add(news+"by", new String[]{"撰稿  %s","撰稿  %s","寄稿  %s","By %s"}[i]);
        b.add(news+"edition", new String[]{"妖怪之山 · 第%s日","妖怪之山 · 第%s日","妖怪の山 · %s日目","Mt. Youkai · Day %s"}[i]);
        b.add(news+"photo", new String[]{"今日镜头","今日鏡頭","本日の一枚","In the frame"}[i]);
        b.add(news+"subject", new String[]{"拍到了%s。","拍到了%s。","%sを撮影。","Spotted %s."}[i]);
        b.add(news+"location", new String[]{"取景地  %s, %s","取景地  %s, %s","撮影地  %s, %s","At %s, %s"}[i]);
        b.add(news+"town", new String[]{"街巷短讯","街巷短訊","町の便り","Around town"}[i]);
        b.add(news+"freight", new String[]{"鸦天狗送达%s件货物。","鴉天狗送達%s件貨物。","荷物%s個が到着。","%s goods delivered."}[i]);
        b.add(news+"alarm", new String[]{"哨戒钟响了%s次。","哨戒鐘響了%s次。","警鐘%s回。","%s alarms sounded."}[i]);
        b.add(news+"battle", new String[]{"附近击退了%s只怪物。","附近擊退了%s隻怪物。","魔物%s体を討伐。","%s monsters slain."}[i]);
        b.add(news+"fair", new String[]{"截稿时山间无雨。","截稿時山間無雨。","締切時は晴れ。","Dry at press time."}[i]);
        b.add(news+"rain", new String[]{"截稿时山中有雨。","截稿時山中有雨。","締切時は雨。","Rain at press time."}[i]);
        b.add(news+"storm", new String[]{"雷雨笼罩山间。","雷雨籠罩山間。","山は雷雨。","Thunderstorms."}[i]);
        b.add(news+"read", new String[]{"手持看照片，使用读报","手持看照片，使用讀報","手に持って写真、使用で読む","Hold to see photo · Use to read"}[i]);
        b.add(news+"text", new String[]{"使用读报","使用讀報","使用で読む","Use to read"}[i]);
        b.add(key+"album", new String[]{"相册 %s/%s · 潜行取出","相簿 %s/%s · 潛行取出","写真帳 %s/%s · しゃがんで取り出す","Album %s/%s · Sneak to remove"}[i]);
        b.add(key+"pulp", new String[]{"紧靠水源放入竹子或甘蔗，底排取湿纸","緊靠水源放入竹子或甘蔗，底排取濕紙","水に隣接させ、竹かサトウキビを入れる","Place by water. Add bamboo or sugar cane. Collect below."}[i]);
        b.add(key+"dry", new String[]{"放入湿和纸，晴天快干，淋雨暂停","放入濕和紙，晴天快乾，淋雨暫停","濡れた和紙を入れる。日光で速く乾き、雨で止まる","Add wet washi. Sun speeds drying. Rain stops it."}[i]);
        b.add(key+"print", new String[]{"成书或照片加纸、墨囊印报。用空白书或相纸复制原件","成書或照片加紙、墨囊印報。用空白書或相紙複製原件","本や写真に紙とイカスミで新聞。白紙の本や印画紙で複製","Ink + book or photo. Paper prints news, blank book or film copies."}[i]);
        b.add(key+"post", new String[]{"羽毛连接两箱，纸张订退报。上两排寄出，底排收件","羽毛連接兩箱，紙張訂退報。上兩排寄出，底排收件","羽で箱を接続、紙で購読・解除。下段は受信箱","Feather to link, paper to subscribe or cancel. Send above, receive below."}[i]);
        b.add(key+"shogi", new String[]{"选棋子再选落点。成可升降，重按两次复盘","選棋子再選落點。成可升降，重按兩次復盤","駒と行き先を選ぶ。成で裏返し、初を二度押すと初期化","Select a piece and a square. 成 flips it. Press reset twice to restart."}[i]);
        b.add(key+"denied", new String[]{"请选择自己放置的信箱，间距不超过64格","請選擇自己放置的信箱，間距不超過64格","自分の箱を64ブロック以内で指定","Choose your own mailboxes within 64 blocks."}[i]);
        b.add(key+"first", new String[]{"请用羽毛指定收件箱，再点本箱可解除","請用羽毛指定收件箱，再點本箱可解除","届け先を選ぶ。同じ箱で解除","Choose a destination. Select this box again to unlink."}[i]);
        b.add(key+"clear", new String[]{"已解除投递","已解除投遞","宛先を解除した","Route cleared"}[i]);
        b.add(key+"linked", new String[]{"已连通信箱，请让鸦天狗靠近发件箱","已連通信箱，請讓鴉天狗靠近發件箱","宛先を設定。送り元に鴉天狗を呼ぼう","Linked. Bring a crow tengu to the sender."}[i]);
    }
    private TenguIndustryLang() {}
}
