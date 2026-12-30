package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.data.danmaku.spellcard.KeyframeRange;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.item.danmaku.PatternItems;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import cc.thonly.reverie_dreams.paper.spellcard.PatternLibrary;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.DyedItemColor;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static cc.thonly.reverie_dreams.smoke.SmokeProbe.matches;

/** Compare Common's catalogue with its original item dispatch inside the mapped Paper process. */
final class PatternPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final boolean restart;
    private final ProbeActions actions;
    private final Runnable done;
    private final Map<Identifier, Identifier> art = new HashMap<>();
    private final Set<Identifier> groups = new HashSet<>();
    private final Set<String> types = new TreeSet<>();
    private final Map<String, Integer> features = new TreeMap<>();
    private int index;

    PatternPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
        try (var reader = new InputStreamReader(Objects.requireNonNull(plugin.getResource("upstream/spellcard.json")),
                StandardCharsets.UTF_8)) {
            var selector = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("model");
            for (var element : selector.getAsJsonArray("cases")) {
                var entry = element.getAsJsonObject();
                var id = Identifier.parse(entry.get("when").getAsString());
                var model = Identifier.parse(entry.getAsJsonObject("model").get("model").getAsString());
                if (art.put(id, Identifier.fromNamespaceAndPath(model.getNamespace(),
                        model.getPath().substring("item/".length()))) != null) throw new AssertionError("Duplicate art " + id);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void start() {
        check(art.size() == TouhouSpells.catalog().size() && !art.isEmpty(), "complete upstream catalogue " + art.size());
        check(PatternItems.pattern(CraftEngineItems.byId(PatternItems.CARD).buildBukkitItem()) == null,
                "blank card has no pattern");
        check(PatternItems.pattern(CraftEngineItems.byId(PatternItems.TECHNIQUE).buildBukkitItem()) == null,
                "blank technique has no pattern");
        player.getInventory().setHeldItemSlot(4);
        actions.arrive(this::batch);
    }

    private void batch() {
        var catalogue = TouhouSpells.catalog();
        int to = Math.min(index + 32, catalogue.size());
        for (; index < to; index++) {
            var spell = catalogue.get(index);
            var id = spell.id();
            var pattern = PatternLibrary.find(id);
            if (!art.containsKey(id) || pattern.isPresent() != (spell.patternFactory() != null)) {
                throw new AssertionError("Factory/selector mismatch at " + id);
            }
            if (pattern.isEmpty()) {
                try {
                    PatternItems.create(id);
                    throw new AssertionError("Issued catalogue-only card " + id);
                } catch (IllegalArgumentException expected) {
                    continue;
                }
            }
            var actual = pattern.get();
            if (!TouhouSpells.isBuiltin(id, actual) || actual.timing().duration() != Math.ceilDiv(spell.originalFrames(), 3)
                    || !actual.timing().isTimed() || spell.characterKey() == null) {
                throw new AssertionError("Owner, timing or factory instance " + id);
            }
            var actor = ((CraftPlayer) player).getHandle();
            var runtime = new DanmakuPatternRuntime(actual, actor.level(), actor, actor.position());
            if (runtime.getPattern() != actual || runtime.getTick() != -1 || !runtime.refreshOrigin())
                throw new AssertionError("Unable to prepare cast " + id);
            runtime.stopAndClear();
            inspect(actual, id, false);
            int color = switch (id.getPath().substring(id.getPath().lastIndexOf('_') + 1)) {
                case "normal" -> 0x4C7BFF;
                case "hard" -> 0xD94444;
                case "extra" -> 0xE69D47;
                case "phantasm" -> 0xFFFFFF;
                default -> throw new AssertionError("Unknown suffix " + id);
            };
            verifyCard(id, art.get(id), color);
        }
        if (index < catalogue.size()) tests.next(1, this::batch);
        else remainder();
    }

    private void inspect(DanmakuPattern pattern, Identifier id, boolean familiarChild) {
        if (pattern.emitters().isEmpty() && pattern.lasers().isEmpty() && pattern.familiars().isEmpty()) {
            if (!familiarChild) throw new AssertionError("Empty top-level pattern " + id);
            // The source uses passive familiars as moving markers, with no child emitters.
            features.merge("passiveFamiliars", 1, Integer::sum);
        }
        features.merge("emitters", pattern.emitters().size(), Integer::sum);
        features.merge("lasers", pattern.lasers().size(), Integer::sum);
        features.merge("familiars", pattern.familiars().size(), Integer::sum);
        features.merge("operations", pattern.ops().size(), Integer::sum);
        for (var emitter : pattern.emitters()) {
            if (DanmakuModule.service().spellType(emitter.bullet().type()) == null)
                throw new AssertionError("Unknown emitter type " + emitter.bullet().type() + " in " + id);
            types.add(emitter.bullet().type().toString());
            for (var range : new KeyframeRange[]{
                    emitter.rotation(), emitter.pitchRange(), emitter.yawRange()}) {
                if (range != null && (range.createFunction() == null || !Float.isFinite(range.createFunction().sample(.5F)))) {
                    throw new AssertionError("Missing or invalid keyframe function");
                }
            }
        }
        for (var familiar : pattern.familiars()) inspect(familiar.pattern(), id, true);
    }

    private void verifyCard(Identifier id, Identifier model, int color) {
        var item = serialize(id);
        var server = CraftItemStack.asNMSCopy(item);
        var dyed = server.get(DataComponents.DYED_COLOR);
        if (!matches(item, PatternItems.CARD, 1) || item.getMaxStackSize() != 1 || server.getMaxDamage() != 3
                || server.getDamageValue() != 0 || dyed == null || dyed.rgb() != color
                || !model.equals(server.get(DataComponents.ITEM_MODEL))
                || !DanmakuDefaults.itemName(id).equals(server.get(DataComponents.ITEM_NAME))) {
            throw new AssertionError("Wrong item components " + id + ", model=" + server.get(DataComponents.ITEM_MODEL)
                    + ", colour=" + dyed + ", durability=" + server.getMaxDamage() + ", name=" + server.get(DataComponents.ITEM_NAME));
        }
    }

    private ItemStack serialize(Identifier id) {
        var item = ItemStack.deserializeBytes(PatternItems.create(id).serializeAsBytes());
        var cooldown = CraftItemStack.asNMSCopy(item).get(DataComponents.USE_COOLDOWN);
        var expected = Identifier.parse("reverie_dreams:cooldown/spellcard/" + id.getNamespace() + "/" + id.getPath());
        if (!id.equals(PatternItems.pattern(item)) || cooldown == null || cooldown.seconds() != 2
                || !cooldown.cooldownGroup().orElseThrow().equals(expected) || !groups.add(expected)) {
            throw new AssertionError("Pattern or cooldown identity " + id);
        }
        return item;
    }

    private void remainder() {
        int cards = PatternLibrary.cards().size();
        check(groups.size() == cards && cards > 1, "issued cards=" + cards + " catalogue-only=" + (art.size() - cards));
        check(!types.isEmpty(), "factory features " + features + " bullet types " + types);
        for (var move : SokuMoves.catalog()) {
            var technique = serialize(move.id());
            check(matches(technique, PatternItems.TECHNIQUE, 1) && technique.getMaxStackSize() == 1
                    && CraftItemStack.asNMSCopy(technique).getMaxDamage() == 0
                    && !PatternLibrary.find(move.id()).orElseThrow().strikes().isEmpty(), "technique " + move.id());
        }
        verifyCard(PatternLibrary.PRACTICE, Identifier.parse(PatternItems.CARD), 0xFFFFFF);
        check(PatternLibrary.find(PatternLibrary.PRACTICE).orElseThrow().emitters().size() == 1
                && groups.size() == PatternLibrary.builtins().size(), "exact registry and groups " + groups.size());
        var first = PatternLibrary.cards().getFirst();
        var card = PatternItems.create(first);
        var second = PatternItems.create(PatternLibrary.cards().get(1));
        var wrong = PatternItems.create(SokuMoves.catalog().getFirst().id());
        var key = Objects.requireNonNull(NamespacedKey.fromString("reverie_dreams:danmaku_pattern"));
        wrong.editPersistentDataContainer(d -> d.set(key, PersistentDataType.STRING, first.toString()));
        check(PatternItems.pattern(wrong) == null, "cross-kind substitution rejected");
        var bad = card.clone();
        bad.editPersistentDataContainer(d -> d.set(key, PersistentDataType.STRING, "other:missing"));
        check(PatternItems.pattern(bad) == null, "unregistered pattern rejected");
        var inventory = player.getInventory();
        player.setCooldown(card, 81);
        check(player.getCooldown(PatternItems.create(first)) == 81 && player.getCooldown(second) == 0,
                "one cooldown per pattern");
        player.setCooldown(card, 0);
        if (!restart) {
            var custom = CraftItemStack.asNMSCopy(card);
            custom.set(DataComponents.DYED_COLOR, new DyedItemColor(0x4D8020));
            custom.setDamageValue(3);
            inventory.setItem(8, CraftItemStack.asCraftMirror(custom));
            inventory.setItem(7, second);
        } else {
            var restored = CraftItemStack.asNMSCopy(inventory.getItem(8));
            check(first.equals(PatternItems.pattern(inventory.getItem(8))) && restored.getDamageValue() == 3
                    && restored.get(DataComponents.DYED_COLOR).rgb() == 0x4D8020
                    && art.get(first).equals(restored.get(DataComponents.ITEM_MODEL)), "exhausted recoloured card survives");
            check(PatternLibrary.cards().get(1).equals(PatternItems.pattern(inventory.getItem(7))), "other card intact");
        }
        new SpellPlayerChecks(tests, player, actions, done).start(restart);
    }

    private void check(boolean value, String message) { tests.check(value, "Patterns " + message); }
}
