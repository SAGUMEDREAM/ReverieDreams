package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ChallengeTextTest {
    @Test
    void invitationPreservesCommandAndColor() {
        var token = UUID.randomUUID();
        var link = ChallengeText.command(message("party.join"), "stage party join " + token);
        assertEquals(new ClickEvent.RunCommand("/touhou challenge stage party join " + token), link.getStyle().getClickEvent());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.AQUA), link.getStyle().getColor());
    }

    @Test
    void dialogueKeepsActionAndSessionToken() {
        var token = UUID.randomUUID();
        var payload = new CompoundTag();
        payload.putString("boss_prompt", token.toString());
        payload.putString("action", "party");
        assertEquals(payload, ChallengeText.prompt(token, "party"));
    }
}
