package cc.thonly.reverie_dreams.entity.projectile;

import cc.thonly.reverie_dreams.item.prop.OfudaEffects;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class ThrownSealingOfuda extends ThrowableItemProjectile {
    public ThrownSealingOfuda(EntityType<? extends ThrownSealingOfuda> type, Level level) { super(type, level); }
    public ThrownSealingOfuda(Level level, LivingEntity owner, ItemStack stack) {
        super(RDEntityTypes.THROWN_SEALING_OFUDA.get(), owner, level, stack);
    }
    @Override public Item getDefaultItem() { return RDOfudaItems.SEALING_OFUDA.asItem(); }
    @Override public void tick() { super.tick(); if (!level().isClientSide() && tickCount > 100) discard(); }
    @Override protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity target)
            OfudaEffects.seal(server, target, getOwner() instanceof LivingEntity owner ? owner : null);
    }
    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) discard();
    }
}
