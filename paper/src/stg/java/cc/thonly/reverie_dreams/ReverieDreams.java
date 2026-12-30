package cc.thonly.reverie_dreams;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.resources.Identifier;

/** Identity used by Common's Java pattern declarations, without starting a mod loader. */
public final class ReverieDreams {
    public static final String MOD_ID = Ids.MOD_ID;

    private ReverieDreams() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
