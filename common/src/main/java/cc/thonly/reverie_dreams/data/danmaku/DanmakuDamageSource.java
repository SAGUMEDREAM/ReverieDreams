package cc.thonly.reverie_dreams.data.danmaku;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** A fresh source per impact keeps the post-mitigation result even when a totem immediately heals the victim. */
public class DanmakuDamageSource extends DamageSource {
    private float effective = -1;

    public DanmakuDamageSource(RegistryAccess registries, ResourceKey<DamageType> type,
                               @Nullable Entity projectile, @Nullable Entity owner) {
        super(registries.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), projectile, owner);
    }

    void record(float lost) {
        effective = lost;
    }

    public float effectiveOr(float fallback) {
        return effective >= 0 ? effective : Math.max(0, fallback);
    }
}
