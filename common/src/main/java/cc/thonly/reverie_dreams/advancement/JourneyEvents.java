package cc.thonly.reverie_dreams.advancement;

import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.entity.MoonbowMerchant;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.item.weapon.WeaponOfTheMoon;
import cc.thonly.reverie_dreams.recipe.type.DanmakuStrengthening;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.registry.content.advancement.RDBuiltInAdvancements;
import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.restaurant.Settlement;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerKeys;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;

import static cc.thonly.reverie_dreams.advancement.JourneyGoal.ALL_TOOLS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BANQUET;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BOOKSHOP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BREWER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BROOM_MILE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BULLET_ART;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.BUSY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CHEF;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CITIZEN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.COLORS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.COMPARE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CONCERT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.COUNT_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.CROWDED;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DAMAGE_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DELIGHTED;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DIPLOMAT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DRINKER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.DRUNK_FLIGHT;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.EARTH_FAMILY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.FIVE_FRIENDS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HANDYMAN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HELLO;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.HEROINES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.INSTRUMENTS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.IZAKAYA_LEGEND;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LUNAR_GUN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.LUNAR_MATERIAL;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MARKET_REGULAR;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MAX_POWER;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.MENU;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.NEIGHBOURS;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PERFORM;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PLUSHIES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PLUSH_FAMILY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PLUSH_TOWN;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.PRECISION_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.RAPID_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.RECRUIT_RIVAL;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.REGULAR;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SCARLET_FAMILY;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SELL;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SHAPES;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SHOPPING;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SHOPPING_STREET;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SPEED_UP;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.SPLURGE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TRADE;
import static cc.thonly.reverie_dreams.advancement.JourneyGoal.TWO_TOOLS;

public final class JourneyEvents {
    private static final List<String> SCARLET = List.of("meiling", "patchouli", "sakuya", "remilia", "flandre");
    private static final List<String> PALACE = List.of("satori", "koishi", "utsuho");
    private static final List<String> LEADS = List.of("reimu", "marisa");

    private JourneyEvents() {}

