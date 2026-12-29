package cc.thonly.reverie_dreams.server.page;

import cc.thonly.reverie_dreams.server.page.GuidebookCanvas.Link;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Typeset the bundled guide on the server, before vanilla centers the dialog's rows. */
final class GuidebookLayout {
    private static final int WIDTH = 243;
    private static final int ROWS = 12;
    private static final Map<String, Map<String, String>> LANGUAGES = new ConcurrentHashMap<>();

    enum Kind { HEADING, BODY, PARAGRAPH, LINK, GAP }

    record Line(String text, Kind kind, @Nullable Link link) {
        Line(String text, Kind kind) {
            this(text, kind, null);
        }
    }

    private GuidebookLayout() {}

    private static Map<String, String> load(String locale) {
        String path = "/assets/reverie_dreams/lang/" + locale + ".json";
        try (var stream = GuidebookLayout.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing guide language " + path);
            Map<String, String> entries = new HashMap<>();
            Language.loadFromJson(stream, (key, value) -> {
                if (key.startsWith("reverie_dreams.page/") || key.startsWith("guidebook.reverie_dreams.")) {
                    entries.put(key, value);
                }
            });
            return Map.copyOf(entries);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<List<Line>> sheets(Identifier id, String language, List<Link> links) {
        String locale = switch (language) {
            case "zh_cn", "zh_tw", "ja_jp" -> language;
            default -> "en_us";
        };
        var entries = LANGUAGES.computeIfAbsent(locale, GuidebookLayout::load);
        var blocks = new ArrayList<List<Line>>();
        String content = entries.get(id.toLanguageKey() + ".content");
        for (String section : content.split("\n\n")) {
            var block = new ArrayList<Line>();
            for (String paragraph : section.split("\n")) {
                boolean heading = paragraph.startsWith("§6") && paragraph.endsWith("§r");
                var lines = wrap(heading ? paragraph.substring(2, paragraph.length() - 2) : paragraph);
                // Keep the heading and its first paragraph together, even on a continuation.
                if (block.size() > 1 && block.size() + lines.size() > ROWS) {
                    blocks.add(block);
                    block = new ArrayList<>();
                }
                for (int i = 0; i < lines.size(); i++) {
                    if (block.size() == ROWS) {
                        blocks.add(block);
                        block = new ArrayList<>();
                    }
                    Kind kind = heading ? Kind.HEADING : i == 0 && block.size() > 1 ? Kind.PARAGRAPH : Kind.BODY;
                    block.add(new Line(lines.get(i), kind));
                }
            }
            if (!block.isEmpty()) blocks.add(block);
        }
        if (!links.isEmpty()) {
            blocks.add(links.stream().map(link -> new Line(entries.getOrDefault(link.label(), link.label()),
                    Kind.LINK, link)).toList());
        }
        return paginate(blocks);
    }

    // First minimize page turns, then balance the whitespace across pages of the same article.
    private static List<List<Line>> paginate(List<List<Line>> blocks) {
        int n = blocks.size();
        int[] cost = new int[n + 1];
        int[] end = new int[n];
        for (int i = n - 1; i >= 0; i--) {
            cost[i] = Integer.MAX_VALUE;
            int left = ROWS;
            for (int j = i; j < n; j++) {
                left -= blocks.get(j).size() + (j == i ? 0 : 1);
                if (left < 0) break;
                int score = cost[j + 1] + n * ROWS * ROWS + left * left;
                if (score < cost[i]) {
                    cost[i] = score;
                    end[i] = j + 1;
                }
            }
        }
        List<List<Line>> sheets = new ArrayList<>();
        for (int i = 0; i < n; i = end[i]) {
            if (end[i] <= i) throw new IllegalArgumentException("Guide block exceeds sheet height");
            var sheet = new ArrayList<Line>();
            for (int j = i; j < end[i]; j++) {
                if (j > i) sheet.add(new Line("", Kind.GAP));
                sheet.addAll(blocks.get(j));
            }
            // Add breathing room only when every paragraph on this sheet can have it.
            for (Kind kind : List.of(Kind.PARAGRAPH, Kind.LINK)) {
                int gaps = (int) sheet.stream().filter(l -> l.kind() == kind).count() - (kind == Kind.LINK ? 1 : 0);
                if (gaps > 0 && sheet.size() + gaps <= ROWS) {
                    for (int j = sheet.size() - 1; j > 0; j--) {
                        if (sheet.get(j).kind() == kind && sheet.get(j - 1).kind() != Kind.GAP) {
                            sheet.add(j, new Line("", Kind.GAP));
                        }
                    }
                }
            }
            sheets.add(sheet);
        }
        return sheets;
    }

    // Vanilla 26.1.2 include/default, then include/unifont. Advances include the glyph gap.
    static int width(String text) {
        return text.codePoints().map(GuidebookLayout::advance).sum();
    }

    private static int advance(int c) {
        return switch (c) {
            case '!', '\'', ',', '.', ':', ';', 'i', '|', '·' -> 2;
            case 'l', 96 -> 3;
            case ' ', 'I', 't', '(', ')', '"', '*', '[', ']', '{', '}' -> 4;
            case 'k', 'f', '<', '>' -> 5;
            case '@', '~' -> 7;
            default -> c < 128 || c == 'é' ? 6 : c >= '①' && c <= '⑨' ? 10 : 9;
        };
    }

    // Penalize lonely last lines and breaks inside words or before closing punctuation.
    private static List<String> wrap(String text) {
        text = text.strip();
        int n = text.length();
        long[] cost = new long[n + 1];
        int[] end = new int[n];
        for (int i = n - 1; i >= 0; i--) {
            cost[i] = Long.MAX_VALUE;
            int used = 0;
            for (int j = i; j < n; j++) {
                char c = text.charAt(j);
                used += advance(c);
                if (used > WIDTH) break;
                if (c == ' ' || Character.isHighSurrogate(c)) continue;
                int next = j + 1;
                while (next < n && text.charAt(next) == ' ') next++;
                int spare = WIDTH - used;
                long score = cost[next] + WIDTH * WIDTH + spare * spare;
                if (next < n) {
                    char after = text.charAt(next);
                    if ("，。！？、：；」』）】.,!?;:ーっゃゅょッャュョ".indexOf(after) >= 0
                            || "「『（【".indexOf(c) >= 0
                            || (next == j + 1 && c < 256 && after < 256)) {
                        score += 100L * WIDTH * WIDTH;
                    } else if ("，。！？、：；,.!?".indexOf(c) >= 0) {
                        score -= 900;
                    }
                }
                if (score < cost[i]) {
                    cost[i] = score;
                    end[i] = next;
                }
            }
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < n; i = end[i]) {
            if (end[i] <= i) throw new IllegalArgumentException("Cannot wrap guide text: " + text);
            lines.add(text.substring(i, end[i]).strip());
        }
        return lines;
    }
}
