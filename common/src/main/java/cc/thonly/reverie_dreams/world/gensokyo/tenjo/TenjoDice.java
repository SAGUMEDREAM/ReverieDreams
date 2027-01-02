package cc.thonly.reverie_dreams.world.gensokyo.tenjo;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.elements.GuiElement;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/** The dice and buttons are display slots. A hand belongs only to the open menu. */
public final class TenjoDice extends SimpleGui {
    private static final int RESULT = 31;
    private static final int AGAIN = 49;
    private final TenjoHouse house;
    private Roll roll;
    private boolean answered;

    enum Guess {
        EVEN(38, "even"), ODD(40, "odd"), UNKNOWN(42, "unknown");

        final int slot;
        final String key;

        Guess(int slot, String key) {
            this.slot = slot;
            this.key = key;
        }
    }

    record Roll(int first, int second, int third) {
        static Roll deal(RandomSource random) {
            return new Roll(random.nextInt(6) + 1, random.nextInt(6) + 1, random.nextInt(6) + 1);
        }

        Guess solution() {
            // Two dice always share a parity. Their sum is even, so odd can never be certain.
            return first % 2 == second % 2 && second % 2 == third % 2 ? Guess.EVEN : Guess.UNKNOWN;
        }

        static int pips(int face) {
            return switch (face) {
                case 1 -> 0b000_010_000;
                case 2 -> 0b100_000_001;
                case 3 -> 0b100_010_001;
                case 4 -> 0b101_000_101;
                case 5 -> 0b101_010_101;
                case 6 -> 0b101_101_101;
                default -> throw new IllegalArgumentException("Invalid die face " + face);
            };
        }
    }

    public static InteractionResult interact(Player user, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || !user.getMainHandItem().isEmpty() || user.isShiftKeyDown()
                || !user.isAlive() || user.isSpectator() || !GensokyoWorlds.isGensokyo(user.level()))
            return InteractionResult.PASS;
        for (TenjoHouse house : TenjoHouse.values()) {
            if (!house.table().equals(pos)) continue;
            if (!user.level().getBlockState(pos).is(TenjoHouse.TABLE)) return InteractionResult.PASS;
            if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
            if (player.containerMenu != player.inventoryMenu || !canReach(player, house)) return InteractionResult.PASS;
            if (TenjoHouse.open(player.level()) != house) {
                var next = TenjoHouse.next(player.level());
                long wait = TenjoHouse.untilOpening(player.level());
                var table = next.table();
                player.sendSystemMessage(wait == 0
                        ? text("active", next.label(), table.getX(), table.getZ())
                        : text("closed", next.label(), table.getX(), table.getZ(), wait));
            } else if (!new TenjoDice(player, house).open()) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    private static boolean canReach(ServerPlayer player, TenjoHouse house) {
        return !player.hasDisconnected() && player.isAlive() && !player.isSpectator()
                && house.table().closerToCenterThan(player.position(), 6) && house.present(player.level())
                && player.level().mayInteract(player, house.table());
    }

    private TenjoDice(ServerPlayer player, TenjoHouse house) {
        super(MenuType.GENERIC_9x6, player, false);
        this.house = house;
        setLockPlayerInventory(true);
        deal();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("tenjo.reverie_dreams." + key, args);
    }

    private void deal() {
        answered = false;
        roll = Roll.deal(player.getRandom());
        die(0, roll.first(), Items.WHITE_CONCRETE);
        die(3, roll.second(), Items.LIGHT_BLUE_CONCRETE);
        die(6, roll.third(), Items.WHITE_CONCRETE);
        setSlot(RESULT, new GuiElementBuilder(Items.BOOK).setItemName(text("dice.title")));
        for (Guess guess : Guess.values()) {
            Item icon = switch (guess) {
                case EVEN -> Items.LIME_DYE;
                case ODD -> Items.ORANGE_DYE;
                case UNKNOWN -> Items.SPYGLASS;
            };
            setSlot(guess.slot, new GuiElementBuilder(icon).setItemName(text("dice." + guess.key)));
        }
        clearSlot(AGAIN);
        setTitle(text("dice.title"));
    }

    private void die(int column, int face, Item background) {
        int mask = Roll.pips(face);
        var label = Component.literal(Integer.toString(face));
        for (int i = 0; i < 9; i++) {
            Item item = (mask & (1 << i)) == 0 ? background : Items.INK_SAC;
            setSlot(column + i / 3 * 9 + i % 3, new GuiElementBuilder(item).setItemName(label));
        }
    }

    private void reveal(Guess choice) {
        answered = true;
        var solution = roll.solution();
        boolean correct = choice == solution;
        var title = Component.literal(correct ? "✓ " : "✗ → ").append(text("dice." + solution.key))
                .withStyle(correct ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_RED);
        var sums = List.of(sum(roll.first(), roll.second()), sum(roll.first(), roll.third()),
                sum(roll.second(), roll.third()));
        setSlot(solution.slot, new GuiElementBuilder(Items.LIME_STAINED_GLASS_PANE)
                .setItemName(text("dice." + solution.key)).setLore(sums).glow());
        if (!correct) {
            setSlot(choice.slot, new GuiElementBuilder(Items.RED_STAINED_GLASS_PANE)
                    .setItemName(text("dice." + choice.key)).setLore(sums));
        }
        setSlot(RESULT, new GuiElementBuilder(correct ? Items.EMERALD : Items.REDSTONE)
                .setItemName(title).setLore(sums));
        setSlot(AGAIN, new GuiElementBuilder(Items.CLOCK).setItemName(text("dice.again")).setLore(sums));
        setTitle(title);
    }

    private static Component sum(int first, int second) {
        return Component.literal(first + " + " + second + " = " + (first + second));
    }

    private boolean valid() {
        return isOpen() && canReach(player, house) && TenjoHouse.open(player.level()) == house;
    }

    @Override
    public void onTick() {
        super.onTick();
        if (!valid()) close();
    }

    @Override
    public boolean onClick(int index, ClickType type, ContainerInput action, GuiElement element) {
        if (action != ContainerInput.PICKUP || element == null) return false;
        if (!valid()) {
            close();
        } else if (answered) {
            if (index == AGAIN) deal();
        } else {
            for (Guess guess : Guess.values()) {
                if (index == guess.slot) reveal(guess);
            }
        }
        return false;
    }
}
