package cc.thonly.reverie_dreams.client.settings;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public final class ReverieSettingsScreen extends SettingsMenuScreen {
    public ReverieSettingsScreen(Screen parent) {
        super(parent, "reverie_dreams.settings.title");
    }

    @Override
    protected void addOptions() {
        boolean local = minecraft.level == null || minecraft.hasSingleplayerServer();
        boolean canEdit = minecraft.player != null && minecraft.player.permissions()
                .hasPermission(Permissions.COMMANDS_GAMEMASTER);
        addAction(Component.translatable("reverie_dreams.settings.client"), "reverie_dreams.settings.client.scope", () ->
                minecraft.setScreen(ClientSettingsScreen.create(this)));
        addAction(Component.translatable(canEdit ? "reverie_dreams.settings.rules" : "reverie_dreams.settings.guide"),
                canEdit ? "reverie_dreams.settings.rules.scope" : "reverie_dreams.settings.guide.scope", () -> {
            var connection = minecraft.getConnection();
            if (connection != null && minecraft.player != null
                    && minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                minecraft.setScreen(new ReverieRulesScreen(connection, this));
            } else {
                minecraft.setScreen(ReverieRulesScreen.guide(this));
            }
        });
        if (local) {
            addAction(Component.translatable("reverie_dreams.settings.general"), "reverie_dreams.settings.general.scope", () ->
                    minecraft.setScreen(LocalSettingsScreen.create(this)));
        }
    }
}
