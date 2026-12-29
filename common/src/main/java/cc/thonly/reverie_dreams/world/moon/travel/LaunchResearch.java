package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Only the matching delivery takes priority over the normal resident dialogue. */
public final class LaunchResearch {
    private static final String COIL = "reverie_dreams.launch.coil";
    private static final String CELL = "reverie_dreams.launch.cell";

    private LaunchResearch() {}

    public static boolean interact(ServerPlayer player, Identifier role, Identifier site) {
        if (!site.equals(GensokyoLandmarkKeys.HOUSE_OF_ETERNITY.identifier())
                || !GensokyoWorlds.isGensokyo(player.level()) || player.isSpectator()) return false;
        var held = player.getMainHandItem();
        boolean lab = role.equals(ReverieDreams.id("erin"));
        if (lab && held.is(Items.PAPER)) {
            if (!player.entityTags().contains(CELL) && !player.entityTags().contains(COIL)) {
                if (!player.addTag(COIL)) return false;
                held.consume(1, player);
            }
        } else if (role.equals(ReverieDreams.id("reisen")) && player.entityTags().contains(COIL)
                && held.is(RDItems.LUNAR_SIGNAL_COIL.asItem())) {
            if (!player.addTag(CELL)) return false;
            player.removeTag(COIL);
            held.consume(1, player);
        } else if (lab && player.entityTags().contains(CELL) && held.is(RDItems.LUNAR_POWER_CELL.asItem())) {
            player.removeTag(CELL);
            held.consume(1, player);
            var plans = new ItemStack(RDItems.LANDER_PLANS.asItem());
            if (!player.addItem(plans)) player.drop(plans, false);
            player.sendSystemMessage(Component.translatable("travel.reverie_dreams.plans"), false);
            return true;
        } else return false;
        player.sendSystemMessage(Component.translatable(player.entityTags().contains(CELL)
                ? "travel.reverie_dreams.cell" : "travel.reverie_dreams.coil"), false);
        return true;
    }
}
