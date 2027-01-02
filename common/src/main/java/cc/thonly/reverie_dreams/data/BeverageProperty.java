package cc.thonly.reverie_dreams.data;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.item.callback.ItemEvent;
import cc.thonly.reverie_dreams.item.beverage.BeverageConsumeContext;
import cc.thonly.reverie_dreams.api.registry.RegistryEntryOwnerBindable;
import cc.thonly.reverie_dreams.api.registry.RegistryEntryTranslatable;
import cc.thonly.reverie_dreams.api.registry.SerializableProvider;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.BuiltinObject;
import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.api.registry.RegistryProviderLookup;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Setter
@Getter
public class BeverageProperty implements SerializableProvider<BeverageProperty>, RegistryEntryOwnerBindable<BeverageProperty>, BuiltinObject, RegistryEntryTranslatable {
    public static final Identifier UNDEFINED = ReverieDreams.id("undefined");
    public static final Codec<BeverageProperty> COMPONENT_CODEC = Codec.lazyInitialized(() -> Identifier.CODEC.xmap(BuiltInRegistryProviders.BEVERAGE_PROPERTY::getValue, entry -> {
        Identifier key = BuiltInRegistryProviders.BEVERAGE_PROPERTY.getKey(entry);
        if (key == null) {
            return UNDEFINED;
        }
        return key;
    }));
    public static final StreamCodec<RegistryFriendlyByteBuf, BeverageProperty> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(COMPONENT_CODEC);
    public static final Codec<List<BeverageProperty>> BY_REGISTRY_LIST_CODEC = Codec.lazyInitialized(COMPONENT_CODEC::listOf);

    private Identifier id;
    private final Supplier<MobEffectInstance> effectInstanceFactory;
    private RegistryProviderLookup<BeverageProperty> owner;

    public BeverageProperty() {
        this(() -> new MobEffectInstance(new MobEffectInstance(RDStatusEffects.EMPTY.builtInHolder(), 1)));
    }

    public BeverageProperty(MobEffectInstance mobEffectInstance) {
        this.effectInstanceFactory = () -> new MobEffectInstance(mobEffectInstance);
    }

    public BeverageProperty(Supplier<MobEffectInstance> mobEffectInstanceFactory) {
        this.effectInstanceFactory = mobEffectInstanceFactory;
    }

    public final void use(ServerLevel world, LivingEntity user, ItemStack itemStack) {
        MobEffectInstance effectInstance = this.effectInstanceFactory.get();
        user.addEffect(effectInstance);
        List<MobEffectInstance> effectInstances = new ArrayList<>();
        List<MobEffectInstance> negativeEffectInstances = new ArrayList<>();
        ItemEvent.BEVERAGE_PROPERTY_USE.invoker().onUse(world, user, itemStack, this, effectInstances, negativeEffectInstances);
        effectInstances.forEach(user::addEffect);
        if (!user.hasEffect(RDStatusEffects.ANTI_ALCOHOL.builtInHolder())) {
            negativeEffectInstances.forEach(user::addEffect);
        }
        this.onUse(world, user);
    }

    /**
     * 将本标签产出的正面/负面效果及回调收集到饮用管线中，由管线统一合并后结算到实体。
     */
    public final void collect(ServerLevel world, LivingEntity user, ItemStack itemStack, BeverageConsumeContext ctx) {
        ctx.addPositive(this.effectInstanceFactory.get());
        List<MobEffectInstance> effectInstances = new ArrayList<>();
        List<MobEffectInstance> negativeEffectInstances = new ArrayList<>();
        ItemEvent.BEVERAGE_PROPERTY_USE.invoker().onUse(world, user, itemStack, this, effectInstances, negativeEffectInstances);
        effectInstances.forEach(ctx::addPositive);
        negativeEffectInstances.forEach(ctx::addNegative);
        ctx.addPostAction(() -> this.onUse(world, user));
    }

    public void onUse(ServerLevel world, LivingEntity user) {

    }

    public Boolean is(BeverageProperty property) {
        return this == property || this.getId().equals(property.getId()) || this.hashCode() == property.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return super.equals(obj) || (obj instanceof BeverageProperty property && property.is(this));
    }

    public Component getTooltip() {
        return Component.translatable(this.id.toLanguageKey("beverage_property"));
    }

    @Override
    public String toString() {
        return "BeverageProperty{" +
                "effectInstance=" + effectInstanceFactory +
                ", id=" + id +
                '}';
    }

    @Override
    public String translateKey() {
        return this.id.toLanguageKey("beverage_property");
    }

    @Override
    public Codec<BeverageProperty> getCodec() {
        return COMPONENT_CODEC;
    }

    public record Data(Identifier id, List<Item> items, boolean replace) {
        public Data(Identifier id, List<Item> items) {
            this(id, items, false);
        }

        public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("registry_key").forGetter(Data::id),
                ITEMS_CODEC.fieldOf("properties").forGetter(Data::items),
                Codec.BOOL.optionalFieldOf("replace", false).forGetter(Data::replace)
        ).apply(instance, Data::new));
    }
}
