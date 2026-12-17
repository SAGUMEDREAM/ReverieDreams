package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractFarmlandProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

public final class GensokyoFarmlandProvider extends AbstractFarmlandProvider {
    public GensokyoFarmlandProvider(FabricPackOutput output) {
        super(output,ReverieDreams.id("human_farmland"),"/datagen/human-farmland-plan.json.gz");
    }

    @Override
    public String getName() { return "Human farmland"; }
}
