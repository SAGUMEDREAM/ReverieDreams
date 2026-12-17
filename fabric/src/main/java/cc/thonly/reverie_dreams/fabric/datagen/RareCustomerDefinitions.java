package cc.thonly.reverie_dreams.fabric.datagen;

final class RareCustomerDefinitions {
    private RareCustomerDefinitions() {}

    static void register(CustomerProvider provider) {
        FamiliarCustomerDefinitions.register(provider);
        MountainCustomerDefinitions.register(provider);
        UnderworldCustomerDefinitions.register(provider);
        TempleCustomerDefinitions.register(provider);
        OtherCustomerDefinitions.register(provider);
    }
}
