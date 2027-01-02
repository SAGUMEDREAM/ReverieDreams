package cc.thonly.reverie_dreams.config;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static cc.thonly.reverie_dreams.config.ConfigFiles.Scope.AI;
import static cc.thonly.reverie_dreams.config.ConfigFiles.Scope.ALL;
import static cc.thonly.reverie_dreams.config.ConfigFiles.Scope.NPC;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigFilesTest {
    @TempDir Path dir;

    @Test void localSettingsPersistTerrainWithoutChangingTheRunningWorld() throws Exception {
        var files = new ConfigFiles(dir);
        var active = files.deserialize();
        files.serialize(active);
        var defaults = files.configuredFarLands();
        assertEquals(new ConfigFiles.FarLands(false, 12_550_824), defaults);
        var changed = new ConfigFiles.FarLands(true, 2048);
        files.editFarLands(changed);
        active.forceGensokyoBoundaryReturn = false;
        files.serialize(active);
        assertEquals(changed, files.configuredFarLands());
        assertFalse(active.enableGensokyoFarLands);
        assertEquals(12_550_824, active.gensokyoFarLandsStart);
        files.serialize(active);
        var live = files.candidate(ALL, active);
        assertFalse(live.enableGensokyoFarLands);
        assertFalse(live.forceGensokyoBoundaryReturn);
        assertTrue(files.pendingRestart());
        assertEquals(changed, files.configuredFarLands());
        var restarted = new ConfigFiles(dir);
        var loaded = restarted.deserialize();
        assertTrue(loaded.enableGensokyoFarLands);
        assertEquals(2048, loaded.gensokyoFarLandsStart);
        assertFalse(loaded.forceGensokyoBoundaryReturn);
        assertThrows(ConfigFiles.Invalid.class, () -> restarted.editFarLands(new ConfigFiles.FarLands(true, 0)));
        assertThrows(ConfigFiles.Invalid.class, () -> restarted.editFarLands(new ConfigFiles.FarLands(true, 30_000_000)));
        restarted.editFarLands(defaults);
        restarted.serialize(loaded);
        assertEquals(defaults, ConfigFiles.FarLands.of(new ConfigFiles(dir).deserialize()));
    }

    @Test void playerReturnDefaultsOnAndReloadsIndependentlyOfTerrain() throws Exception {
        var files = new ConfigFiles(dir);
        var active = files.deserialize();
        assertTrue(active.forceGensokyoBoundaryReturn);
        files.serialize(active);
        var path = dir.resolve("reverie_dreams.json");
        var doc = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        doc.addProperty("forceGensokyoBoundaryReturn", false);
        Files.writeString(path, doc.toString());
        var live = files.candidate(ALL, active);
        assertFalse(live.forceGensokyoBoundaryReturn);
        assertFalse(live.enableGensokyoFarLands);
        assertFalse(files.pendingRestart());
    }

    @Test void farLandsSettingsApplyOnRestart() throws Exception {
        var files = new ConfigFiles(dir);
        var active = files.deserialize();
        assertFalse(active.enableGensokyoFarLands);
        assertEquals(12_550_824, active.gensokyoFarLandsStart);
        files.serialize(active);
        var path = dir.resolve("reverie_dreams.json");
        var doc = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        doc.addProperty("enableGensokyoFarLands", true);
        doc.addProperty("gensokyoFarLandsStart", 203);
        Files.writeString(path, doc.toString());
        var live = files.candidate(ALL, active);
        assertFalse(live.enableGensokyoFarLands);
        assertEquals(12_550_824, live.gensokyoFarLandsStart);
        assertTrue(files.pendingRestart());
        var restarted = files.deserialize();
        assertTrue(restarted.enableGensokyoFarLands);
        assertEquals(203, restarted.gensokyoFarLandsStart);
        doc.addProperty("gensokyoFarLandsStart", 0);
        Files.writeString(path, doc.toString());
        assertThrows(ConfigFiles.Invalid.class, () -> files.candidate(ALL, null));
    }

    @Test void migratesFlatSettingsAndKeepsLegacyForAnotherSave() throws Exception {
        var path = dir.resolve("reverie_dreams.json");
        Files.writeString(path, """
                {"configVersion":1,"enableGhostSpawn":true,"apiKey":"test-only","npcWorkRange":11,
                 "enableVanillaPoplarAliases":false,"external":123,"aiPlayerDailyRequests":18}
                """);
        var files = new ConfigFiles(dir);
        var first = files.deserialize();
        files.serialize(first);
        var main = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(2, main.get("configVersion").getAsInt());
        assertEquals(123, main.get("external").getAsInt());
        assertFalse(main.has("npcWorkRange"));
        assertFalse(main.has("enableGhostSpawn"));
        assertFalse(main.toString().contains("test-only"));
        var second = new ConfigFiles(dir).deserialize();
        assertTrue(second.enableGhostSpawn);
        assertEquals(11, second.npcWorkRange);
        assertEquals(false, second.enableVanillaPoplarAliases);
        assertEquals("test-only", second.apiKey);
        assertEquals(18, second.aiPlayerDailyRequests);
    }

    @Test void badAiDoesNotExposeCredentialsOrCorruptNpcSettings() throws Exception {
        var files = new ConfigFiles(dir);
        var live = files.deserialize();
        live.npcWorkRange = 12;
        files.serialize(live);
        var ai = dir.resolve("reverie_dreams/ai.json");
        var broken = """
                {"provider":{"apiKey":"test-only","apiUrl":"test-only"}}
                """;
        Files.writeString(ai, broken);
        var failure = assertThrows(ConfigFiles.Invalid.class, () -> files.candidate(AI, live));
        assertEquals("ai.json/provider.apiUrl", failure.getMessage());
        assertEquals(12, files.candidate(NPC, live).npcWorkRange);
        var restart = files.deserialize();
        assertTrue(files.badAI());
        assertFalse(restart.enableAIReplacesGeneralChat);
        assertEquals(12, restart.npcWorkRange);
        files.serialize(restart);
        assertEquals(broken, Files.readString(ai));
    }

    @Test void scopesAreIndependentAndRestartOptionsStayFrozen() throws Exception {
        var files = new ConfigFiles(dir);
        var live = files.deserialize();
        files.serialize(live);
        var npc = dir.resolve("reverie_dreams/npc.json");
        Files.writeString(npc, """
                {"npcWorkRange": 0}
                """);
        Files.writeString(dir.resolve("reverie_dreams/ai.json"), """
                {"limits":{"dailyRequests":10}}
                """);
        assertThrows(ConfigFiles.Invalid.class, () -> files.candidate(ALL, live));
        assertEquals(10, files.candidate(AI, live).aiDailyRequests);
        assertEquals(200, live.aiDailyRequests);
        Files.writeString(npc, """
                {"npcWorkRange": 9}
                """);
        Files.writeString(dir.resolve("reverie_dreams.json"), """
                {"enableGensokyoChunkZstd":true}
                """);
        var next = files.candidate(ALL, live);
        assertEquals(9, next.npcWorkRange);
        assertFalse(next.enableGensokyoChunkZstd);
        assertTrue(files.pendingRestart());
        files.serialize(next);
        assertTrue(new ConfigFiles(dir).deserialize().enableGensokyoChunkZstd);
    }
}
