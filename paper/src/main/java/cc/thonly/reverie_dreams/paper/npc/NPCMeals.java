package cc.thonly.reverie_dreams.paper.npc;

import cc.thonly.reverie_dreams.paper.plate.PlateController;
import cc.thonly.reverie_dreams.paper.plate.PlateModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.gamerules.GameRules;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.craftbukkit.entity.CraftWolf;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;

/** Per-carrier state. The two vanilla goals have different tick rates and activation conditions. */
final class NPCMeals {
    private static final NamespacedKey FOOD = Ids.namespacedKey("npc/nutrition");
    private static final NamespacedKey SATURATION = Ids.namespacedKey("npc/saturation");
    private static final NamespacedKey EXHAUSTION = Ids.namespacedKey("npc/exhaustion");
    private final NPCAiService ai;
    private final CraftWolf wolf;
    private final NPCNutrition nutrition;
    private final boolean yuyuko;
    private final PlateGoal plate;
    private final InventoryGoal inventory;
    private NPCNutrition.Snapshot saved;
    private boolean active;

    NPCMeals(NPCAiService ai, org.bukkit.entity.Wolf wolf) {
        this.ai = ai;
        this.wolf = (CraftWolf) wolf;
        this.nutrition = read(wolf.getPersistentDataContainer());
        this.yuyuko = ai.service.roleOf(wolf).id().equals(Ids.MOD_ID + ":yuyuko");
        this.plate = new PlateGoal(this.wolf.getHandle());
        this.inventory = new InventoryGoal(this.wolf.getHandle());
    }

    private static NPCNutrition read(PersistentDataContainer data) {
        return new NPCNutrition(data.getOrDefault(FOOD, PersistentDataType.INTEGER, 20),
                data.getOrDefault(SATURATION, PersistentDataType.INTEGER, 20),
                data.getOrDefault(EXHAUSTION, PersistentDataType.FLOAT, 0f));
    }

    static NPCNutrition.Snapshot saved(org.bukkit.entity.Wolf wolf) {
        return read(wolf.getPersistentDataContainer()).snapshot();
    }

    static void copy(PersistentDataContainer source, PersistentDataContainer target) {
        write(target, read(source).snapshot());
    }

    private static void write(PersistentDataContainer target, NPCNutrition.Snapshot current) {
        target.set(FOOD, PersistentDataType.INTEGER, current.food());
        target.set(SATURATION, PersistentDataType.INTEGER, current.saturation());
        target.set(EXHAUSTION, PersistentDataType.FLOAT, current.exhaustion());
    }

    private void save() {
        var current = nutrition.snapshot();
        if (current.equals(saved)) return;
        boolean visible = saved != null && (current.food() != saved.food() || current.saturation() != saved.saturation());
        write(wolf.getPersistentDataContainer(), current);
        saved = current;
        if (visible) ai.refresh(wolf);
    }

    void enable() {
        active = true;
        save();
        var goals = wolf.getHandle().goalSelector;
        goals.addGoal(1, plate);
        goals.addGoal(2, inventory);
    }

    void disable() {
        active = false;
        var goals = wolf.getHandle().goalSelector;
        goals.removeGoal(plate);
        goals.removeGoal(inventory);
    }

    void inventoryChanged() { inventory.dirty = true; }

    void tick() {
        if (!active || !wolf.isValid() || wolf.isDead() || !wolf.isTicking()
                || Bukkit.getServer().getServerTickManager().isFrozen(wolf)) return;
        var hunger = wolf.getPotionEffect(PotionEffectType.HUNGER);
        int delta = nutrition.tick(wolf.getHealth(), maxHealth(), wolf.getPathfinder().hasPath(),
                hunger == null ? 0 : hunger.getAmplifier());
        save();
        if (delta > 0) wolf.setHealth(Math.min(maxHealth(), wolf.getHealth() + delta));
        else if (delta < 0) {
            var handle = wolf.getHandle();
            handle.hurtServer((ServerLevel) handle.level(), handle.damageSources().starve(), -delta);
        }
    }

    private double maxHealth() { return wolf.getAttribute(Attribute.MAX_HEALTH).getValue(); }

    private boolean canEat() {
        if (!active || wolf.isDead() || !wolf.isValid()) return false;
        if (ai.service.mode(wolf) != NPCMode.WORKING) return true;
        return switch (ai.state(wolf).mode) {
            case COOKING, SERVING, CUSTOMER -> false;
            default -> true;
        };
    }

    private static FoodProperties food(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        var component = stack.getData(DataComponentTypes.FOOD);
        return component != null && NPCNutrition.nourishing(component.nutrition(), component.saturation()) ? component : null;
    }

