package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.UUID;

/** Keep translated labels separate from server commands and single-use dialogue actions. */
final class ChallengeText {
    private ChallengeText() {}

    static MutableComponent message(String key, Object... arguments) {
        return Component.translatable("challenge.reverie_dreams." + key, arguments);
    }

    static MutableComponent difficulty(BossPlan.Difficulty tier) {
        return Component.translatableWithFallback("options.difficulty." + tier.id,
                tier == BossPlan.Difficulty.LUNATIC ? "Lunatic" : tier.id);
    }

    static Component preparing(Component site) {
        return message("arena.preparing", site).append(command(message("arena.cancel"), "leave"));
    }

    static MutableComponent duel(BossPlan plan) {
        return message("arena.duel", plan.bars().size(), difficulty(plan.difficulty()), plan.entry().name());
    }

    static Component command(Component label, String action) {
        return Component.literal(" [").append(label).append("]").withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent.RunCommand("/touhou challenge " + action)));
    }

    static CompoundTag prompt(UUID token, String action) {
        var tag = new CompoundTag();
        tag.putString("boss_prompt", token.toString());
        tag.putString("action", action);
        return tag;
    }
}
