package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.item.RDGenbuItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuWorkplaces;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;

import java.util.Locale;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.GUILD;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.RESEARCH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.installed;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.matches;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.powered;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.Occasion;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.get;

public final class GenbuStation {
    private GenbuStation() {}
    public static void initialize() { InteractionEvent.RIGHT_CLICK_BLOCK.register(GenbuStation::interact); }

    static Component text(String key, Object... args) {
        return Component.translatable("genbu.reverie_dreams." + key, args);
    }

    static Component report(Occasion occasion) { return text(occasion.name().toLowerCase(Locale.ROOT)); }

    static InteractionResult interact(Player user, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || user.isSpectator() || !user.isAlive()
                || user.level().dimension() != RDBuiltinLevels.GENSOKYO) return InteractionResult.PASS;
        boolean guild = GUILD.equals(pos);
        if (!guild && !RESEARCH.equals(pos)) return InteractionResult.PASS;
        if (!matches(user.level(), pos, Blocks.LECTERN)
                || !matches(user.level(), pos.below(), guild ? Blocks.SPRUCE_PLANKS : Blocks.WAXED_CHISELED_COPPER)
                || user.level().getBlockState(pos).getValue(LecternBlock.HAS_BOOK)) return InteractionResult.PASS;
        if (!(user instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var level = p.level();
        if (!pos.closerToCenterThan(p.position(), 6) || !level.mayInteract(p, pos)
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                || !GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId())
                || !generator.mapData().anchors().contains(GenbuWorkplaces.MILL)) return InteractionResult.PASS;
        var data = get(level);
        var message = guild ? market(p, data, occasion(level)) : research(p, data);
        p.sendSystemMessage(message);
        return InteractionResult.SUCCESS_SERVER;
    }

    static Occasion occasion(ServerLevel level) { return Occasion.at(level.getSeed(), level.getOverworldClockTime()); }

    private static Component research(ServerPlayer p, GenbuIndustry data) {
        var member = data.member(p.getUUID());
        var hand = p.getMainHandItem();
        if (!installed(p.level()) || !powered(p.level())) return text("power");
        int score = SettlementLife.points(ResidentPrototype.get(p.level().getServer()).questProfile(p), "kappa");
        var next = member.study(score);
        if (next != member && hand.is(Items.AMETHYST_SHARD)) {
            hand.consume(1, p);
            data.save(p.getUUID(), next);
            return text("filed", next.tier());
        }
        return text("research", member.tier(), score, member.standingNeeded(),
                (member.trials() & GenbuIndustry.RANGE) != 0 ? "✓" : "—", (member.trials() & GenbuIndustry.SCAN) != 0 ? "✓" : "—");
    }

    static Component market(ServerPlayer p, GenbuIndustry data, Occasion event) {
        var hand = p.getMainHandItem();
        var member = data.member(p.getUUID());
        var stock = data.stock();
        long day = Math.floorDiv(p.level().getOverworldClockTime(), 24000);
        if (hand.is(Items.IRON_INGOT)) {
            if (stock.condition() < 80) {
                hand.consume(1, p);
                data.update(stock.serviced());
            }
            return text("service", data.stock().condition());
        }
        if (hand.is(RDIngredientItems.CUCUMBER.asItem())) {
            if (day <= member.filled()) return text("done");
            if (hand.getCount() < 4) return text("contract", 4, event.reward());
            var payment = new ItemStack(Items.COPPER_INGOT, event.reward());
            // Reserve a full empty slot. Inventory.add can otherwise accept only part of a stack.
            if (p.getInventory().getFreeSlot() < 0) return text("full");
            hand.consume(4, p);
            p.getInventory().placeItemBackInInventory(payment);
            data.save(p.getUUID(), member.delivered(day));
            data.update(stock.feed(4));
            return text("paid", event.reward());
        }
        if (hand.isEmpty() && !p.isShiftKeyDown()) {
            member = member.next();
            data.save(p.getUUID(), member);
        }
        var type = member.order();
        int price = event.price(type);
        var tool = new ItemStack(RDGenbuItems.CATALOG.get(type).asItem());
        var hint = Component.translatable(type.instructions());
        if (hand.is(Items.COPPER_INGOT) && hand.getCount() >= price && member.tier() >= type.tier && stock.goods() > 0) {
            if (p.getInventory().getFreeSlot() < 0) return text("full");
            var name = tool.getHoverName();
            hand.consume(price, p);
            data.update(stock.sold());
            p.getInventory().placeItemBackInInventory(tool);
            return text("order", name, hint);
        }
        p.sendSystemMessage(text("offer", tool.getHoverName(), price, stock.goods(), member.tier(), type.tier));
        p.sendSystemMessage(hint);
        p.sendSystemMessage(text("supply", stock.salvage(), stock.parts(), stock.assembled(), stock.checked(),
                stock.meals(), stock.condition()));
        if (day > member.filled()) p.sendSystemMessage(text("contract", 4, event.reward()));
        return Component.empty().append(report(event)).append("  ·  ").append(text("controls"));
    }
}
