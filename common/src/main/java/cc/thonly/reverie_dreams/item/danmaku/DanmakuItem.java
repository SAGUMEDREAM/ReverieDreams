package cc.thonly.reverie_dreams.item.danmaku;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuAim;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuTrajectory;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuTrajectoryConfig;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.data.danmaku.trajectory.PlayerTrajectory;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class DanmakuItem extends AbstractDanmakuItem {
    protected DanmakuType type;

    public DanmakuItem(Properties settings) {
        super(settings);
    }

    public void type(DanmakuType type) {
        if (this.type == null) {
            this.type = type;
        }
    }

    public DanmakuType type() {
        return this.type;
    }

    public DanmakuProperties baseProperties() {
        return type == null ? DanmakuProperties.ofDefault() : type.createDanmakuProperties();
    }

    public boolean hasUpgrades(ItemStack stack, DanmakuProperties current) {
        var base = baseProperties();
        return current.count() != base.count() || current.actualSpeed() != base.actualSpeed()
                || current.damage() != base.damage() || !current.templateId().equals(base.templateId())
                || stack.has(RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value());
    }

    @Override
    protected void shootVolley(ServerLevel level, LivingEntity owner, InteractionHand hand,
                               ItemStack stack, DanmakuProperties properties) {
        fire(level, owner, hand, stack, properties, properties.count());
    }

    @Override
    public void shoot(ServerLevel level, LivingEntity user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        var properties = stack.get(RDDataComponentTypes.DANMAKU_PROPERTIES.value());
        if (properties != null) fire(level, user, hand, stack, properties, 1);
    }

    private void fire(ServerLevel level, LivingEntity user, InteractionHand hand, ItemStack ammunition,
                      DanmakuProperties properties, int count) {
        DanmakuTrajectory trajectory = BuiltInRegistryProviders.DANMAKU_TRAJECTORY.getValue(properties.templateId());
        if (trajectory == null || count <= 0) return;
        if (trajectory instanceof PlayerTrajectory template) {
            template.fire(level, user, hand, ammunition);
            return;
        }
        DanmakuTrajectoryConfig config = ammunition.getOrDefault(
                RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value(), DanmakuTrajectoryConfig.EMPTY);
        // Resolve one axis per volley. The trajectory still owns pellet spread and movement.
        var aim = DanmakuAim.projectile(user, user.getEyePosition(), properties.actualSpeed());
        for (int i = 0; i < count; i++) {
            trajectory.run(level, user, ammunition.copy(), user.getX(), user.getEyeY(), user.getZ(),
                    aim.pitch(), aim.yaw(), 0.05f, 0.25f, this, config);
        }
    }
}