    private static String item(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static void obtained(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (stack.is(RDItemTags.FUMO)) {
            var log = JourneyLog.of(player);
            long count = log.collect("plush", item(stack));
            if (count >= 5) PLUSHIES.grant(player);
            if (count >= 15) PLUSH_TOWN.grant(player);
            boolean scarlet = family(log, SCARLET), palace = family(log, PALACE), leads = family(log, LEADS);
            if (scarlet) SCARLET_FAMILY.grant(player);
            if (palace) EARTH_FAMILY.grant(player);
            if (leads) HEROINES.grant(player);
            if (scarlet && palace && leads) PLUSH_FAMILY.grant(player);
        }
        if (stack.is(RDItemTags.MUSICAL_INSTRUMENTS)) {
            var log = JourneyLog.of(player);
            log.collect("instruments", item(stack));
            if (log.has("instruments", "reverie_dreams:keyboard") && log.has("instruments", "reverie_dreams:violin")
                    && log.has("instruments", "reverie_dreams:trumpet")) INSTRUMENTS.grant(player);
        }
        if (stack.is(RDItems.LUNAR_SIGNAL_CRYSTAL.asItem()) || stack.is(RDItems.LUNAR_SIGNAL_COIL.asItem())
                || stack.is(RDItems.LUNAR_POWER_CELL.asItem())) LUNAR_MATERIAL.grant(player);
        if (stack.getItem() instanceof WeaponOfTheMoon) LUNAR_GUN.grant(player);
        if (stack.getItem() instanceof DanmakuItem ammo && ammo.type() != null
                && JourneyLog.of(player).collect("ammo", ammo.type().getId()) >= 10) BULLET_ART.grant(player);
    }

    private static boolean family(JourneyLog.History log, List<String> ids) {
        return ids.stream().allMatch(id -> log.has("plush", "reverie_dreams:fumo/" + id));
    }

    public static void crafted(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof DanmakuItem ammo) || ammo.type() == null) return;
        var log = JourneyLog.of(player);
        var color = stack.get(DataComponents.DYED_COLOR);
        if (color != null && log.collect("colors", color.rgb()) >= 5) COLORS.grant(player);
        if (log.collect("shapes", ammo.type().getId()) >= 5) SHAPES.grant(player);
    }

    public static void upgraded(ServerPlayer player, Fee fee, ItemStack result) {
        for (var path : DanmakuStrengthening.values()) {
            if (path.fee != fee) continue;
            var goal = switch (path.stat) {
                case POWER -> DAMAGE_UP;
                case SPEED -> SPEED_UP;
                case SPLIT -> COUNT_UP;
                case RAPID -> RAPID_UP;
                case PRECISION -> PRECISION_UP;
            };
            goal.grant(player);
            if (DanmakuUpgrades.of(result).rank(path.stat) == path.stat.limit) MAX_POWER.grant(player);
        }
    }

    public static void perform(ServerPlayer player, ItemStack instrument) {
        PERFORM.grant(player);
        if (JourneyLog.of(player).collect("played", item(instrument)) >= 3) CONCERT.grant(player);
    }

    public static void cook(ServerPlayer player, ItemStack tool, ItemStack dish) {
        var log = JourneyLog.of(player);
        for (var tag : List.of(RDItemTags.COOKING_TOP, RDItemTags.CUTTING_BOARD, RDItemTags.FRYING_PAN,
                RDItemTags.GRILL, RDItemTags.STEAMER)) {
            if (tool.is(tag)) log.collect("utensils", tag.location());
        }
        long tools = log.get("utensils"), dishes = log.collect("dishes", item(dish));
        if (tools >= 2) TWO_TOOLS.grant(player);
        if (tools >= 5) ALL_TOOLS.grant(player);
        if (dishes >= 10) MENU.grant(player);
        if (dishes >= 30) BANQUET.grant(player);
        if (tools >= 5 && dishes >= 50) CHEF.grant(player);
    }

    public static void brewed(ServerPlayer player, ItemStack drink) {
        if (JourneyLog.of(player).collect("brews", item(drink)) >= 5) BREWER.grant(player);
    }

    public static void drank(ServerPlayer player, ItemStack drink) {
        if (JourneyLog.of(player).collect("drinks", item(drink)) >= 10) DRINKER.grant(player);
    }

    public static void order(ServerPlayer player, Entity guest, Settlement settlement) {
        if (settlement.outcome() != Settlement.Outcome.SUCCESS) return;
        SimpleTrigger.trigger(player, SimpleTriggerKeys.WAITER);
        var log = JourneyLog.of(player);
        if (settlement.experience() > 0) DELIGHTED.grant(player);
        long orders = log.add("orders", 1);
        if (orders >= 10) BUSY.grant(player);
        if (orders >= 50) CROWDED.grant(player);
        if (log.get("regular") == 0 && log.add("visits/" + guest.getUUID(), 1) >= 3) {
            log.put("regular", 1);
            REGULAR.grant(player);
        }
        if (log.get("guests") < 10) log.collect("guests", guest.getUUID());
        if (log.get("guests") >= 10 && orders >= 50) IZAKAYA_LEGEND.grant(player);
    }

    public static void trade(ServerPlayer player, MerchantOffer offer) {
        TRADE.grant(player);
        if (offer.getResult().is(RDItemTags.COIN)) SELL.grant(player);
        var cost = offer.getCostA();
        if (cost.getCount() >= 16 && (cost.is(RDItemTags.COIN) || cost.is(RDItems.CHEQUE.asItem()))) SPLURGE.grant(player);
    }

    public static void merchant(ServerPlayer player, Entity seller, MerchantOffer offer) {
        talk(player, seller);
        if (!(seller instanceof MoonbowMerchant vendor) || offer.getResult().is(RDItemTags.COIN)) return;
        SHOPPING.grant(player);
        if (vendor.isBookseller() && offer.getResult().is(Items.ENCHANTED_BOOK)) BOOKSHOP.grant(player);
        var log = JourneyLog.of(player);
        if (log.collect("stalls", vendor.stall()) >= 3) COMPARE.grant(player);
        if (log.collect("vendors", vendor.stall() + "/" + vendor.isBookseller()) >= 8) MARKET_REGULAR.grant(player);
    }

    public static void shop(ServerPlayer player, Entity seller) {
        if (JourneyLog.of(player).collect("shops", seller.getUUID()) == 3) SHOPPING_STREET.grant(player);
    }

    public static void recruit(ServerPlayer player, Identifier role) {
        var log = JourneyLog.of(player);
        if (log.collect("companions", role) >= 5) FIVE_FRIENDS.grant(player);
        if (log.has("lost_to", role.getPath())) RECRUIT_RIVAL.grant(player);
        citizen(player);
    }

    public static void talk(ServerPlayer player, Entity resident) {
        HELLO.grant(player);
        var log = JourneyLog.of(player);
        if (log.get("contacts") < 5 && log.collect("contacts", resident.getUUID()) == 5) NEIGHBOURS.grant(player);
    }

    public static void flight(ServerPlayer player, double distance) {
        var log = JourneyLog.of(player);
        if (player.hasEffect(RDStatusEffects.TIPSY.builtInHolder())) DRUNK_FLIGHT.grant(player);
        if (distance > 0 && distance < 16 && log.get("flight") < 100000
                && log.add("flight", Math.round(distance * 100)) >= 100000) BROOM_MILE.grant(player);
        log.put("last_flight", player.level().getGameTime());
    }

    public static void citizen(ServerPlayer player) {
        var advancements = player.level().getServer().getAdvancements();
        for (var key : List.of(HANDYMAN.key, DIPLOMAT.key, RDBuiltInAdvancements.MAKE_FRIEND)) {
            var holder = advancements.get(key.identifier());
            if (holder == null || !player.getAdvancements().getOrStartProgress(holder).isDone()) return;
        }
        CITIZEN.grant(player);
    }
}
