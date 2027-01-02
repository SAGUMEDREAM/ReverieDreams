package cc.thonly.reverie_dreams.registry.content.skin;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

public class MobSkinTypes extends SkinTypes {
    public static final SkinType UNDEFINED = register(new SkinType(Identifier.withDefaultNamespace("undefined")));

    public static final SkinType DEFAULT = register(new SkinType(Identifier.withDefaultNamespace("default")));

    public static final SkinType HUMAN_01 = register(new SkinType(ReverieDreams.id("human_01")));
    public static final SkinType HUMAN_02 = register(new SkinType(ReverieDreams.id("human_02")));
    public static final SkinType HUMAN_03 = register(new SkinType(ReverieDreams.id("human_03")));
    public static final SkinType HUMAN_04 = register(new SkinType(ReverieDreams.id("human_04")));
    public static final SkinType HUMAN_05 = register(new SkinType(ReverieDreams.id("human_05")));

    public static final SkinType HUMAN_RESIDENT_01_YOUNG_MAN = register(new SkinType(ReverieDreams.id("human_resident_01_young_man")));
    public static final SkinType HUMAN_RESIDENT_02_YOUNG_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_02_young_woman")));
    public static final SkinType HUMAN_RESIDENT_03_MIDDLE_MAN = register(new SkinType(ReverieDreams.id("human_resident_03_middle_man")));
    public static final SkinType HUMAN_RESIDENT_04_MIDDLE_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_04_middle_woman")));
    public static final SkinType HUMAN_RESIDENT_05_ELDER = register(new SkinType(ReverieDreams.id("human_resident_05_elder")));
    public static final SkinType HUMAN_RESIDENT_06_CHILD = register(new SkinType(ReverieDreams.id("human_resident_06_child")));
    public static final SkinType HUMAN_RESIDENT_07_TEA_HOUSE_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_07_tea_house_woman")));
    public static final SkinType HUMAN_RESIDENT_08_MARKET_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_08_market_woman")));
    public static final SkinType HUMAN_RESIDENT_09_SCRIBE_MAN = register(new SkinType(ReverieDreams.id("human_resident_09_scribe_man")));
    public static final SkinType HUMAN_RESIDENT_10_FIELD_MAN = register(new SkinType(ReverieDreams.id("human_resident_10_field_man")));
    public static final SkinType HUMAN_RESIDENT_11_POTTER_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_11_potter_woman")));
    public static final SkinType HUMAN_RESIDENT_12_PORTER_MAN = register(new SkinType(ReverieDreams.id("human_resident_12_porter_man")));
    public static final SkinType HUMAN_RESIDENT_13_BEARDED_ELDER_MAN = register(new SkinType(ReverieDreams.id("human_resident_13_bearded_elder_man")));
    public static final SkinType HUMAN_RESIDENT_14_SHAWL_ELDER_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_14_shawl_elder_woman")));
    public static final SkinType HUMAN_RESIDENT_15_BRAIDED_GIRL = register(new SkinType(ReverieDreams.id("human_resident_15_braided_girl")));
    public static final SkinType HUMAN_RESIDENT_16_JINBEI_BOY = register(new SkinType(ReverieDreams.id("human_resident_16_jinbei_boy")));
    public static final SkinType HUMAN_RESIDENT_17_HEADBAND_CARPENTER = register(new SkinType(ReverieDreams.id("human_resident_17_headband_carpenter")));
    public static final SkinType HUMAN_RESIDENT_18_FRINGE_SEAMSTRESS = register(new SkinType(ReverieDreams.id("human_resident_18_fringe_seamstress")));
    public static final SkinType HUMAN_RESIDENT_19_STRIPED_MERCHANT = register(new SkinType(ReverieDreams.id("human_resident_19_striped_merchant")));
    public static final SkinType HUMAN_RESIDENT_20_LOWTAIL_FARMER_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_20_lowtail_farmer_woman")));
    public static final SkinType HUMAN_RESIDENT_21_TOPKNOT_INNKEEPER = register(new SkinType(ReverieDreams.id("human_resident_21_topknot_innkeeper")));
    public static final SkinType HUMAN_RESIDENT_22_KERCHIEF_COOK_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_22_kerchief_cook_woman")));
    public static final SkinType HUMAN_RESIDENT_23_BALD_ELDER_FARMER = register(new SkinType(ReverieDreams.id("human_resident_23_bald_elder_farmer")));
    public static final SkinType HUMAN_RESIDENT_24_KNOT_APPRENTICE = register(new SkinType(ReverieDreams.id("human_resident_24_knot_apprentice")));
    public static final SkinType HUMAN_RESIDENT_25_SHOULDER_BOOKSHOP = register(new SkinType(ReverieDreams.id("human_resident_25_shoulder_bookshop")));
    public static final SkinType HUMAN_RESIDENT_26_WAIST_SEAMSTRESS = register(new SkinType(ReverieDreams.id("human_resident_26_waist_seamstress")));
    public static final SkinType HUMAN_RESIDENT_27_HIGHPONY_COURIER = register(new SkinType(ReverieDreams.id("human_resident_27_highpony_courier")));
    public static final SkinType HUMAN_RESIDENT_28_COIL_TEAHOUSE = register(new SkinType(ReverieDreams.id("human_resident_28_coil_teahouse")));
    public static final SkinType HUMAN_RESIDENT_29_CHOPPY_FISHMONGER = register(new SkinType(ReverieDreams.id("human_resident_29_choppy_fishmonger")));
    public static final SkinType HUMAN_RESIDENT_30_SIDEPART_UMBRELLA = register(new SkinType(ReverieDreams.id("human_resident_30_sidepart_umbrella")));
    public static final SkinType HUMAN_RESIDENT_31_TWINBRAID_FARMER = register(new SkinType(ReverieDreams.id("human_resident_31_twinbraid_farmer")));
    public static final SkinType HUMAN_RESIDENT_32_BLUNT_YELLOW_HAORI = register(new SkinType(ReverieDreams.id("human_resident_32_blunt_yellow_haori")));
    public static final SkinType HUMAN_RESIDENT_33_SIDEBUN_RICE_MERCHANT = register(new SkinType(ReverieDreams.id("human_resident_33_sidebun_rice_merchant")));
    public static final SkinType HUMAN_RESIDENT_34_SIDEPONY_HERBALIST = register(new SkinType(ReverieDreams.id("human_resident_34_sidepony_herbalist")));
    public static final SkinType HUMAN_RESIDENT_35_MIDDLEPART_SCRIBE = register(new SkinType(ReverieDreams.id("human_resident_35_middlepart_scribe")));
    public static final SkinType HUMAN_RESIDENT_36_BAND_DYER = register(new SkinType(ReverieDreams.id("human_resident_36_band_dyer")));
    public static final SkinType HUMAN_RESIDENT_37_WAIST_BRAID_MERCHANT = register(new SkinType(ReverieDreams.id("human_resident_37_waist_braid_merchant")));
    public static final SkinType HUMAN_RESIDENT_38_TWINTAIL_SHOP_GIRL = register(new SkinType(ReverieDreams.id("human_resident_38_twintail_shop_girl")));
    public static final SkinType HUMAN_RESIDENT_39_LOWBUN_ELDER_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_39_lowbun_elder_woman")));
    public static final SkinType HUMAN_RESIDENT_40_DRAPED_LONGHAIR = register(new SkinType(ReverieDreams.id("human_resident_40_draped_longhair")));
    public static final SkinType HUMAN_RESIDENT_41_SPARSE_ELDER_SHOPKEEPER = register(new SkinType(ReverieDreams.id("human_resident_41_sparse_elder_shopkeeper")));
    public static final SkinType HUMAN_RESIDENT_42_KNOT_PORTER = register(new SkinType(ReverieDreams.id("human_resident_42_knot_porter")));
    public static final SkinType HUMAN_RESIDENT_43_DOUBLEBUN_APRON = register(new SkinType(ReverieDreams.id("human_resident_43_doublebun_apron")));
    public static final SkinType HUMAN_RESIDENT_44_WAVY_HAKAMA_WOMAN = register(new SkinType(ReverieDreams.id("human_resident_44_wavy_hakama_woman")));
    public static final SkinType HUMAN_RESIDENT_45_OLDBAND_TEA_FARMER = register(new SkinType(ReverieDreams.id("human_resident_45_oldband_tea_farmer")));
    public static final SkinType HUMAN_RESIDENT_46_CHOPPY_APPRENTICE = register(new SkinType(ReverieDreams.id("human_resident_46_choppy_apprentice")));
    public static final SkinType HUMAN_RESIDENT_47_LOWKNOT_INNKEEPER = register(new SkinType(ReverieDreams.id("human_resident_47_lowknot_innkeeper")));
    public static final SkinType HUMAN_RESIDENT_48_MATURE_CARPENTER = register(new SkinType(ReverieDreams.id("human_resident_48_mature_carpenter")));

