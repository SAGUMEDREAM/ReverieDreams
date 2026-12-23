package cc.thonly.reverie_dreams.config;

import cc.thonly.reverie_dreams.ReverieDreamsConfiguration;
import cc.thonly.reverie_dreams.ai.AIHttpClient;
import com.google.gson.JsonObject;

import java.net.URI;
import java.util.Map;

/** Maps the nested server-only document onto the existing request settings. */
final class AIConfig {
    static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry("enableAIReplacesGeneralChat", "enabled"),
            Map.entry("apiUrl", "provider.apiUrl"),
            Map.entry("apiKey", "provider.apiKey"),
            Map.entry("aiProxyUrl", "provider.proxyUrl"),
            Map.entry("model", "provider.model"),
            Map.entry("chatType", "provider.type"),
            Map.entry("temperature", "generation.temperature"),
            Map.entry("maxTokens", "generation.maxTokens"),
            Map.entry("maxChatHistory", "generation.maxChatHistory"),
            Map.entry("aiDailyRequests", "limits.dailyRequests"),
            Map.entry("aiPlayerDailyRequests", "limits.playerDailyRequests"),
            Map.entry("aiBackgroundDailyRequests", "limits.backgroundDailyRequests"),
            Map.entry("aiDailyTokenBudget", "limits.dailyTokenBudget"),
            Map.entry("aiPlayerDailyTokenBudget", "limits.playerDailyTokenBudget"));

    static JsonObject export(JsonObject flat) {
        JsonObject doc = new JsonObject();
        doc.addProperty("configVersion", 1);
        PATHS.forEach((key, path) -> {
            int dot = path.indexOf('.');
            if (dot < 0) doc.add(path, flat.get(key));
            else {
                String section = path.substring(0, dot);
                if (!doc.has(section)) doc.add(section, new JsonObject());
                doc.getAsJsonObject(section).add(path.substring(dot + 1), flat.get(key));
            }
        });
        return doc;
    }

    static void read(JsonObject doc, JsonObject flat) {
        PATHS.forEach((key, path) -> {
            int dot = path.indexOf('.');
            String section = dot < 0 ? "" : path.substring(0, dot);
            if (dot >= 0 && !doc.has(section)) return;
            JsonObject group = dot < 0 ? doc : doc.getAsJsonObject(section);
            String name = path.substring(dot + 1);
            if (group.has(name)) ConfigFiles.copy(group.get(name), flat, key, "ai.json/" + path);
        });
    }

    static void validate(ReverieDreamsConfiguration c) {
        try {
            if (c.enableAIReplacesGeneralChat || !c.apiUrl.isBlank()) {
                URI uri = URI.create(c.apiUrl);
                if (uri.getHost() == null || uri.getUserInfo() != null ||
                        !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())))
                    throw new IllegalArgumentException();
            }
        } catch (RuntimeException e) { throw new ConfigFiles.Invalid("ai.json/provider.apiUrl"); }
        try { AIHttpClient.Settings.parse(c.aiProxyUrl); }
        catch (RuntimeException e) { throw new ConfigFiles.Invalid("ai.json/provider.proxyUrl"); }
        if (c.enableAIReplacesGeneralChat && (c.chatType.isBlank() || c.model.isBlank()))
            throw new ConfigFiles.Invalid("ai.json/provider.type, model");
        if (!Double.isFinite(c.temperature) || c.temperature < 0 || c.temperature > 2)
            throw new ConfigFiles.Invalid("ai.json/generation.temperature");
        if (c.maxTokens <= 0 || c.maxChatHistory < 0)
            throw new ConfigFiles.Invalid("ai.json/generation.maxTokens, maxChatHistory");
        if (c.aiDailyRequests < 0 || c.aiPlayerDailyRequests < 0 || c.aiBackgroundDailyRequests < 0
                || c.aiDailyTokenBudget < 0 || c.aiPlayerDailyTokenBudget < 0)
            throw new ConfigFiles.Invalid("ai.json/limits");
    }
}
