package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;

/** Reloaded atomically alongside world characters; contains no spawning, items or journal writes. */
public final class ResidentArchives {
    public static final Identifier CATALOG = ReverieDreams.id("character_archives/default.json");
    public static final Codec<List<ResidentArchive>> CODEC = ResidentArchive.CODEC.listOf();
    private static List<ResidentArchive> entries = List.of();

    private ResidentArchives() {}
    public static List<ResidentArchive> all() { return entries; }

    public static void reload(ResourceManager resources) {
        List<ResidentArchive> replacement = List.of();
        var resource = resources.getResource(CATALOG);
        if (resource.isPresent()) try (var reader = resource.get().openAsReader()) {
            replacement = CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        } catch (IOException | RuntimeException error) {
            throw new IllegalStateException("Invalid character archives " + CATALOG, error);
        }
        if (replacement.size() > 64) throw new IllegalArgumentException("Too many character archives: " + CATALOG);
        var subjects = new HashSet<Identifier>();
        for (var entry : replacement) {
            if (!subjects.add(entry.subject().identifier()))
                throw new IllegalArgumentException("Duplicate archive subject " + entry.subject());
            for (var role : List.of(entry.subject(), entry.host()))
                if (BuiltInRegistryProviders.NPC_ROLE_TYPE.findValue(role.identifier()).isEmpty())
                    throw new IllegalArgumentException("Unknown archive role " + role);
            if (ResidentCharacters.all().values().stream().noneMatch(c ->
                    c.character().equals(entry.host()) && c.anchor().equals(entry.anchor())))
                throw new IllegalArgumentException("Archive has no world host at its declared site: " + entry.subject());
        }
        entries = List.copyOf(replacement);
    }

    static List<ResidentArchive> forHost(ResidentEntity npc) {
        if (!npc.isCharacter()) return List.of();
        var host = ResidentCharacters.get(npc.roleId());
        if (host == null) return List.of();
        return entries.stream().filter(e -> e.host().equals(host.character()) && e.anchor().equals(host.anchor())).toList();
    }
}