    private void eat(FoodProperties food) {
        nutrition.eat(food.nutrition(), food.saturation());
        save();
        sound(Sound.ENTITY_PLAYER_BURP);
    }

    private void sound(Sound sound) {
        wolf.getWorld().playSound(wolf.getLocation(), sound, SoundCategory.AMBIENT, .5f,
                .9f + wolf.getHandle().getRandom().nextFloat() * .1f);
    }

    private final class PlateGoal extends MoveToBlockGoal {
        private int chewing;

        PlateGoal(Wolf mob) { super(mob, 1, 15, 1); }

        @Override public double acceptedDistance() { return 2; }
        @Override public boolean shouldRecalculatePath() {
            return tryTicks % 100 == 0 && ai.service.mode(wolf) != NPCMode.STAY;
        }

        @Override protected void moveMobToBlock() {
            if (ai.service.mode(wolf) != NPCMode.STAY) super.moveMobToBlock();
        }

        private PlateController meal(BlockPos at) {
            var plate = PlateModule.loadedAt(wolf.getWorld(), at.asLong());
            return plate != null && plate.available() && !plate.hasRestaurantDish()
                    && food(plate.dish()) != null ? plate : null;
        }

        @Override protected boolean isValidTarget(LevelReader level, BlockPos at) {
            return meal(at) != null && (ai.service.mode(wolf) != NPCMode.STAY
                    || at.above().closerToCenterThan(mob.position(), acceptedDistance()));
        }

        @Override public boolean canUse() {
            return canEat() && nutrition.wantsPlate(wolf.getHealth()) && super.canUse();
        }

        @Override public boolean canContinueToUse() { return canEat() && super.canContinueToUse(); }

        @Override public void start() {
            chewing = 0;
            super.start();
        }

        @Override public void tick() {
            if (isReachedTarget()) {
                if (chewing >= 40) {
                    if (getServerLevel(mob).getGameRules().get(GameRules.MOB_GRIEFING)) {
                        var target = meal(blockPos);
                        if (target != null) {
                            // Revalidate after the walk. Another NPC or a player may already have taken it.
                            var serving = target.takeDish(null, null);
                            if (serving != null) {
                                wolf.swingMainHand();
                                eat(food(serving));
                            }
                        }
                    }
                } else chewing++;
            } else if (mob.getRandom().nextFloat() < .05f) {
                wolf.getWorld().playSound(wolf.getLocation(), Sound.ENTITY_FOX_SNIFF, SoundCategory.AMBIENT, 1, 1);
            }
            super.tick();
        }
    }

    private final class InventoryGoal extends Goal {
        private final Wolf mob;
        private int slot = -1, remaining;
        private ItemStack bite;
        private boolean dirty = true;

        InventoryGoal(Wolf mob) { this.mob = mob; }

        @Override public boolean canUse() {
            return canEat() && nutrition.wantsInventory(wolf.getHealth(), maxHealth(), yuyuko);
        }

        @Override public void start() { dirty = true; }
        @Override public void stop() { slot = -1; remaining = 0; bite = null; }

        private void findFood(ItemStack[] items) {
            dirty = false;
            if (slot >= 0 && bite.isSimilar(items[slot])) return;
            slot = -1;
            bite = null;
            // NPCInventoryImpl.findSlot iterates backwards, skipping all four armour slots.
            for (int i = items.length - 1; i >= 0; i--) {
                if (i >= 18 && i <= 21) continue;
                if (food(items[i]) == null) continue;
                slot = i;
                bite = items[i].asOne();
                remaining = 30;
                break;
            }
        }

        @Override public void tick() {
            if (!canUse()) return;
            // Cache only the particle sample, never the inventory being debited.
            if (dirty) findFood(ai.inventory(wolf));
            if (slot == -1) return;
            if (--remaining <= 0) {
                var items = ai.inventory(wolf);
                var stack = items[slot];
                var component = food(stack);
                if (component == null || !bite.isSimilar(stack)) {
                    findFood(items);
                    return;
                }
                slot = -1;
                bite = null;
                stack.subtract(1);
                ai.inventory(wolf, items);
                eat(component);
                return;
            }
            var point = wolf.getEyeLocation();
            point.add(point.getDirection().multiply(1.0 / 3));
            var random = mob.getRandom();
            wolf.getWorld().spawnParticle(Particle.ITEM, point, 2,
                    random.nextGaussian() * .05, random.nextGaussian() * .05, random.nextGaussian() * .05,
                    random.nextGaussian() * .05, bite);
            if (remaining % 3 == 0) {
                wolf.swingMainHand();
                sound(Sound.ENTITY_GENERIC_EAT);
            }
        }
    }
}
