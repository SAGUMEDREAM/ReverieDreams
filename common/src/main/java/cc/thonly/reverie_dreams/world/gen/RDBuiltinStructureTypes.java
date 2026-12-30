package cc.thonly.reverie_dreams.world.gen;

import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import cc.thonly.reverie_dreams.world.moon.field.LunarFieldStructure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class RDBuiltinStructureTypes {

    public static final StructureType<LunarFieldStructure> LUNAR_FIELD = () -> LunarFieldStructure.CODEC;

    public static void init() {
        MCBuiltInRegistries.STRUCTURE_TYPE.register("lunar_field", () -> LUNAR_FIELD);
    }
}
