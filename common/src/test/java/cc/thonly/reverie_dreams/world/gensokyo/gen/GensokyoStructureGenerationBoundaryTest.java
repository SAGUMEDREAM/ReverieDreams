package cc.thonly.reverie_dreams.world.gensokyo.gen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bytecode contracts protect the publication/legacy-save boundary without starting Minecraft. */
class GensokyoStructureGenerationBoundaryTest {
    private static final String PACKAGE = "cc/thonly/reverie_dreams/world/gensokyo/gen/";
    private static final String GENERATION = PACKAGE + "GensokyoStructureGeneration";
    private static final String PLAN = GENERATION + "$Plan";
    private static final String PIECE = GENERATION + "$Piece";
    private static final String PREPARATION = PACKAGE + "GensokyoPreparation";

    @Test
    void finalizationCannotWriteTemplateBlocksOrStampTheirRevision() throws IOException {
        var calls = calls(GENERATION, "finishReady");
        assertFalse(has(calls, PIECE, "write"), "Loaded chunks must never receive automatic structural writes");
        assertFalse(has(calls, PLAN, "preparation"), "Finalization must not force synchronous preparation");
        assertTrue(has(calls, PLAN, "blocksKey"), "Decoration requires previously generated structural blocks");
        assertFalse(has(calls, "cc/thonly/reverie_dreams/world/gensokyo/update/StructureRevision", "marker"),
                "Finalization must not stamp missing structural blocks as a fresh revision");
        assertTrue(has(calls, "cc/thonly/reverie_dreams/world/gensokyo/update/StructureUpdateService", "paused"));
        assertTrue(has(calls, PACKAGE + "GensokyoStructureChunkState", "has"));
    }

    @Test
    void featuresCompletePreparationBeforeWritingAndStampingBlocks() throws IOException {
        var calls = calls(GENERATION, "generate");
        int joined = index(calls, PREPARATION, "join");
        int written = index(calls, PIECE, "write");
        int marked = index(calls, PACKAGE + "GensokyoStructureChunkState", "mark");
        assertTrue(joined >= 0 && joined < written && written < marked,
                "Preparation, template blocks, and their marker must complete in FEATURES order");
        assertFalse(has(calls, "java/util/concurrent/CompletableFuture", "isDone"),
                "A queued template must not be skipped and published as incomplete terrain");
        assertFalse(has(calls, "java/util/concurrent/CompletableFuture", "join"),
                "Generation must help queued work, not wait on an unstarted background future");
    }

    @Test
    void catalogueGenerationAlsoHelpsQueuedWork() throws IOException {
        var calls = calls(PACKAGE + "GensokyoChunkGenerator", "authoredStructures");
        assertTrue(has(calls, PREPARATION, "join"));
        assertFalse(has(calls, "java/util/concurrent/CompletableFuture", "join"));
        assertFalse(has(calls, PACKAGE + "GensokyoChunkGenerator", "prepareAuthoredStructures"),
                "The synchronous path must not first queue work on its own executor");
    }

    @Test
    void asynchronousMaintenanceUsesTheSamePreparation() throws IOException {
        assertTrue(has(calls(PLAN, "prepare"), PREPARATION, "start"));
        assertTrue(has(calls(PACKAGE + "GensokyoChunkGenerator", "prepareAuthoredStructures"), PREPARATION, "start"));
        assertTrue(has(calls(GENERATION, "preparedBlueprint"), PREPARATION, "future"));
    }

    @Test
    void installerRunsSettlementResidentsWithoutForcingLandingChunks() throws IOException {
        assertTrue(has(calls(PACKAGE + "GensokyoMapInstaller$InstallQueue", "tick"),
                GENERATION, "tickTenguSettlementResidents"));
        assertTrue(has(calls(GENERATION, "tickTenguSettlementResidents"),
                PACKAGE + "TenguSettlementResidents", "tick"));
        var search = calls(PACKAGE + "TenguSettlementResidents", "findStandable");
        assertTrue(has(search, "net/minecraft/server/level/ServerChunkCache", "getChunkNow"));
        assertFalse(has(search, "net/minecraft/server/level/ServerLevel", "getBlockState"),
                "Resident placement must not synchronously request an unloaded chunk");
        assertTrue(has(calls(PACKAGE + "TenguSettlementResidents", "tick"),
                "net/minecraft/server/level/ServerLevel", "getGameTime"));
    }

    private record Call(String owner, String name) {}

    private static List<Call> calls(String owner, String methodName) throws IOException {
        ClassModel model;
        try (var bytes = GensokyoStructureGenerationBoundaryTest.class.getResourceAsStream("/" + owner + ".class")) {
            assertNotNull(bytes, owner);
            model = ClassFile.of().parse(bytes.readAllBytes());
        }
        var method = model.methods().stream().filter(value -> value.methodName().equalsString(methodName))
                .findFirst().orElseThrow();
        var calls = new ArrayList<Call>();
        for (var instruction : method.code().orElseThrow()) {
            if (instruction instanceof InvokeInstruction call)
                calls.add(new Call(call.owner().name().stringValue(), call.name().stringValue()));
        }
        return calls;
    }

    private static boolean has(List<Call> calls, String owner, String name) {
        return index(calls, owner, name) >= 0;
    }

    private static int index(List<Call> calls, String owner, String name) {
        return calls.indexOf(new Call(owner, name));
    }
}
