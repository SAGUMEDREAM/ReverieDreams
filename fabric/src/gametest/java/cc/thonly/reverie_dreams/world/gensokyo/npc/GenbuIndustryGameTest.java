package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.item.prop.GenbuDevice;
import cc.thonly.reverie_dreams.registry.content.item.RDGenbuItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import com.mojang.serialization.JsonOps;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.CODEC;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.Member;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.Occasion;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.RANGE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.SCAN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.Stock;

final class GenbuIndustryGameTest {
    private GenbuIndustryGameTest() {}

    static void production(GameTestHelper test) {
        var opening = Stock.OPENING;
        var idle = opening.shift(false,true,true,true,false,false,false,Occasion.QUIET);
        test.assertTrue(opening.equals(idle), "No power, no output");
        var stock = opening.shift(true,true,true,true,true,true,false,Occasion.QUIET);
        test.assertTrue(stock.equals(new Stock(4,2,1,1,6,6,97)), "All production stages advance exactly once");
        var jam = stock.shift(false,true,false,false,true,false,false,Occasion.JAM);
        test.assertTrue(jam.equals(stock), "A jam stops the assembly line");
        var sale = stock.shift(false,false,false,false,false,false,true,Occasion.QUIET);
        test.assertTrue(sale.goods()==7 && sale.checked()==0 && sale.sold().goods()==6, "Warehouse transfer and sale");
        var full = new Stock(24,24,24,24,24,24,100);
        test.assertTrue(full.shift(true,true,true,true,true,true,true,Occasion.SALVAGE).equals(full), "No overflow");
        var damaged = new Stock(2,1,0,1,5,0,20);
        var fixed = damaged.shift(false,true,false,false,true,false,false,Occasion.QUIET);
        test.assertTrue(fixed.condition()>damaged.condition() && fixed.salvage()==1, "Repair spends one spare");
        test.assertTrue(fixed.shift(false,true,true,true,true,false,false,Occasion.QUIET).assembled()==0, "No lunch, no assembly");
        var events = EnumSet.noneOf(Occasion.class);
        for (int t=0; t<24000*90; t+=1000) events.add(Occasion.at(9527,t));
        test.assertTrue(events.size()==Occasion.values().length && Occasion.at(1,18100)==Occasion.MIDNIGHT, "Every event can occur");
        var id = UUID.randomUUID();
        var first = Member.NEW.tested(RANGE);
        test.assertTrue(first.study(2).tier()==0 && Member.NEW.study(25).tier()==0, "Research needs experience and trial");
        var second = first.study(3);
        test.assertTrue(second.tier()==1 && second.study(25).tier()==1, "Scanner required");
        var third = second.tested(SCAN).study(8).next().delivered(18);
        test.assertTrue(third.tier()==2 && third.study(25).tier()==2, "Tier capped");
        var data = new GenbuIndustry(stock, Map.of(id,third));
        var json = CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        var loaded = CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        test.assertTrue(stock.equals(loaded.stock()) && third.equals(loaded.member(id))
                && loaded.member(UUID.randomUUID()).equals(Member.NEW), "Stock and individual notebooks survive reload");
    }

    static void trade(GameTestHelper test, ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        var data = new GenbuIndustry(Stock.OPENING, Map.of());
        var hand = InteractionHand.MAIN_HAND;
        var bag = p.getInventory();
        bag.clearContent();
        p.setItemInHand(hand, new ItemStack(RDIngredientItems.CUCUMBER.asItem(), 8));
        GenbuStation.market(p, data, Occasion.SHORTAGE);
        GenbuStation.market(p, data, Occasion.SHORTAGE);
        test.assertTrue(p.getMainHandItem().getCount()==4 && bag.countItem(Items.COPPER_INGOT)==8, "One premium order per day");
        bag.clearContent();
        p.setItemInHand(hand, new ItemStack(Items.COPPER_INGOT, 16));
        var initial = data.member(p.getUUID());
        var advanced = initial;
        for (var type : GenbuDevice.Type.values()) {
            var stack = new ItemStack(RDGenbuItems.CATALOG.get(type).asItem());
            test.assertTrue(stack.getItem() instanceof GenbuDevice device && device.type==type && stack.isDamageableItem(),
                    "Registered device " + type);
            if (type == GenbuDevice.Type.CLOAK) break;
            advanced = advanced.next();
        }
        data.save(p.getUUID(), advanced);
        GenbuStation.market(p, data, Occasion.QUIET);
        test.assertTrue(p.getMainHandItem().getCount()==16 && data.stock().goods()==6, "Cannot buy locked device");
        data.save(p.getUUID(), initial);
        for (int i=0; i<36; i++) if (bag.getItem(i).isEmpty()) bag.setItem(i, new ItemStack(Items.STONE,64));
        GenbuStation.market(p, data, Occasion.QUIET);
        test.assertTrue(data.stock().goods()==6 && p.getMainHandItem().getCount()==16,"Full bag prevents debit");
        bag.setItem(20,ItemStack.EMPTY);
        GenbuStation.market(p, data, Occasion.EXHIBITION);
        var kit = RDGenbuItems.CATALOG.get(GenbuDevice.Type.KIT).asItem();
        test.assertTrue(data.stock().goods()==5 && p.getMainHandItem().getCount()==15 && bag.countItem(kit)==1,
                "Discounted purchase is atomic");
        var target = new ItemStack(RDGenbuItems.CATALOG.get(GenbuDevice.Type.JET).asItem());
        target.setDamageValue(51);
        p.setItemInHand(InteractionHand.OFF_HAND, target);
        p.setItemInHand(hand, new ItemStack(kit));
        kit.use(p.level(),p,hand);
        test.assertTrue(target.getDamageValue()==19 && p.getMainHandItem().getDamageValue()==1, "Kit costs durability");
    }
}
