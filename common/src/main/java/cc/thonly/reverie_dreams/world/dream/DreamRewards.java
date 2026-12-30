package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.item.prop.DreamCocoonItem;
import cc.thonly.reverie_dreams.item.prop.DreamMirrorItem;
import cc.thonly.reverie_dreams.item.prop.DreamSpoolItem;
import cc.thonly.reverie_dreams.item.prop.DreamStepItem;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

/** Physical loot remains shared. Each traveler can also learn the seal and claim a first step. */
public final class DreamRewards {
    private static final String ENHANCED = "ReverieNightmareSeal";
    private static final String PREFIX = "message.reverie_dreams.dream.";

    private DreamRewards() {}

    public static void initialize() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(DreamRewards::interact);
    }

    /** Called when the vanilla container still knows its pending loot table. */
    public static void unpack(ServerLevel level, Player opener, ResourceKey<LootTable> table) {
        if (!(opener instanceof ServerPlayer player) || player.isSpectator()
                || !level.dimension().equals(RDBuiltinLevels.DREAM_WORLD)) return;
        if (DreamChestLoot.NIGHTMARE.equals(table)) {
            learn(level, player);
        }
    }

    /** Observe the server slot across the click. Shift-click bypasses Slot.onTake in ChestMenu. */
    public static Runnable trackStep(Player user, AbstractContainerMenu menu, int slot) {
        if (!(user instanceof ServerPlayer player) || player.isSpectator()
                || !player.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                || !(menu instanceof ChestMenu chest) || slot < 0 || slot >= chest.getContainer().getContainerSize())
            return null;
        Container storage = chest.getContainer();
        if (!(storage instanceof ChestBlockEntity || storage instanceof CompoundContainer)) return null;
        ItemStack stack = storage.getItem(slot);
        if (!stack.is(RDItems.DREAM_STEP.asItem())) return null;
        var level = (ServerLevel) player.level();
        var hall = DreamLandmarks.at(level.getSeed(), player.blockPosition()).orElse(null);
        if (hall == null) return null;
        for (var site : hall.scene().lootChests().entrySet()) {
            if (!site.getValue().equals(DreamChestLoot.SANCTUARY)) continue;
            var pos = hall.origin().offset(site.getKey());
            if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof ChestBlockEntity main)) continue;
            if (storage != main && !(storage instanceof CompoundContainer pair && pair.contains(main)
                    && main.getItem(slot % main.getContainerSize()) == stack)) continue;
            int before = stack.getCount();
            return () -> {
                ItemStack after = storage.getItem(slot);
                if (!after.is(RDItems.DREAM_STEP.asItem()) || after.getCount() < before)
                    DreamRewardData.get(level).claimStep(player.getUUID());
            };
        }
        return null;
    }

    public static InteractionResult interact(Player user, InteractionHand hand, BlockPos pos, Direction side) {
        if (hand != InteractionHand.MAIN_HAND || user.isSpectator() || !user.isAlive()) return InteractionResult.PASS;
        var state = user.level().getBlockState(pos);
        if (state.is(Blocks.LODESTONE) && user.isShiftKeyDown() && user.getMainHandItem().is(RDItems.DREAM_COCOON.asItem())
                && user.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                && pos.equals(DreamArchipelagoLayout.stationLanding(0, 0).below())) {
            if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            var level = (ServerLevel) player.level();
            if (!player.mayInteract(level, pos) || player.distanceToSqr(pos.getCenter()) > 36) return InteractionResult.FAIL;
            if (!DreamRewardData.get(level).knowsSeal(player.getUUID())) {
                player.sendSystemMessage(Component.translatable(PREFIX + "seal_locked"));
                return InteractionResult.FAIL;
            }
            if (!GensokyoFeature.isEnabled() || level.getServer().getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA) == null) {
                player.sendSystemMessage(Component.translatable(PREFIX + "duel_unavailable"));
                return InteractionResult.FAIL;
            }
            // Same opt-in command as BossRoster.list. The arena owns eligibility, return and rewards.
            var accept = Component.literal(" [").append(Component.translatable(PREFIX + "duel_start")).append("]")
                    .withStyle(style -> style.withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent.RunCommand("/touhou challenge boss doremy_sweet")));
            player.sendSystemMessage(Component.translatable(PREFIX + "duel_offer").append(accept));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (state.is(Blocks.SMITHING_TABLE) && user.isShiftKeyDown()
                && user.getOffhandItem().is(RDItems.NIGHTMARE_CRYSTAL.asItem())) {
            String effect = effect(user.getMainHandItem());
            if (effect == null) return InteractionResult.PASS;
            if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            var level = (ServerLevel) player.level();
            if (!level.isLoaded(pos) || !player.mayInteract(level, pos)
                    || player.distanceToSqr(pos.getCenter()) > 36) return InteractionResult.FAIL;
            enhance(level, player, effect);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (!(user instanceof ServerPlayer player) || !state.is(Blocks.CHEST)
                || !user.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)) return InteractionResult.PASS;
        var level = (ServerLevel) player.level();
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || chest.getLootTable() != null
                || player.distanceToSqr(pos.getCenter()) > 36 || !player.mayInteract(level, pos)
                || ChestBlock.isChestBlockedAt(level, pos)) return InteractionResult.PASS;
        // An unpacked chest has lost its marker. Resolve only the two original, rotated sites.
        for (var site : DreamArchipelagoLayout.chestsInChunk(level.getSeed(), pos.getX() >> 4, pos.getZ() >> 4)) {
            if (!pos.equals(site.pos())) continue;
            if (site.table().equals(DreamChestLoot.NIGHTMARE)) {
                learn(level, player);
            } else if (site.table().equals(DreamChestLoot.SANCTUARY)) {
                return revisit(level, player, chest);
            }
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult revisit(ServerLevel level, ServerPlayer player, ChestBlockEntity chest) {
        var data = DreamRewardData.get(level);
        if (data.hasStep(player.getUUID())) return InteractionResult.PASS;
        if (hasStep(player.getInventory())) {
            data.claimStep(player.getUUID());
            return InteractionResult.PASS;
        }
        if (hasStep(chest)) return InteractionResult.PASS;
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
            player.sendSystemMessage(Component.translatable(PREFIX + "step_hint"));
            return InteractionResult.PASS;
        }
        if (player.getInventory().getFreeSlot() < 0) {
            player.sendSystemMessage(Component.translatable(PREFIX + "step_full"));
        } else if (player.addItem(RDItems.DREAM_STEP.toStack())) {
            data.claimStep(player.getUUID());
            player.sendSystemMessage(Component.translatable(PREFIX + "step_claimed"));
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean hasStep(Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).getItem() instanceof DreamStepItem) return true;
        }
        return false;
    }

    private static void learn(ServerLevel level, ServerPlayer player) {
        if (DreamRewardData.get(level).learnSeal(player.getUUID())) {
            player.sendSystemMessage(Component.translatable(PREFIX + "seal_learned"));
            player.sendSystemMessage(Component.translatable(PREFIX + "duel_hint"));
        }
    }

    private static String effect(ItemStack stack) {
        return switch (stack.getItem()) {
            case DreamSpoolItem ignored -> "twin";
            case DreamMirrorItem ignored -> "bridge";
            case DreamCocoonItem ignored -> "cocoon";
            case DreamStepItem ignored -> "echo";
            default -> null;
        };
    }

    private static void enhance(ServerLevel level, ServerPlayer player, String effect) {
        ItemStack item = player.getMainHandItem();
        if (!DreamRewardData.get(level).knowsSeal(player.getUUID())) {
            player.sendSystemMessage(Component.translatable(PREFIX + "seal_locked"));
        } else if (enhanced(item)) {
            player.sendSystemMessage(Component.translatable(PREFIX + "seal_" + effect));
        } else if (item.getCount() != 1) {
            player.sendSystemMessage(Component.translatable(PREFIX + "seal_single"));
        } else {
            Component lore = Component.translatable(PREFIX + "seal_" + effect);
            item.set(DataComponents.LORE, item.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).withLineAdded(lore));
            CustomData.update(DataComponents.CUSTOM_DATA, item, tag -> tag.putBoolean(ENHANCED, true));
            player.getOffhandItem().consume(1, player);
            player.sendSystemMessage(lore);
        }
    }

    public static boolean enhanced(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr(ENHANCED, false);
    }
}
