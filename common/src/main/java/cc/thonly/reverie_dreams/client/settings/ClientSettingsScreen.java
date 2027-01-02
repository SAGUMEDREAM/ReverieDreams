package cc.thonly.reverie_dreams.client.settings;

import cc.thonly.reverie_dreams.client.audio.fumo.FumoAudioScreen;
import cc.thonly.reverie_dreams.client.audio.radio.RadioScreen;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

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
        var options = DanmakuRenderOptions.current();
        rendering.addEntry(entries.startEnumSelector(Component.translatable("reverie_dreams.combat.camera"),
                        DanmakuRenderOptions.LockCamera.class, options.lockCamera())
                .setDefaultValue(DanmakuRenderOptions.LockCamera.FREE)
                .setEnumNameProvider(mode -> Component.translatable("reverie_dreams.combat.camera."
                        + mode.name().toLowerCase(Locale.ROOT)))
                .setTooltip(Component.translatable("reverie_dreams.combat.camera.hint"))
                .setSaveConsumer(value -> options.lockCamera = value).build());
        rendering.addEntry(entries.startBooleanToggle(Component.translatable("reverie_dreams.combat.motion"),
                        options.cameraMotion).setDefaultValue(true)
                .setSaveConsumer(value -> options.cameraMotion = value).build());
        rendering.addEntry(entries.startBooleanToggle(Component.translatable("reverie_dreams.combat.flash"),
                        options.flashes).setDefaultValue(true)
                .setSaveConsumer(value -> options.flashes = value).build());
        rendering.addEntry(entries.startBooleanToggle(Component.translatable("reverie_dreams.combat.trails"),
                        options.threats).setDefaultValue(true)
                .setSaveConsumer(value -> options.threats = value).build());
        rendering.addEntry(entries.startBooleanToggle(Component.translatable("reverie_dreams.combat.focus"),
                        options.fadePlayer).setDefaultValue(true)
                .setSaveConsumer(value -> options.fadePlayer = value).build());
        rendering.addEntry(entries.startIntSlider(Component.translatable("reverie_dreams.combat.friendly"),
                        options.friendlyVisibility, 10, 100).setDefaultValue(65)
                .setSaveConsumer(value -> options.friendlyVisibility = value).build());
        return builder.setSavingRunnable(DanmakuRenderOptions::save).build();
    }
}
