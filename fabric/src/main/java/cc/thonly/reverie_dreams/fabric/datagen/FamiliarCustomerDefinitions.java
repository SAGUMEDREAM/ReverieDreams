package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomerProvider;

/** Keeps the published registration order while each area owns its customer declarations. */
public final class FamiliarCustomerDefinitions {
    private FamiliarCustomerDefinitions() {}

    public static void register(AbstractCustomerProvider provider) {
        RoadsideCustomerDefinitions.wriggle(provider);
        RoadsideCustomerDefinitions.rumia(provider);
        YakumoCustomerDefinitions.chen(provider);
        RoadsideCustomerDefinitions.keine(provider);
        HakureiCustomerDefinitions.reimu(provider);
        HakureiCustomerDefinitions.suika(provider);
        HakureiCustomerDefinitions.tenshi(provider);
        MountainCustomerDefinitions.marisa(provider);
        ScarletMansionCustomerDefinitions.meirin(provider);
        RoadsideCustomerDefinitions.cirno(provider);
        ScarletMansionCustomerDefinitions.patchouli(provider);
        LunarCustomerDefinitions.mokou(provider);
        LunarCustomerDefinitions.kaguya(provider);
    }
}
