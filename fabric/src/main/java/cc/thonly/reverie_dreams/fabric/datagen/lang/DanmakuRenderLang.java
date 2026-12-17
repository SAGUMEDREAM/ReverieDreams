package cc.thonly.reverie_dreams.fabric.datagen.lang;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

/** Owns the reversible sprite-renderer settings text in every shipped locale. */
public final class DanmakuRenderLang {
    private DanmakuRenderLang() {}

    public static void add(FabricLanguageProvider.TranslationBuilder builder, String locale) {
        String title, hint;
        switch (locale) {
            case "en_us" -> {
                title = "Sprite danmaku rendering (experimental)";
                hint = "Reduces sprite thickness. Disable to restore the existing renderer. Shader packs use the compatible renderer. Changes apply immediately.";
            }
            case "ja_jp" -> {
                title = "弾幕スプライト描画（試験的）";
                hint = "弾の厚みを簡略化します。無効で従来の描画に戻ります。シェーダー使用時は互換描画を使用。変更はすぐに反映されます。";
            }
            case "zh_tw" -> {
                title = "彈幕精靈渲染（實驗）";
                hint = "簡化彈幕側面厚度；關閉可恢復既有渲染。開啟光影時沿用相容渲染，修改立即生效。";
            }
            default -> {
                title = "弹幕精灵渲染（实验）";
                hint = "简化弹幕侧面厚度；关闭可恢复现有渲染。开启光影时沿用兼容渲染，修改立即生效。";
            }
        }
        builder.add("reverie_dreams.settings.client.sprite_renderer", title);
        builder.add("reverie_dreams.settings.client.sprite_renderer_hint", hint);
    }
}
