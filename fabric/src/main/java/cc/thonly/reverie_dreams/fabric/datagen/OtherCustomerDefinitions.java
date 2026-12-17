package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomerProvider;

public final class OtherCustomerDefinitions {
    private OtherCustomerDefinitions() {}

    public static void register(AbstractCustomerProvider provider) {
        MountainCustomerDefinitions.aya(provider);
        IndependentCustomerDefinitions.kazami_yuka(provider);
        IndependentCustomerDefinitions.kijin_seijia(provider);
        IndependentCustomerDefinitions.sukuna_shinmyoumaru(provider);
        IndependentCustomerDefinitions.imaizumi_kagerou(provider);
        LunarCustomerDefinitions.reisen(provider);
        LunarCustomerDefinitions.watatsuki_toyohime(provider);
        ScarletMansionCustomerDefinitions.remilia(provider);
        NetherworldCustomerDefinitions.youmu(provider);
        NetherworldCustomerDefinitions.yuyuko(provider);
        UnderworldCustomerDefinitions.komeiji_koishi(provider);
        IndependentCustomerDefinitions.hutatsuiwa_mamizou(provider);
        YakumoCustomerDefinitions.yukari(provider);
        ScarletMansionCustomerDefinitions.flandre(provider);
        LunarCustomerDefinitions.erin(provider);
        YakumoCustomerDefinitions.ran(provider);
    }
}
