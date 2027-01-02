package cc.thonly.reverie_dreams.data.skin;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.api.registry.SerializableProvider;
import cc.thonly.reverie_dreams.api.registry.RegistryEntryOwnerBindable;
import cc.thonly.reverie_dreams.api.registry.RegistryEntryTranslatable;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.api.registry.RegistryProviderLookup;
import cc.thonly.reverie_dreams.util.PlatformContext;
import cc.thonly.reverie_dreams.util.UnitCodec;
import cc.thonly.reverie_dreams.util.skin.SkinFetcher;
import com.mojang.authlib.properties.Property;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;


@Slf4j
public class SkinType implements SerializableProvider<SkinType>, RegistryEntryOwnerBindable<SkinType>, RegistryEntryTranslatable {
    public static final RecordCodecBuilder<SkinType, Identifier> PART = Identifier.CODEC.fieldOf("SkinType").forGetter(SkinType::getId);
    public static final Codec<SkinType> UNIT_CODEC = UnitCodec.unit(SkinType::new);
    public static final Codec<SkinType> CODEC = Codec.lazyInitialized(() -> RecordCodecBuilder.create(x -> x.group(PART).apply(x, BuiltInRegistryProviders.SKIN_TYPE::getValue)));
    public static final Codec<SkinType> MERGED_CODEC = Codec.lazyInitialized(() -> RecordCodecBuilder.create(x -> x.group(PART).apply(x, id -> {
        SkinType builtinSkinType = BuiltInRegistryProviders.SKIN_TYPE.getValue(id);
        if (builtinSkinType != null) {
            return builtinSkinType;
        }
        CustomType customType = BuiltInRegistryProviders.CUSTOM_SKIN_TYPE.getValue(id);
        if (customType != null) {
            return customType;
        }
        return MobSkinTypes.DEFAULT;
    })));

    public static final StreamCodec<RegistryFriendlyByteBuf, SkinType> TRUSTED_STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistriesTrusted(MERGED_CODEC);
    public static final EntityDataSerializer<SkinType> SERIALIZER = EntityDataSerializer.forValueType(TRUSTED_STREAM_CODEC);
    public static final Identifier RECOVERY = ReverieDreams.id("recovery");

    private static final Property PLACEHOLDER = new Property("textures", "ewogICJ0aW1lc3RhbXAiIDogMTcwODU4MzQ0MDY4OSwKICAicHJvZmlsZUlkIiA6ICJiM2E3NjExNGVmMzI0ZjYyYWM4NDRiOWJmNTY1NGFiOSIsCiAgInByb2ZpbGVOYW1lIiA6ICJNcmd1eW1hbnBlcnNvbiIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS9lODRjY2E2ZGVhNjhlN2UzYzZhNDJiYTQ2YTNhN2ZlODdlZDY3YTk3ZmRjOTRlNTY0NzI1YTc0ZTYxYjBmOTI3IgogICAgfQogIH0KfQ==",
            "x/b2EYJFrRIkSl5TviHdKoZcwBmmDt0RfAa2y0oTK3n/YZ2xco3rl/D60NN5CSWK24Ui0VaGQ66SdrKV742aXjiNAKzOTxga3IEHSaCTN/to9jrvKHvz0esyAGiLFB98co9o4nZyGClTlzieW0dHexPmyfa6g8MTlS/T3kjACDIT8OQvSkl95U2iMnvvmqfLnZ9l7WlvEkD9+gjNg8dRUFwMGVGVRz2hCYHR6WxjOJEpqbYMMRMJgKBXRzKVCwxy7cDW+warLZL7BwV8pYZVv4FOc8epaJm3JsTbwp7eTMxb+o8rSupv1Aoq52iJwZfk4x+c0rRS/xCfc+d1bY1UfLG6s2NnwvUJpMJ3VdSMVcRZ5QecGX+OU8ZVdi+VWAZncZ4csrcZ1KqI30EeA6ztccTaarA6nmwghGzNUi+bXCUJctnzBXpjL7eErgrTeHso8JgmOpybMeu+UefDWIw1fbRWjRuX5l9/VRZp3zR4wfSu7NMuKANx/cmx0almu4ef0qeN9PZ39fjOoxwEQvaGbeq2pH0+2HCE9hHnWoH6RXFuCFTnnQkc8TsFNOWQVrY6alg1X6wWS2tzfuIzzW/EjM6Wl3qpNDd4VaVHWUNfq6xGp+F+kpymaKrCGvSxAQiLrJ/kK0SK5kAW16kKedkiSFji3dmdBlrYbTitNRFPXRg=");

    @Setter
    @Getter
    protected Identifier id;
    private volatile Property property;
    @Getter
    private volatile SkinConfig config;
    private CompletableFuture<Boolean> pending;
    private long generation;
    @Getter
    @Setter
    @ToString.Exclude
    private RegistryProviderLookup<SkinType> owner;
    @Setter
    @Getter
    private boolean slim;

    private SkinType() {
    }

    public SkinType(Identifier id) {
        this.id = id;
        this.slim = true;
    }

    @Override
    public String translateKey() {
        Property property = this.getProperty();
        return property.name() + "|" + this.id;
    }

    public Identifier getTexture() {
        return Identifier.fromNamespaceAndPath(this.id.getNamespace(), "entity/player/skin/%s".formatted(this.id.getPath()));
    }

    public Property getProperty() {
        if (config == null) {
            return PLACEHOLDER;
        }
        if (!PlatformContext.hasPolymer()) {
            return new Property("builtin", "builtin", "builtin");
        }
        Property current = property;
        if (current != null) {
            return current;
        }
        MinecraftServer server = ReverieDreams.getServer();
        if (server != null && server.isSameThread()) {
            cacheProperty(server);
        }
        return PLACEHOLDER;
    }

    /** Called on the server thread. Concurrent viewers share one request per binding. */
    public synchronized CompletableFuture<Boolean> cacheProperty(MinecraftServer server) {
        if (config == null) {
            return CompletableFuture.completedFuture(false);
        }
        if (property != null && property != PLACEHOLDER) {
            return CompletableFuture.completedFuture(true);
        }
        if (pending != null && !pending.isDone()) {
            return pending;
        }
        long expected = generation;
        pending = SkinFetcher.request(config).handleAsync((resolved, failure) -> {
            synchronized (this) {
                if (generation != expected || ReverieDreams.getServer() != server) {
                    return false;
                }
                if (failure != null) {
                    log.error("Cannot cache skin {}", id, failure);
                    property = PLACEHOLDER;
                } else {
                    property = resolved.orElse(PLACEHOLDER);
                }
                return property != PLACEHOLDER;
            }
        }, server);
        return pending;
    }

    public synchronized void setProperty(Property value) {
        generation++;
        pending = null;
        property = value;
    }

    public synchronized void setConfig(SkinConfig config) {
        this.config = config;
        setProperty(null);
    }

    public void bindConfig(SkinConfig config) {
        setConfig(config);
    }

    public void unbind() {
        setConfig(null);
    }

    public boolean is(SkinType skinType) {
        return Objects.equals(this.id, skinType.id);
    }

    @Override
    public String toString() {
        return "SkinType{" +
                "id=" + id +
                ", slim=" + slim +
                '}';
    }

    @Override
    public Codec<SkinType> getCodec() {
        return CODEC;
    }

    public static void onReload(ResourceManager manager) {
        for (SkinType skinType : BuiltInRegistryProviders.SKIN_TYPE.values()) {
            skinType.unbind();
        }
    }
}
