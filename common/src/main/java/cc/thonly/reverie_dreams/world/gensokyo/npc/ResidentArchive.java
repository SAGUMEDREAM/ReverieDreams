package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.net.URI;

/** A sourced text record, never a declaration that its subject is a living resident. */
public record ResidentArchive(ResourceKey<NPCRoleType> subject, ResourceKey<NPCRoleType> host,
                              Identifier anchor, String title, String kind, String facts,
                              String caution, String source, String revision) {
    public static final Codec<ResidentArchive> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE).fieldOf("subject").forGetter(ResidentArchive::subject),
            ResourceKey.codec(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE).fieldOf("host").forGetter(ResidentArchive::host),
            Identifier.CODEC.fieldOf("anchor").forGetter(ResidentArchive::anchor),
            Codec.STRING.fieldOf("title").forGetter(ResidentArchive::title),
            Codec.STRING.fieldOf("kind").forGetter(ResidentArchive::kind),
            Codec.STRING.fieldOf("facts").forGetter(ResidentArchive::facts),
            Codec.STRING.fieldOf("caution").forGetter(ResidentArchive::caution),
            Codec.STRING.fieldOf("source").forGetter(ResidentArchive::source),
            Codec.STRING.fieldOf("revision").forGetter(ResidentArchive::revision)
    ).apply(i, ResidentArchive::new));

    public ResidentArchive {
        if (!subject.isFor(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE)
                || !host.isFor(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE) || subject.equals(host))
            throw new IllegalArgumentException("Invalid archive subject/host: " + subject + " / " + host);
        for (String text : new String[]{title, kind, facts, caution, revision})
            if (text.isBlank() || text.length() > 2000) throw new IllegalArgumentException("Invalid archive text: " + subject);
        if (source.length() > 2048) throw new IllegalArgumentException("Archive source is too long: " + subject);
        URI uri = URI.create(source);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null)
            throw new IllegalArgumentException("Archive source must be an HTTPS URL: " + subject);
    }
}
