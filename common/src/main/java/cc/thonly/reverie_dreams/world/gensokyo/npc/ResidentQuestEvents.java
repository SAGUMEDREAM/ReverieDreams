package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;

/** Adapters call this only after a server-authoritative action succeeds. */
public final class ResidentQuestEvents {
    private ResidentQuestEvents() {}

    public static void report(ServerPlayer player, ResidentQuest.Event event, Identifier target, int amount) {
        report(player, event, target, amount, ResidentQuestCheck.Snapshot.capture(player));
    }
    public static void report(ServerPlayer player, ResidentQuest.Event event, Identifier target, int amount, ResidentQuestCheck.Snapshot snapshot) {
        if (amount <= 0 || !player.level().getServer().isSameThread()) return;
        ResidentPrototype.get(player.level().getServer()).record(player, event, snapshot.with(java.util.Map.of(ResidentQuestCounter.TARGET, target.toString()), java.util.Map.of()),
                count -> count.matches(target) ? amount : 0);
    }
    public static void item(ServerPlayer player, ResidentQuest.Event event, ItemStack result, int amount) {
        if (amount <= 0 || result.isEmpty() || !player.level().getServer().isSameThread()) return;
        ResidentPrototype.get(player.level().getServer()).record(player, event, ResidentQuestCheck.Snapshot.capture(player).with(java.util.Map.of(ResidentQuestCounter.TARGET, BuiltInRegistries.ITEM.getKey(result.getItem()).toString()), java.util.Map.of()),
                count -> count.matches(result.getItem().builtInRegistryHolder()) ? amount : 0);
    }
    public static void harvested(ServerPlayer player, BlockState state) {
        if (!player.level().getServer().isSameThread()) return;
        ResidentPrototype.get(player.level().getServer()).record(player, ResidentQuest.Event.HARVEST,
                ResidentQuestCheck.Snapshot.capture(player).with(java.util.Map.of(ResidentQuestCounter.TARGET, BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()), java.util.Map.of()), count -> (count.tag()
                        ? state.is(TagKey.create(Registries.BLOCK, count.target()))
                        : count.matches(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) ? 1 : 0);
    }
    public static void traded(ServerPlayer player, net.minecraft.world.item.trading.MerchantOffer offer, int uses) {
        item(player, ResidentQuest.Event.BUY, offer.getResult(), Math.multiplyExact(offer.getResult().getCount(), uses));
        item(player, ResidentQuest.Event.SELL, offer.getCostA(), Math.multiplyExact(offer.getCostA().getCount(), uses));
        item(player, ResidentQuest.Event.SELL, offer.getCostB(), Math.multiplyExact(offer.getCostB().getCount(), uses));
    }
    public static boolean cooked(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos position,
                                 java.util.UUID owner, ItemStack output) {
        return cooked(level.getServer(), owner, output, ResidentQuestCheck.Snapshot.capture(level, position));
    }
    public static boolean cooked(net.minecraft.server.MinecraftServer server, java.util.UUID owner, ItemStack output, ResidentQuestCheck.Snapshot snapshot) {
        return ResidentPrototype.get(server).recordOffline(owner, ResidentQuest.Event.COOK,
                snapshot.with(java.util.Map.of(ResidentQuestCounter.TARGET, BuiltInRegistries.ITEM.getKey(output.getItem()).toString()), java.util.Map.of()),
                count -> count.matches(output.getItem().builtInRegistryHolder()) ? output.getCount() : 0);
    }
}
