package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.gensokyo.LandmarkKind;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractGensokyoLandmarkProvider;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class GensokyoLandmarkProvider extends AbstractGensokyoLandmarkProvider {
    public GensokyoLandmarkProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) { super(output,registries); }

    @Override
    protected void configured() {
        this.add(GensokyoLandmarkKeys.HIGAN, LandmarkKind.REALM_REGION, 448, 2176);
        this.add(GensokyoLandmarkKeys.SANZU_RIVER, LandmarkKind.WATER_REGION, 1408, 2256);
        this.add(GensokyoLandmarkKeys.SAI_NO_KAWARA, LandmarkKind.REGION, 2496, 2736);
        this.add(GensokyoLandmarkKeys.YOUKAI_MOUNTAIN_PEAK, LandmarkKind.TERRAIN, 4192, 5616);
        this.add(GensokyoLandmarkKeys.TENGU_SETTLEMENT, LandmarkKind.SITE, 4720, 5510);
        this.add(GensokyoLandmarkKeys.LAKE_SUWAKO, LandmarkKind.WATER_REGION, 5319, 4780);
        this.add(GensokyoLandmarkKeys.MORIYA_SHRINE, LandmarkKind.SITE, 5576, 4808);
        this.add(GensokyoLandmarkKeys.NINE_HEAVEN_WATERFALL, LandmarkKind.WATERFALL, 5382, 4978);
        this.add(GensokyoLandmarkKeys.TENJO_ROOF, LandmarkKind.UNCERTAIN_LABEL, 4112, 6272);
        this.add(GensokyoLandmarkKeys.RAINBOW_DRAGON_CAVE, LandmarkKind.ENTRANCE, 4368, 6048);
        this.add(GensokyoLandmarkKeys.SECRET_HEAVEN_CLIFF, LandmarkKind.TERRAIN, 4288, 6480);
        this.add(GensokyoLandmarkKeys.GIANT_TOAD_POND, LandmarkKind.WATER_REGION, 4704, 6832);
        this.add(GensokyoLandmarkKeys.SCARLET_DEVIL_MANSION, LandmarkKind.SITE, 4540, 7398);
        this.add(GensokyoLandmarkKeys.CIRNO_HOUSE, LandmarkKind.WATER_SITE, 5826, 6891);
        this.add(GensokyoLandmarkKeys.YOUKAI_MOUNTAIN_GEYSER, LandmarkKind.ENTRANCE, 3376, 8656);
        this.add(GensokyoLandmarkKeys.HELL_VALLEY_ENTRANCE, LandmarkKind.ENTRANCE, 3424, 8656);
        this.add(GensokyoLandmarkKeys.ROAD_OF_THE_MIDDLE, LandmarkKind.SUBTERRANEAN, 1968, 8912);
        this.add(GensokyoLandmarkKeys.ABANDONED_MANSION, LandmarkKind.SITE, 4960, 9904);
        this.add(GensokyoLandmarkKeys.NAMELESS_HILL, LandmarkKind.REGION, 6016, 9120);
        this.add(GensokyoLandmarkKeys.LILY_OF_THE_VALLEY_FIELD, LandmarkKind.REGION, 6272, 9424);
        this.add(GensokyoLandmarkKeys.SUNFLOWER_FIELD, LandmarkKind.REGION, 7248, 8096);
        this.add(GensokyoLandmarkKeys.SENKAI_ENTRANCE_IBARA, LandmarkKind.REALM_PORTAL, 5616, 3584);
        this.add(GensokyoLandmarkKeys.SACRED_ASANAGI_MOUNTAIN, LandmarkKind.SITE, 7444, 1676);
        this.add(GensokyoLandmarkKeys.YOUKAI_TREE_SEA, LandmarkKind.REGION, 7136, 3680);
        this.add(GensokyoLandmarkKeys.LOST_HOUSE, LandmarkKind.SITE, 8992, 2832);
        this.add(GensokyoLandmarkKeys.HUMAN_VILLAGE, LandmarkKind.SITE, 7072, 5120);
        this.add(GensokyoLandmarkKeys.MYOUREN_TEMPLE, LandmarkKind.SITE, 9244, 4133);
        this.add(GensokyoLandmarkKeys.SENKAI_ENTRANCE_SHINREIBYOU, LandmarkKind.REALM_PORTAL, 8478, 3830);
        this.add(GensokyoLandmarkKeys.YOUKAI_TANUKI_FOREST, LandmarkKind.REGION, 8816, 3696);
        this.add(GensokyoLandmarkKeys.HUMAN_VILLAGE_PLAINS, LandmarkKind.REGION, 8656, 4704);
        this.add(GensokyoLandmarkKeys.WILLOW_CANAL, LandmarkKind.WATER_REGION, 8992, 5680);
        this.add(GensokyoLandmarkKeys.BEAST_PATH, LandmarkKind.ROUTE_REGION, 10224, 5584);
        this.add(GensokyoLandmarkKeys.BAMBOO_FOREST_OF_THE_LOST, LandmarkKind.REGION, 9120, 8304);
        this.add(GensokyoLandmarkKeys.SHINING_NEEDLE_CASTLE, LandmarkKind.HEIGHT_UNKNOWN_SITE, 10112, 7296);
        this.add(GensokyoLandmarkKeys.HAKUREI_SHRINE, LandmarkKind.SITE, 11386, 5013);
        this.add(GensokyoLandmarkKeys.HAKUREI_SHRINE_BACK_MOUNTAIN, LandmarkKind.REGION, 11600, 6016);
        this.add(GensokyoLandmarkKeys.HAKUREI_GEYSER, LandmarkKind.ENTRANCE, 12208, 5440);
        this.add(GensokyoLandmarkKeys.KOURINDOU, LandmarkKind.SITE, 10398, 3686);
        this.add(GensokyoLandmarkKeys.SHINREIBYOU, LandmarkKind.SITE, 8485, 3809);
        this.add(GensokyoLandmarkKeys.DREAM_PALACE_MAUSOLEUM, LandmarkKind.SITE, 8309, 3778);
        this.add(GensokyoLandmarkKeys.THREE_FAIRIES_NEW_HOUSE, LandmarkKind.SITE_LABEL, 11225, 4350);
        this.add(GensokyoLandmarkKeys.GHOST_MANSION, LandmarkKind.SITE, 10585, 2963);
        this.add(GensokyoLandmarkKeys.GENBU_RAVINE, LandmarkKind.TERRAIN, 10160, 2304);
        this.add(GensokyoLandmarkKeys.KIRISAME_RESIDENCE, LandmarkKind.SITE, 11454, 2642);
        this.add(GensokyoLandmarkKeys.OKIHORI, LandmarkKind.WATER_REGION, 11136, 2816);
        this.add(GensokyoLandmarkKeys.MARGATROID_RESIDENCE, LandmarkKind.SITE, 11685, 3401);
        this.add(GensokyoLandmarkKeys.EARTHLY_RAINBOW_CAVE, LandmarkKind.ENTRANCE, 12032, 3024);
        this.add(GensokyoLandmarkKeys.FOREST_OF_MAGIC, LandmarkKind.REGION, 12592, 3168);
        this.add(GensokyoLandmarkKeys.ROAD_OF_RETHINKING, LandmarkKind.ROUTE_REGION, 12112, 1731);
        this.add(GensokyoLandmarkKeys.MUENZUKA, LandmarkKind.REGION, 12208, 1680);
        this.add(GensokyoLandmarkKeys.NETHERWORLD_BARRIER, LandmarkKind.AERIAL, 12046, 1273);
        this.add(GensokyoLandmarkKeys.PHANTOM_MEADOW, LandmarkKind.REGION, 11072, 9648);
        this.add(GensokyoLandmarkKeys.HOUSE_OF_ETERNITY, LandmarkKind.SITE, 8958, 8904);
        this.add(GensokyoLandmarkKeys.CHIREIDEN, LandmarkKind.SUBTERRANEAN, 3910, 7676, Optional.of(-399));
        this.add(GensokyoLandmarkKeys.NUCLEAR_FUSION_FURNACE, LandmarkKind.SUBTERRANEAN, 3899, 7718, Optional.of(-569));
        this.add(GensokyoLandmarkKeys.MYSTIA_TREEHOUSE, LandmarkKind.SITE, 9970, 5402);
        // Canon establishes the surroundings, not these exact authored-map coordinates.
        this.add(GensokyoLandmarkKeys.AKI_SISTERS_RESIDENCE, LandmarkKind.SITE, 5900, 5692);
        // Larva's winter villa is underground in the Forest of Magic (Visionary Fairies in Shrine).
        this.add(GensokyoLandmarkKeys.ETERNITY_LARVA_CAVE, LandmarkKind.SITE, 12251, 3697);
        this.add(GensokyoLandmarkKeys.SUNFLOWER_STAGE, LandmarkKind.SITE, 7514, 8176);
        // The open foredeck is 123 blocks above sea level, east of the temple gate.
        this.add(GensokyoLandmarkKeys.PALANQUIN_SHIP, LandmarkKind.AERIAL, 9312, 4148, Optional.of(123));
        // South approach, facing the moon above the summit. Feet at Y=1120.
        this.add(GensokyoLandmarkKeys.LUNAR_RAINBOW_MARKET, LandmarkKind.AERIAL, 4192, 5637, Optional.of(480));
    }
}

