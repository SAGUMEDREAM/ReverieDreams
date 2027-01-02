package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.api.registry.RegistryEntryOwnerBindable;
import cc.thonly.reverie_dreams.api.registry.RegistryEntryTranslatable;
import cc.thonly.reverie_dreams.api.registry.SerializableProvider;
import cc.thonly.reverie_dreams.registry.BuiltInBiRegistryProviders;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.BuiltinObject;
import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import cc.thonly.reverie_dreams.api.registry.RegistryProviderLookup;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.util.item.ItemStackTemplateHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.registry.registries.RegistrySupplier;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Tuple;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.UseCooldown;

import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

@Setter
@Getter
@ToString
public class DanmakuType implements SerializableProvider<DanmakuType>, RegistryEntryOwnerBindable<DanmakuType>, RegistryEntryTranslatable, BuiltinObject {
    public static final Codec<DanmakuType> CODEC = Codec.lazyInitialized(() -> RecordCodecBuilder.create(instance ->
            instance.group(
                    Identifier.CODEC.fieldOf("registry_key").forGetter(DanmakuType::getId),
                    ResourceKey.codec(Registries.DAMAGE_TYPE).fieldOf("damage_type").forGetter(DanmakuType::getDamageType),
                    Codec.FLOAT.fieldOf("damage").forGetter(DanmakuType::getDamage),
                    Codec.FLOAT.fieldOf("scale").forGetter(DanmakuType::getScale),
                    Codec.FLOAT.fieldOf("speed").forGetter(DanmakuType::getSpeed),
                    Codec.BOOL.fieldOf("tile").forGetter(DanmakuType::isTile),
                    Codec.BOOL.fieldOf("infinite").forGetter(DanmakuType::isInfinite),
                    Codec.INT.optionalFieldOf("speed_version", 0).forGetter(DanmakuType::getSpeedVersion),
                    Codec.INT.optionalFieldOf("durability", 120).forGetter(DanmakuType::getDurability),
                    Codec.INT.optionalFieldOf("cooldown_ticks", 10).forGetter(DanmakuType::getCooldownTicks),
                    Codec.FLOAT.optionalFieldOf("hitbox_scale", -1.0f).forGetter(DanmakuType::getHitboxScale)
            ).apply(instance, DanmakuType::getOrCreate)
    ));

    private Identifier id;
    private final ResourceKey<DamageType> damageType;
    private final float damage;
    private final float scale;
    private final float speed;
    private final boolean tile;
    private final boolean infinite;
    /**
     * 0 = 旧数据（实际速度 = speed / 2），1 = 新数据（speed 即实际速度）。
     */
    private final int speedVersion;
    /**
     * Number of shots before the dyeItem breaks; also a per-type power budget.
     */
    private final int durability;
    /**
     * Per-use cooldown; independent from the dyeItem's legacy display component.
     */
    private final int cooldownTicks;
    /**
     * Explicit collision scale; {@code <= 0} derives it from {@link #scale}.
     */
    private final float hitboxScale;
    private ItemDelegate itemHolder;
    private BaseDanmakuEntity.HitCallback hitFactory;
    private RegistryProviderLookup<DanmakuType> owner;
    private boolean deleteFromList = false;

    public DanmakuType(Identifier id, ResourceKey<DamageType> damageType, float damage, float scale, float speed,
                       boolean tile, boolean infinite, int speedVersion) {
        this(id, damageType, damage, scale, speed, tile, infinite, speedVersion, 120, 10, -1.0f);
    }

    public DanmakuType(Identifier id, ResourceKey<DamageType> damageType, float damage, float scale, float speed,
                       boolean tile, boolean infinite, int speedVersion, int durability, int cooldownTicks,
                       float hitboxScale) {
        this.id = id;
        this.damageType = damageType;
        this.damage = damage;
        this.scale = scale;
        this.speed = speed;
        this.tile = tile;
        this.infinite = infinite;
        this.speedVersion = speedVersion;
        this.durability = Math.max(1, durability);
        this.cooldownTicks = Math.max(0, cooldownTicks);
        this.hitboxScale = hitboxScale;
        this.createItemEntry();
    }

    public static DanmakuType getOrCreate(Identifier id, ResourceKey<DamageType> damageType, float damage, float scale,
                                          float speed, boolean tile, boolean infinite, int speedVersion,
                                          int durability, int cooldownTicks, float hitboxScale) {
        DanmakuType type = BuiltInRegistryProviders.DANMAKU_TYPE.getValue(id);
        if (type == null) {
            return new DanmakuType(id, damageType, damage, scale, speed, tile, infinite, speedVersion,
                    durability, cooldownTicks, hitboxScale);
        }
        return type;
    }

    /**
     * Collision scale actually used by the entity, including the legacy scale fallback.
     */
    public float effectiveHitboxScale() {
        return this.hitboxScale > 0.0f ? this.hitboxScale : this.scale;
    }

