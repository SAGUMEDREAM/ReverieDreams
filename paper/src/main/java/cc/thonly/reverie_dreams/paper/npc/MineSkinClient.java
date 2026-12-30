package cc.thonly.reverie_dreams.paper.npc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

/** Serial MineSkin v2 queue client. No account changes, public gallery, redirects or file URLs. */
final class MineSkinClient implements AutoCloseable {
    private static final String ORIGIN = "https://api.mineskin.org/v2/";
    private static final int MAX_BODY = 128 * 1024;
    private static final int MAX_POLLS = 45;
    private final Exchange exchange;
    private final String apiKey;
    private volatile HttpClient client;
    private long nextSubmission;

    interface Exchange {
        Reply send(HttpRequest request) throws IOException, InterruptedException;
    }

    record Reply(int status, long retrySeconds, String body) {
        @Override public String toString() { return "MineSkin HTTP " + status; }
    }

    MineSkinClient() {
        this.apiKey = System.getenv("MINESKIN_API_KEY");
        this.exchange = this::send;
    }

    MineSkinClient(Exchange exchange) {
        this.apiKey = null;
        this.exchange = exchange;
    }

    private Reply send(HttpRequest request) throws IOException, InterruptedException {
        if (client == null) client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
        var result = client.send(request, HttpResponse.BodyHandlers.limiting(
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8), MAX_BODY));
        long retry = 0;
        try { retry = result.headers().firstValueAsLong("Retry-After").orElse(0); }
        catch (NumberFormatException ignored) { /* Some proxies return a date. Use the cooldown below. */ }
        return new Reply(result.statusCode(), retry, result.body());
    }

    private HttpRequest.Builder request(String path) {
        var builder = HttpRequest.newBuilder(URI.create(ORIGIN + path)).timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("User-Agent", "ReverieDreams-Paper/1.0 (Minecraft NPC skins)");
        if (apiKey != null && !apiKey.isBlank()) builder.header("Authorization", "Bearer " + apiKey.strip());
        return builder;
    }

    private HttpRequest upload(byte[] png, String variant) {
        String boundary = "Reverie" + UUID.randomUUID();
        String prefix = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"visibility\"\r\n\r\nunlisted\r\n"
                + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n" + variant + "\r\n"
                + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n";
        return request("queue").header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(prefix),
                        HttpRequest.BodyPublishers.ofByteArray(png),
                        HttpRequest.BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"))).build();
    }

    private static String identifier(JsonObject object, String key) throws IOException {
        String id = object.get(key).getAsString();
        if (!id.matches("[a-zA-Z0-9_-]{1,80}")) throw new IOException("Bad MineSkin identifier");
        return id;
    }

    private JsonObject response(HttpRequest request) throws IOException, InterruptedException {
        var reply = exchange.send(request);
        long delay = Math.clamp(reply.retrySeconds(), 0, 3600) * 1000;
        if (reply.status() == 429) delay = Math.max(60000, delay);
        if (reply.status() == 401 || reply.status() == 403) delay = Math.max(300000, delay);
        if (reply.status() >= 500) delay = Math.max(15000, delay);
        postpone(delay);
        JsonObject result;
        try {
            result = JsonParser.parseString(reply.body()).getAsJsonObject();
            var limits = result.getAsJsonObject("rateLimit");
            if (limits != null && limits.has("next")) {
                var next = limits.getAsJsonObject("next");
                if (next.has("relative")) postpone(next.get("relative").getAsLong());
            }
        } catch (RuntimeException malformed) {
            throw new IOException("Invalid MineSkin response (HTTP " + reply.status() + ")");
        }
        if ((reply.status() != 200 && reply.status() != 202)
                || result.has("success") && !result.get("success").getAsBoolean())
            throw new IOException("MineSkin HTTP " + reply.status());
        return result;
    }

    private void postpone(long millis) {
        nextSubmission = Math.max(nextSubmission, System.currentTimeMillis() + Math.clamp(millis, 0, 3600000));
    }

    long delayMillis() { return Math.max(0, nextSubmission - System.currentTimeMillis()); }

    /** Runs on the single signing worker. The caller retains and wipes the image array. */
    SkinTexture sign(byte[] png, String variant) throws IOException, InterruptedException {
        if (!"slim".equals(variant) && !"classic".equals(variant)) throw new IOException("Invalid arm model");
        if (delayMillis() > 0) throw new IOException("MineSkin on cooldown");
        try {
            postpone(3000);
            var response = response(upload(png, variant));
            long deadline = System.nanoTime() + Duration.ofSeconds(75).toNanos();
            String jobId = null;
            for (int poll = 0; !response.has("skin") || response.get("skin").isJsonNull(); poll++) {
                if (poll >= MAX_POLLS || System.nanoTime() >= deadline) throw new IOException("MineSkin job timeout");
                var job = response.getAsJsonObject("job");
                String id = identifier(job, "id");
                if (jobId != null && !jobId.equals(id)) throw new IOException("Different MineSkin job");
                jobId = id;
                String status = job.get("status").getAsString();
                if ("completed".equals(status)) {
                    response = response(request("skins/" + identifier(job, "result")).GET().build());
                    break;
                }
                if (!("waiting".equals(status) || "processing".equals(status) || "pending".equals(status)
                        || "queued".equals(status) || "active".equals(status)))
                    throw new IOException("MineSkin job failed");
                Thread.sleep(1100);
                response = response(request("queue/" + id).GET().build());
            }
            var skin = response.getAsJsonObject("skin");
            return SkinTexture.parse(skin.getAsJsonObject("texture").getAsJsonObject("data"), variant);
        } catch (RuntimeException malformed) {
            throw new IOException("Unusable MineSkin response");
        }
    }

    @Override public void close() {
        var http = client;
        if (http != null) http.shutdownNow();
    }
}
