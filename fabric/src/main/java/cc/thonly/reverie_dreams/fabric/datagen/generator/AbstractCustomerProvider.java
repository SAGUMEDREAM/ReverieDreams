package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.BeverageProperty;
import cc.thonly.reverie_dreams.data.Customer;
import cc.thonly.reverie_dreams.data.CustomerBudget;
import cc.thonly.reverie_dreams.data.CustomerEvaluation;
import cc.thonly.reverie_dreams.data.FoodProperty;
import cc.thonly.reverie_dreams.data.npc.RoleType;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import java.util.LinkedHashMap;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractCustomerProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, Customer> registries = new LinkedHashMap<>();

    public AbstractCustomerProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    public abstract void configured(HolderLookup.Provider provider);

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return this.future.thenAcceptAsync(provider -> {
            this.configured(provider);
            var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "customer");
            registries.forEach((id, customer) -> DataProviderHelper.write(cache, paths.json(id), Customer.Data.CODEC, customer.toObject(), provider));
        });
    }

    public void add(RoleType roleType,
                    boolean rare,
                    CustomerBudget budget,
                    List<FoodProperty> likes,
                    List<FoodProperty> dislikes,
                    List<BeverageProperty> beverages,
                    List<String> chats,
                    List<String> orders,
                    List<String> descriptions,
                    CustomerEvaluation evaluation) {
        Customer customer = new Customer(roleType,
                rare,
                budget,
                likes,
                dislikes,
                beverages,
                new ArrayList<>(chats.stream().map(Component::translatable).toList()),
                new ArrayList<>(orders.stream().map(Component::translatable).toList()),
                new ArrayList<>(descriptions.stream().map(Component::translatable).toList()),
                evaluation
        );
        add(BuiltInRegistryProviders.CUSTOMER.createKey(roleType.identify()), customer);
    }

    public void addRare(RoleType roleType,
                        CustomerBudget budget,
                        List<FoodProperty> likes,
                        List<FoodProperty> dislikes,
                        List<BeverageProperty> beverages,
                        List<String> chats,
                        List<String> orders,
                        List<String> descriptions,
                        CustomerEvaluation evaluation) {
        add(roleType, true, budget, likes, dislikes, beverages, chats, orders, descriptions, evaluation);
    }

    public void addSimple(RoleType roleType,
                          CustomerBudget budget,
                          List<FoodProperty> likes,
                          List<FoodProperty> dislikes,
                          List<BeverageProperty> beverages,
                          List<String> chats,
                          List<String> orders,
                          List<String> descriptions,
                          CustomerEvaluation evaluation) {
        add(roleType, false, budget, likes, dislikes, beverages, chats, orders, descriptions, evaluation);
    }

    public Customer add(ResourceKey<Customer> key, Customer customer) {
        if (!key.isFor(BuiltInRegistryProviderKeys.CUSTOMER)) {
            throw new IllegalArgumentException("Expected a customer key: " + key);
        }
        DataProviderHelper.putUnique(registries, key.identifier(), customer, getName());
        BuiltInRegistryProviders.CUSTOMER.register(key, customer, RegistrationInfo.BUILT_IN);
        return customer;
    }

    @Override
    public String getName() {
        return "Customer Provider";
    }
}
