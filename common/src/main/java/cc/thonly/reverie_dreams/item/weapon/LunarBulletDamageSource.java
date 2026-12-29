package cc.thonly.reverie_dreams.item.weapon;

import net.minecraft.core.RegistryAccess;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuDamageSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Distinguishes a firearm hit while preserving its damage type and attacker attribution.
 */
public final class LunarBulletDamageSource extends DanmakuDamageSource {
    public LunarBulletDamageSource(RegistryAccess registries, ResourceKey<DamageType> type, @Nullable Entity owner) {
        this(registries, type, owner, owner);
    }

    public LunarBulletDamageSource(RegistryAccess registries, ResourceKey<DamageType> type,
                                   @Nullable Entity projectile, @Nullable Entity owner) {
        super(registries, type, projectile, owner);
    }

    @Override
    public boolean is(TagKey<DamageType> tag) {
        // Each pellet and automatic round has its own damage budget. Do not open the victim to other hits.
        return tag == DamageTypeTags.BYPASSES_COOLDOWN || super.is(tag);
    }
}
