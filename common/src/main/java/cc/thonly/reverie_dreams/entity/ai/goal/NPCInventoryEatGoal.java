package cc.thonly.reverie_dreams.entity.ai.goal;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.entity.npc.container.NPCFoodDataContainer;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.skin.GensokyoSkinTypes;
import cc.thonly.reverie_dreams.restaurant.RestaurantService;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.phys.Vec3;

@SuppressWarnings("resource")
public class NPCInventoryEatGoal extends Goal {
    private final BaseNPCLikeEntity maid;
    int slot = -1;
    int dealyTick = 0;

    public NPCInventoryEatGoal(BaseNPCLikeEntity maid) {
//        this.setControls(EnumSet.of(Goal.Control.MOVE));
        this.maid = maid;
    }


    @Override
    public boolean canUse() {
        if (RestaurantService.isRestaurantShift(maid))
            return false;
        NPCFoodDataContainer foodData = this.maid.getFoodData();
        // Legacy entities without a role can only be identified by their original skin.
        boolean yuyuko = this.maid instanceof NPCSimpleEntity npc && !npc.getRoleType().isVirtual()
                ? npc.getRoleType() == NPCRoleTypes.YUYUKO
                : this.maid.getSkinType() == GensokyoSkinTypes.YUYUKO;
        if (yuyuko) {
            return foodData.getNutrition() < 20;
        }
        return (foodData.getNutrition() < 20 && maid.getHealth() < this.maid.getMaxHealth()) || foodData.getNutrition() < 10;
    }

    @Override
    public void start() {
        findFood();
    }

    @Override
    public void tick() {
        this.dealyTick--;
        ServerLevel world = (ServerLevel) this.maid.level();
        if (this.dealyTick <= 0) {
            stop();
            return;
        }
        if (this.slot == -1) {
            findFood();
            return;
        }
        ItemStack stack = this.maid.getInventory().getItem(this.slot);
        if (NPCFoodDataContainer.isNourishing(stack)) {

            Vec3 eyePos = this.maid.getEyePosition();

            //干饭粒子
            world.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack)), // 粒子类型 + 物品
                    eyePos.x + this.maid.getLookAngle().x / 3.0, eyePos.y, eyePos.z + this.maid.getLookAngle().x / 3.0,
                    2,
                    world.getRandom().nextGaussian() * 0.05, world.getRandom().nextGaussian() * 0.05, world.getRandom().nextGaussian() * 0.05
                    , world.getRandom().nextGaussian() * 0.05
            );
            //干饭声音
            if (this.dealyTick % 3 == 0) {
                this.maid.swing(InteractionHand.MAIN_HAND);
                world.playSound(
                        null,
                        this.maid.getX(),
                        this.maid.getY(),
                        this.maid.getZ(),
                        SoundEvents.GENERIC_EAT,
                        SoundSource.AMBIENT,
                        0.5F,
                        Mth.randomBetween(world.getRandom(), 0.9F, 1.0F)
                );
            }
        } else
            findFood();
        super.tick();
    }


    @Override
    public void stop() {
        //double speed = maid.getAttributeBaseValue(EntityAttributes.MOVEMENT_SPEED);
        //maid.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED).setBaseValue(speed*2);
        eat();
        this.dealyTick = 30;
        this.slot = -1;
        //重置槽位/延迟 避免重复吃 我不知道为啥他会调用2次stop
        super.stop();
    }

    private boolean findFood() {
        Integer slot = maid.getInventory().findSlot(NPCFoodDataContainer::isNourishing);
        if (slot == null) {
            this.slot = -1;
            return false;
        } else {
            this.slot = slot;
            this.dealyTick = 30;
        }
        return true;
    }

    public void eat() {
        ServerLevel world = (ServerLevel) maid.level();
        if (this.dealyTick > 0 || this.slot == -1 || RestaurantService.isRestaurantShift(maid)) {
            return;
        }
        ItemStack stack = this.maid.getInventory().getItem(this.slot);
        if (NPCFoodDataContainer.isNourishing(stack)) {
            DataComponentMap components = stack.getComponents();
            FoodProperties foodComponent = components.get(DataComponents.FOOD);
            NPCFoodDataContainer foodData = this.maid.getFoodData();
            if (foodComponent != null) {
                int nutritionValue = foodComponent.nutrition();
                int saturationValue = Math.round(foodComponent.saturation());
                foodData.setNutrition(foodData.getNutrition() + nutritionValue);
                foodData.setSaturation(foodData.getSaturation() + saturationValue);
                stack.shrink(1);
                world.playSound(
                        null,
                        this.maid.getX(),
                        this.maid.getY(),
                        this.maid.getZ(),
                        SoundEvents.PLAYER_BURP,
                        SoundSource.AMBIENT,
                        0.5F,
                        Mth.randomBetween(world.getRandom(), 0.9F, 1.0F)
                );
            }
        }
    }

}
