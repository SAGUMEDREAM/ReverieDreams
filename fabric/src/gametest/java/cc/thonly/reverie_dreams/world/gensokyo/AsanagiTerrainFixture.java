package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

/** Small unmodified raw-author clips; no full six-million-block template is loaded by this fixture. */
public final class AsanagiTerrainFixture {
    private static final Set<String> VERIFIED = new HashSet<>();
    private AsanagiTerrainFixture() {}

    private static void verifySource(boolean castle) {
        String file = castle ? "shining_needle_castle" : "sacred_asanagi_mountain";
        if (VERIFIED.contains(file)) return;
        String path = "/data/reverie_dreams/structure/gensokyo/" + file + ".nbt";
        try (var input = AsanagiTerrainFixture.class.getResourceAsStream(path)) {
            if (input == null) throw new IllegalStateException("Missing production source " + path);
            var digest = MessageDigest.getInstance("SHA-256");
            try (var checked = new DigestInputStream(input, digest)) { checked.transferTo(OutputStream.nullOutputStream()); }
            String expected = castle ? "acd22347fe50a65ddcdcd349d0edf6461277eb36dba63f5597343f144cc187e0"
                    : "edbc7142bbadfa1069adf25943ef9843fc50ea0e5076d7e4f91a1e710a05d422";
            if (!HexFormat.of().formatHex(digest.digest()).equals(expected))
                throw new IllegalStateException("Author source changed: regenerate and compare the unmodified clip " + path);
            VERIFIED.add(file);
        } catch (IOException | NoSuchAlgorithmException failure) {
            throw new IllegalStateException("Cannot verify Asanagi author source", failure);
        }
    }

    public static Map<BlockPos, BlockState> around(String name) {
        boolean castle = name.equals("seija");
        verifySource(castle);
        if (!name.matches("[a-z-]+")) throw new IllegalArgumentException("Invalid fixture " + name);
        String path = (castle ? "/character-meeting-fixtures/" : "/character-asanagi-fixtures/") + name + ".nbt";
        try (var input = AsanagiTerrainFixture.class.getResourceAsStream(path)) {
            if (input == null) throw new IllegalStateException("Missing Asanagi source clip " + path);
            var tag = NbtIo.readCompressed(input, NbtAccounter.create(1024 * 1024));
            for (var state : tag.getListOrEmpty("palette").compoundStream().toList()) {
                var id = Identifier.parse(state.getStringOr("Name", ""));
                if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new IllegalStateException("Unknown fixture block " + id);
            }
            var template = new StructureTemplate();
            template.load(BuiltInRegistries.BLOCK, tag);
            var result = new HashMap<BlockPos, BlockState>();
            for (var info : ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks())
                result.put(info.pos().offset(-3, -3, -3), info.state());
            return result;
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read Asanagi source clip " + path, failure);
        }
    }

    public static void place(ServerLevel level, String name, BlockPos center) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -3; y <= 4; y++)
            level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        around(name).forEach((at, state) -> level.setBlock(center.offset(at), state, 2));
    }
}
