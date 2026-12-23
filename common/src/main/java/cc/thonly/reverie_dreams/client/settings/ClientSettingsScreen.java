package cc.thonly.reverie_dreams.client.settings;

import cc.thonly.reverie_dreams.client.audio.fumo.FumoAudioScreen;
import cc.thonly.reverie_dreams.client.audio.radio.RadioScreen;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Navigation pages contain no editable draft; each destination owns its save behavior. */
final class ClientSettingsScreen extends SettingsMenuScreen {
    private ClientSettingsScreen(Screen parent) {
        super(parent, "reverie_dreams.settings.client");
    }

    static Screen create(Screen parent) {
        return new ClientSettingsScreen(parent);
    }

    @Override
    protected void addOptions() {
        addHeading("reverie_dreams.settings.client.rendering");
        addAction(Component.translatable("reverie_dreams.settings.client.danmaku"), () ->
                minecraft.setScreen(rendering(this)));
        addHeading("reverie_dreams.settings.client.audio");
        addAction(Component.translatable("reverie_dreams.fumo.audio.title"), () ->
                minecraft.setScreen(new FumoAudioScreen(this)));
        addAction(RadioScreen.text("title"), () -> minecraft.setScreen(new RadioScreen(this)));
    }

    private static Screen rendering(Screen parent) {
        var title = Component.translatable("reverie_dreams.settings.client.danmaku");
        var builder = ConfigBuilder.create().setParentScreen(parent).setTitle(title);
        var entries = builder.entryBuilder();
        var rendering = builder.getOrCreateCategory(title);
        rendering.addEntry(entries.startBooleanToggle(
                        Component.translatable("reverie_dreams.settings.client.batched_orbs"),
                        DanmakuRenderOptions.batchOrbs())
                .setDefaultValue(true)
                .setSaveConsumer(DanmakuRenderOptions::setBatchOrbs).build());
        rendering.addEntry(entries.startBooleanToggle(
                        Component.translatable("reverie_dreams.settings.client.sprite_renderer"),
                        DanmakuRenderOptions.spriteRenderingPreference())
                .setTooltip(Component.translatable("reverie_dreams.settings.client.sprite_renderer_hint"))
                .setDefaultValue(true)
                .setSaveConsumer(DanmakuRenderOptions::setSpriteRendering).build());
        return builder.build();
    }
}