    /** Stable appearance order; never reorder existing entries when adding skins. */
    public static final List<SkinType> HUMAN_VARIANTS = List.of(
            HUMAN_01, HUMAN_02, HUMAN_03, HUMAN_04, HUMAN_05,
            HUMAN_RESIDENT_01_YOUNG_MAN,
            HUMAN_RESIDENT_02_YOUNG_WOMAN,
            HUMAN_RESIDENT_03_MIDDLE_MAN,
            HUMAN_RESIDENT_04_MIDDLE_WOMAN,
            HUMAN_RESIDENT_05_ELDER,
            HUMAN_RESIDENT_06_CHILD,
            HUMAN_RESIDENT_07_TEA_HOUSE_WOMAN,
            HUMAN_RESIDENT_08_MARKET_WOMAN,
            HUMAN_RESIDENT_09_SCRIBE_MAN,
            HUMAN_RESIDENT_10_FIELD_MAN,
            HUMAN_RESIDENT_11_POTTER_WOMAN,
            HUMAN_RESIDENT_12_PORTER_MAN,
            HUMAN_RESIDENT_13_BEARDED_ELDER_MAN,
            HUMAN_RESIDENT_14_SHAWL_ELDER_WOMAN,
            HUMAN_RESIDENT_15_BRAIDED_GIRL,
            HUMAN_RESIDENT_16_JINBEI_BOY,
            HUMAN_RESIDENT_17_HEADBAND_CARPENTER,
            HUMAN_RESIDENT_18_FRINGE_SEAMSTRESS,
            HUMAN_RESIDENT_19_STRIPED_MERCHANT,
            HUMAN_RESIDENT_20_LOWTAIL_FARMER_WOMAN,
            HUMAN_RESIDENT_21_TOPKNOT_INNKEEPER,
            HUMAN_RESIDENT_22_KERCHIEF_COOK_WOMAN,
            HUMAN_RESIDENT_23_BALD_ELDER_FARMER,
            HUMAN_RESIDENT_24_KNOT_APPRENTICE,
            HUMAN_RESIDENT_25_SHOULDER_BOOKSHOP,
            HUMAN_RESIDENT_26_WAIST_SEAMSTRESS,
            HUMAN_RESIDENT_27_HIGHPONY_COURIER,
            HUMAN_RESIDENT_28_COIL_TEAHOUSE,
            HUMAN_RESIDENT_29_CHOPPY_FISHMONGER,
            HUMAN_RESIDENT_30_SIDEPART_UMBRELLA,
            HUMAN_RESIDENT_31_TWINBRAID_FARMER,
            HUMAN_RESIDENT_32_BLUNT_YELLOW_HAORI,
            HUMAN_RESIDENT_33_SIDEBUN_RICE_MERCHANT,
            HUMAN_RESIDENT_34_SIDEPONY_HERBALIST,
            HUMAN_RESIDENT_35_MIDDLEPART_SCRIBE,
            HUMAN_RESIDENT_36_BAND_DYER,
            HUMAN_RESIDENT_37_WAIST_BRAID_MERCHANT,
            HUMAN_RESIDENT_38_TWINTAIL_SHOP_GIRL,
            HUMAN_RESIDENT_39_LOWBUN_ELDER_WOMAN,
            HUMAN_RESIDENT_40_DRAPED_LONGHAIR,
            HUMAN_RESIDENT_41_SPARSE_ELDER_SHOPKEEPER,
            HUMAN_RESIDENT_42_KNOT_PORTER,
            HUMAN_RESIDENT_43_DOUBLEBUN_APRON,
            HUMAN_RESIDENT_44_WAVY_HAKAMA_WOMAN,
            HUMAN_RESIDENT_45_OLDBAND_TEA_FARMER,
            HUMAN_RESIDENT_46_CHOPPY_APPRENTICE,
            HUMAN_RESIDENT_47_LOWKNOT_INNKEEPER,
            HUMAN_RESIDENT_48_MATURE_CARPENTER);

