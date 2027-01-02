package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ResidentArchiveTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }
    private static ResourceKey<NPCRoleType> role(String name) {
        return ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, Identifier.parse("test:" + name));
    }
    private static ResidentArchive archive(String source) {
        return new ResidentArchive(role("subject"), role("host"), Identifier.parse("test:site"),
                "Subject", "Reference", "Known facts", "Identity remains uncertain", source, "123");
    }

    @Test void preservesRoleNamespaceSiteAndSourceOnRoundTrip() {
        var entry = archive("https://thwiki.cc/Test#Section");
        var json = ResidentArchive.CODEC.encodeStart(JsonOps.INSTANCE, entry).getOrThrow();
        assertEquals(entry, ResidentArchive.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test void rejectsExecutableOrCredentialBearingSourceLinks() {
        for (String source : new String[]{"javascript:alert(1)", "file:///tmp/a", "https://user:pass@example.com/a", "https:/missing-host"})
            assertThrows(IllegalArgumentException.class, () -> archive(source));
    }

    @Test void rejectsWrongRegistryAndSelfHostedSubjects() {
        var wrong = ResourceKey.<NPCRoleType>create(ResourceKey.createRegistryKey(Registries.ITEM.identifier()), Identifier.parse("test:subject"));
        assertThrows(IllegalArgumentException.class, () -> new ResidentArchive(wrong, role("host"), Identifier.parse("test:site"),
                "Title", "Kind", "Facts", "Caution", "https://thwiki.cc/Test", "123"));
        assertThrows(IllegalArgumentException.class, () -> new ResidentArchive(role("host"), role("host"), Identifier.parse("test:site"),
                "Title", "Kind", "Facts", "Caution", "https://thwiki.cc/Test", "123"));
    }
}
