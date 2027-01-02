package cc.thonly.reverie_dreams.client.settings;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.InWorldGameRulesScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.gamerules.GameRule;

import java.util.LinkedHashMap;
import java.util.Map;

/** Use vanilla permission changes, initial values, validation and delta packets. */
final class ReverieRulesScreen extends InWorldGameRulesScreen {
    private final Screen parentScreen;

    ReverieRulesScreen(ClientPacketListener connection, Screen parent) {
        super(connection, ignored -> Minecraft.getInstance().setScreen(parent), parent);
        this.parentScreen = parent;
    }

    @Override
    public void onGameRuleValuesUpdated(Map<ResourceKey<GameRule<?>>, String> values) {
        var filtered = new LinkedHashMap<ResourceKey<GameRule<?>>, String>();
        values.forEach((key, value) -> {
            if (key.identifier().getNamespace().equals(ReverieDreams.MOD_ID)
                    && BuiltInRegistries.GAME_RULE.containsKey(key.identifier())) filtered.put(key, value);
        });
        if (filtered.isEmpty()) {
            minecraft.setScreen(guide(parentScreen));
            return;
        }
        super.onGameRuleValuesUpdated(filtered);
    }

    // A server can omit these rules. Never present local defaults as the live state.
    static Screen guide(Screen parent) {
        return new SettingsMenuScreen(parent, "reverie_dreams.settings.guide") {
            @Override
            protected void addOptions() {
                addExplanation("reverie_dreams.settings.guide.note");
                for (var rule : BuiltInRegistries.GAME_RULE) {
                    if (!ReverieDreams.MOD_ID.equals(rule.getIdentifier().getNamespace())) continue;
                    var value = rule.defaultValue() instanceof Boolean flag
                            ? Component.translatable(flag ? "options.on" : "options.off")
                            : Component.literal(rule.defaultValue().toString());
                    var name = Component.translatable(rule.getDescriptionId()).withStyle(ChatFormatting.GOLD);
                    addText(name.append("  ").append(value.copy().withStyle(ChatFormatting.WHITE)));
                    addExplanation(rule.getDescriptionId() + ".description");
                }
            }
        };
    }
}
