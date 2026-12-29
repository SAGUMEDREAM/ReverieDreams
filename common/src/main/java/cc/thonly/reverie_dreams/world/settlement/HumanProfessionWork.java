package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.inventory.NPCWorkInventory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shared eligibility and cargo conversion; props are never counted as raw materials. */
public final class HumanProfessionWork {
    private HumanProfessionWork() {}

    static HumanEconomyData.Account account(HumanEntity human) {
        if (!(human.level() instanceof ServerLevel level)) return null;
        var data = HumanEconomy.existing(level);
        return data == null ? null : data.account(human.getUUID());
    }

    static boolean ready(HumanEntity human) {
        var account = account(human);
        return account != null && !account.retired() && !human.isChild() && human.isAlive()
                && !human.isTame() && !human.isSleeping() && !human.isLeashed() && !human.isPassenger()
                && human.residenceBed() != null && !SettlementPilotData.hasAssignment(human)
                && human.residenceLeisure() == null
                && HumanEconomy.ready(human) && human.economy().visit() == null
                && human.getFoodData().getNutrition() > 3 && HumanEconomy.working(human);
    }

    public static boolean rawFish(ItemStack stack) {
        // Pufferfish/tropical fish and fishing treasure must never become edible salmon.
        return stack.is(Items.SALMON) || stack.is(Items.COD);
    }

    static int fishCount(HumanEntity human) {
        int count = 0;
        for (int i = 0; i < NPCWorkInventory.CARGO_SIZE; i++) {
            var stack = human.getInventory().getItem(i);
            if (rawFish(stack)) count += stack.getCount();
        }
        return count;
    }

    static int cookFish(HumanEntity human, HumanEconomyData data) {
        int cooked = data.cookFish(human.getUUID(), fishCount(human));
        int remaining = cooked;
        for (int i = 0; remaining > 0 && i < NPCWorkInventory.CARGO_SIZE; i++) {
            var stack = human.getInventory().getItem(i);
            if (!rawFish(stack)) continue;
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take); remaining -= take;
        }
        if (cooked > 0) human.getInventory().setChanged();
        return cooked;
    }

    static boolean processor(HumanEconomyData.Profession job) {
        return switch (job) {
            case BAKER, TOFU_MAKER, PAPERMAKER, SCRIBE, CHARCOAL_BURNER, TANNER, SPINNER -> true;
            default -> false;
        };
    }

    static boolean material(HumanEconomyData.Profession job, ItemStack stack) {
        return switch (job) {
            case FORESTER -> stack.is(ItemTags.LOGS);
            case BAMBOO_CUTTER -> stack.is(Items.BAMBOO);
            case HUNTER -> stack.is(Items.RABBIT_HIDE);
            case SHEPHERD -> stack.is(ItemTags.WOOL);
            default -> false;
        };
    }

    static int depositCargo(HumanEntity human, HumanEconomyData data, HumanEconomyData.Profession job) {
        for (int i = 0; i < NPCWorkInventory.CARGO_SIZE; i++) {
            var stack = human.getInventory().getItem(i);
            if (!material(job, stack)) continue;
            int moved = data.deposit(human.getUUID(), job.product(), stack.getCount());
            stack.shrink(moved);
            if (moved > 0) human.getInventory().setChanged();
            return moved;
        }
        return 0;
    }
}