    public static final Set<SkinType> HUMAN_ELDER_SKINS = Set.of(
            HUMAN_RESIDENT_05_ELDER,
            HUMAN_RESIDENT_13_BEARDED_ELDER_MAN,
            HUMAN_RESIDENT_14_SHAWL_ELDER_WOMAN,
            HUMAN_RESIDENT_23_BALD_ELDER_FARMER,
            HUMAN_RESIDENT_39_LOWBUN_ELDER_WOMAN,
            HUMAN_RESIDENT_41_SPARSE_ELDER_SHOPKEEPER,
            HUMAN_RESIDENT_45_OLDBAND_TEA_FARMER);
    private static final int[] CHILD_VARIANTS = IntStream.range(0, HUMAN_VARIANTS.size())
            .filter(index -> !HUMAN_ELDER_SKINS.contains(HUMAN_VARIANTS.get(index)))
            .toArray();

    /** Only replace elder appearances. Saved indices always refer to the full human list. */
    public static int childVariant(int variant, UUID id) {
        if (!HUMAN_ELDER_SKINS.contains(HUMAN_VARIANTS.get(variant))) return variant;
        return CHILD_VARIANTS[Math.floorMod(id.hashCode(), CHILD_VARIANTS.length)];
    }

    public static final SkinType GHOST = register(new SkinType(ReverieDreams.id("ghost")));
    public static final SkinType YOUSEI01 = register(new SkinType(ReverieDreams.id("yousei_01")));
    public static final SkinType YOUSEI02 = register(new SkinType(ReverieDreams.id("yousei_02")));
    public static final SkinType YOUSEI03 = register(new SkinType(ReverieDreams.id("yousei_03")));
    public static final SkinType SUNFLOWER_YOUSEI = register(new SkinType(ReverieDreams.id("sunflower_yousei")));
    public static final SkinType GOBLIN = register(new SkinType(ReverieDreams.id("goblin")));
    public static final SkinType WATER_ELEMENTAL = register(new SkinType(ReverieDreams.id("water_elemental")));
    public static final SkinType FIRE_ELEMENTAL = register(new SkinType(ReverieDreams.id("fire_elemental")));
    public static final SkinType ICE_ELEMENTAL = register(new SkinType(ReverieDreams.id("ice_elemental")));
    public static final SkinType RABBIT_UNIT_0 = register(new SkinType(ReverieDreams.id("rabbit_unit_0")));
    public static final SkinType RABBIT_UNIT_1 = register(new SkinType(ReverieDreams.id("rabbit_unit_1")));
    public static final SkinType RABBIT_UNIT_2 = register(new SkinType(ReverieDreams.id("rabbit_unit_2")));
    public static final SkinType ONI_GREEN = register(new SkinType(ReverieDreams.id("oni_green")));
    public static final SkinType ONI_ORANGE = register(new SkinType(ReverieDreams.id("oni_orange")));
    public static final SkinType ONI_RED = register(new SkinType(ReverieDreams.id("oni_red")));

    public static void bootstrap(RegistryProvider<SkinType> registry) {
        MobSkinTypes.DEFAULT.setSlim(false);
        // Original arm and sleeve UV layouts; human_05 has opaque black slim-only padding.
        MobSkinTypes.HUMAN_01.setSlim(true);
        MobSkinTypes.HUMAN_02.setSlim(true);
        MobSkinTypes.HUMAN_03.setSlim(false);
        MobSkinTypes.HUMAN_04.setSlim(true);
        MobSkinTypes.HUMAN_05.setSlim(true);
        HUMAN_VARIANTS.subList(5, HUMAN_VARIANTS.size()).forEach(skin -> skin.setSlim(true));
        MobSkinTypes.GOBLIN.setSlim(false);
        MobSkinTypes.WATER_ELEMENTAL.setSlim(false);
        MobSkinTypes.FIRE_ELEMENTAL.setSlim(false);
        MobSkinTypes.ICE_ELEMENTAL.setSlim(false);
        MobSkinTypes.ONI_GREEN.setSlim(false);
        MobSkinTypes.ONI_ORANGE.setSlim(false);
        MobSkinTypes.ONI_RED.setSlim(false);
    }
}