    public float cooldownSeconds() {
        return this.cooldownTicks / 20.0f;
    }

    /**
     * 实际飞行速度（格/tick），自动兼容旧数据包/旧物品。
     */
    public float actualSpeed() {
        return this.speedVersion >= DanmakuProperties.CURRENT_SPEED_VERSION ? this.speed : this.speed * 0.5f;
    }

    @Override
    public String translateKey() {
        return this.itemHolder.asItem().getDescriptionId();
    }

    public DanmakuShape toShape() {
        for (Map.Entry<ResourceKey<DanmakuShape>, DanmakuShape> mapEntry : BuiltInRegistryProviders.DANMAKU_SHAPE.entrySet()) {
            DanmakuShape shape = mapEntry.getValue();
            if (shape.getType() == this) {
                return shape;
            }
        }
        return new DanmakuShape(this);
    }

    public void createItemEntry() {
        RegistrySupplier<Item> itemSupplier = MCBuiltInRegistries.ITEM.register(this.getItemId().getPath(), () -> {
                    DanmakuItem item = new DanmakuItem(new Item.Properties()
                            .setId(RDItems.keyOf(this.getItemId().getPath()))
                            .component(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), this.createDanmakuProperties())
                            .component(DataComponents.USE_COOLDOWN, new UseCooldown(this.cooldownSeconds(), Optional.of(Identifier.parse(UUID.randomUUID().toString()))))
                            .durability(this.durability)
                            .component(DataComponents.DYED_COLOR, new DyedItemColor(14606046))
                            .component(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, new ReferenceLinkedOpenHashSet<>(List.of(DataComponents.DYED_COLOR))))
                            .repairable(RDItemTags.DANMAKU_REPAIR_ACCEPTABLE_ITEM));
                    item.type(this);
                    return item;
                }
        );
        this.itemHolder = ItemDelegate.of(itemSupplier);
    }

    public Supplier<List<Tuple<Item, ItemStackTemplate>>> getColorPairs() {
        return () -> {
            List<Tuple<Item, ItemStackTemplate>> pairList = new LinkedList<>();
            for (ItemColor itemColor : BuiltInBiRegistryProviders.ITEM_COLOR.values()) {
                pairList.add(new Tuple<>(itemColor.dyeItem().value(), this.getColoredTemplate(itemColor)));
            }
            return pairList;
        };
    }

    /** Shared template; create a stack before applying instance-specific changes. */
    @SuppressWarnings("OptionalGetWithoutIsPresent")
    public ItemStackTemplate getColoredTemplate(ItemColor itemColor) {
        return itemColor.view(ColorDanmakuTypeItemStackTemplate.class).getOrCreate(this.id, () -> {
            int color = itemColor.color().intValue();
            ItemStackTemplate template = new ItemStackTemplate(this.itemHolder.asItem());

            Component hoverName = ItemStackTemplateHelper.getHoverName(template);
            Style style = hoverName.getStyle().withColor(brighten(color, 1.25f));
            Component colored = hoverName.copy().setStyle(style);

            String gid = "%s_%s_%s".formatted(
                    template.item().unwrapKey().get().identifier(),
                    itemColor.dyeItem().unwrapKey().get().identifier(),
                    color
            );

            UUID uuid = UUID.nameUUIDFromBytes(gid.getBytes(StandardCharsets.UTF_8));

            ItemStackTemplateHelper.modify(template, (old, modifier) -> {
                modifier.set(DataComponents.ITEM_NAME, colored);
                modifier.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
                modifier.set(
                        DataComponents.USE_COOLDOWN,
                        new UseCooldown(
                                0.5f,
                                Optional.of(Identifier.parse(uuid.toString()))
                        )
                );
            });
            return new ColorDanmakuTypeItemStackTemplate(template);
        }).template();
    }


    private int brighten(int color, float factor) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        r = Math.min(255, (int) (r * factor));
        g = Math.min(255, (int) (g * factor));
        b = Math.min(255, (int) (b * factor));

        return (r << 16) | (g << 8) | b;
    }

    public Identifier getItemId() {
        return Identifier.fromNamespaceAndPath(this.id.getNamespace(), "danmaku/" + this.id.getPath());
    }

    public DanmakuType unlist() {
        this.deleteFromList = true;
        return this;
    }

    public DanmakuProperties createDanmakuProperties() {
        return new DanmakuProperties(
                ReverieDreams.id("single"),
                1,
                this.damage,
                this.damageType,
                this.scale,
                this.actualSpeed(),
                0,
                this.tile,
                this.infinite,
                DanmakuProperties.CURRENT_SPEED_VERSION,
                this.effectiveHitboxScale()
        );
    }

    @Override
    public Codec<DanmakuType> getCodec() {
        return CODEC;
    }

    public record ColorDanmakuTypeItemStackTemplate(ItemStackTemplate template) {

    }
}
