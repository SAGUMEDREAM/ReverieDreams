package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.List;

/** Generation only. Each street address belongs to one chunk and is never refilled on load. */
final class OldCapitalPopulation {
    private OldCapitalPopulation() {}

    record Address(int x, int z) {}
    static final List<Address> HOMES = List.of(
            new Address(3718, 7774), new Address(3734, 7782),
            new Address(3740, 7824), new Address(3778, 7789),
            new Address(3554, 7860), new Address(3608, 7860), new Address(3682, 7860),
            new Address(3795, 7860), new Address(3874, 7860),
            new Address(3575, 7924), new Address(3651, 7924), new Address(3686, 7924),
            new Address(3836, 7915), new Address(3852, 7950),
            new Address(3614, 8000), new Address(3714, 8000), new Address(3820, 8000));

    static void populate(WorldGenRegion region, int sea) {
        var chunk = region.getCenter();
        for (int i = 0; i < HOMES.size(); i++) {
            var home = HOMES.get(i);
            if (chunk.x() != home.x >> 4 || chunk.z() != home.z >> 4) continue;
            var pos = new BlockPos(home.x, sea - 399, home.z);
            if (!region.getBlockState(pos.below()).isCollisionShapeFullBlock(region, pos.below())
                    || !region.isEmptyBlock(pos) || !region.isEmptyBlock(pos.above())
                    || !region.isEmptyBlock(pos.above(2))) continue;
            var resident = RDEntityTypes.OLD_CAPITAL_RESIDENT.value()
                    .create(region.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (resident == null) continue;
            resident.snapTo(home.x + .5, pos.getY(), home.z + .5, region.getRandom().nextFloat() * 360, 0);
            resident.setKimono(i);
            resident.settleAt(pos);
            region.addFreshEntity(resident);
        }
    }
}
