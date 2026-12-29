package cc.thonly.reverie_dreams.recipe.type;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.recipe.view.StrengthTableExamples;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.item.template.SpellCardTemplateItem;
import cc.thonly.reverie_dreams.item.weapon.WeaponMaintenance;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.recipe.RecipeResourceLoader;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StrengthTableRecipeType extends BaseRecipeType<StrengthTableRecipe> {
    private static StrengthTableRecipeType INSTANCE;
    private boolean examplesPending;
    private static final float MAX_SPEED = 2.5f;
    private static final int MAX_COUNT = 3;
    private static final float MAX_DAMAGE = 5.5f;

    public StrengthTableRecipeType() {
        INSTANCE = this;
    }

    public static synchronized StrengthTableRecipeType getInstance() {
        return INSTANCE;
    }

    @Override
    public void reload(ResourceManager manager) {
        RecipeResourceLoader.load(manager, this.getTypeId() + "_recipe",
                id -> id.getNamespace().equals(ReverieDreams.MOD_ID), this.getCodec(), this::add);
        // The initial data reload precedes vanilla item component and tag binding.
        examplesPending = true;
    }

    private synchronized void prepareExamples() {
        if (!examplesPending || !Items.IRON_SWORD.builtInRegistryHolder().areComponentsBound()) return;
        var examples = StrengthTableExamples.create(this);
        examples.forEach(this::add);
        examplesPending = false;
        assignRawId();
    }

    @Override
    public Map<Identifier, StrengthTableRecipe> getRegistryView() {
        prepareExamples();
        return super.getRegistryView();
    }

    @Override
    public List<StrengthTableRecipe> values() {
        prepareExamples();
        return super.values();
    }

    @Override
    public CompoundTag encodeTags() {
        prepareExamples();
        return super.encodeTags();
    }

    @Override
    public StrengthTableRecipeType removeAll() {
        examplesPending = false;
        super.removeAll();
        return this;
    }

    @Override
    public void bootstrap() {

    }

    @Override
    public List<StrengthTableRecipe> getMatches(List<IngredientStack> stackList) {
        if (stackList.size() < 2) {
            return List.of();
        }
        List<StrengthTableRecipe> recipe = new ArrayList<>();
        IngredientStack main = stackList.get(0);
        IngredientStack off = stackList.get(1);
        IngredientStack output = this.tryGetOutput(main, off);
        if (output != null) {
            IngredientStack mainClone = main.clone();
            IngredientStack offClone = off.clone();
            IngredientStack outputClone = output.clone();
            mainClone.build().setCount(1);
            offClone.build().setCount(1);
            recipe.add(new StrengthTableRecipe(mainClone, offClone, outputClone));
        }
        return recipe;
    }

    public IngredientStack tryGetOutput(IngredientStack main, IngredientStack off) {
        return this.evaluateUpgrade(main, off).output();
    }

    public Upgrade evaluateUpgrade(IngredientStack main, IngredientStack off) {
        ItemStack mainStack = main.getLazyStack().copy();
        ItemStack offStack = off.getLazyStack().copy();
        if (mainStack.isEmpty()) return new Upgrade(null, UpgradeStatus.MISSING_SUBJECT);
        if (offStack.isEmpty()) return new Upgrade(null, UpgradeStatus.MISSING_MATERIAL);
        if (mainStack.getCount() != 1) return new Upgrade(null, UpgradeStatus.INVALID);
        Upgrade maintenance = maintenance(mainStack, offStack);
        if (maintenance != null) return maintenance;
        Item mainItem = mainStack.getItem();
        Item offItem = offStack.getItem();
        if (offItem instanceof DanmakuItem && BoundDanmaku.canBind(mainStack, offStack)) {
            mainStack.set(RDDataComponentTypes.BOUND_DANMAKU.value(), ItemStackTemplate.fromNonEmptyStack(offStack));
            return new Upgrade(new IngredientStack(mainStack), UpgradeStatus.READY, Fee.BIND);
        }
        boolean isDanmakuItem = mainItem instanceof DanmakuItem;
        boolean isSpellCardTemplate = offItem instanceof SpellCardTemplateItem;
        boolean isSpeedItem = RDItems.SPEED_FEATHER.value() == offItem;
        boolean isSlime = offItem == Items.SLIME_BLOCK;
        boolean isIronSword = offItem == Items.IRON_SWORD;
        if (isDanmakuItem && isSpellCardTemplate) {
            DanmakuProperties component = mainStack.getOrDefault(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), DanmakuProperties.ofDefault());
            DanmakuProperties properties = offStack.get(RDDataComponentTypes.DANMAKU_PROPERTIES.value());
            if (properties != null) {
                mainStack.set(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), component.withTemplateId(properties.templateId()));
                var trajectoryConfig = offStack.get(RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value());
                if (trajectoryConfig != null) {
                    mainStack.set(RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value(), trajectoryConfig);
                } else {
                    mainStack.remove(RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value());
                }
                return new Upgrade(new IngredientStack(mainStack), UpgradeStatus.READY, Fee.TEMPLATE);
            }
        }
        if (isDanmakuItem && isSpeedItem) {
            DanmakuProperties component = mainStack.getOrDefault(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), DanmakuProperties.ofDefault());
            // 统一到“实际速度”，避免旧物品（speed_version=0）每次强化都残留旧语义
            float speed = component.actualSpeed();
            float sum = speed + 0.25f;
            if (sum <= MAX_SPEED) {
                mainStack.set(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), component
                        .withSpeed(sum)
                        .withSpeedVersion(DanmakuProperties.CURRENT_SPEED_VERSION));
                return new Upgrade(new IngredientStack(mainStack), UpgradeStatus.READY, Fee.SPEED);
            }
            return new Upgrade(null, UpgradeStatus.LIMIT);
        }
        if (isDanmakuItem && isSlime) {
            DanmakuProperties component = mainStack.getOrDefault(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), DanmakuProperties.ofDefault());
            int count = component.count();
            int sum = count + 1;
            if (sum < MAX_COUNT) {
                mainStack.set(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), component.withCount(sum));
                return new Upgrade(new IngredientStack(mainStack), UpgradeStatus.READY, Fee.COUNT);
            }
            return new Upgrade(null, UpgradeStatus.LIMIT);
        }
        if (isDanmakuItem && isIronSword) {
            DanmakuProperties component = mainStack.getOrDefault(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), DanmakuProperties.ofDefault());
            float sum = component.damage() + 0.25f;
            if (sum < MAX_DAMAGE) {
                mainStack.set(RDDataComponentTypes.DANMAKU_PROPERTIES.value(), component.withDamage(sum));
                return new Upgrade(new IngredientStack(mainStack), UpgradeStatus.READY, Fee.DAMAGE);
            }
            return new Upgrade(null, UpgradeStatus.LIMIT);
        }
        return new Upgrade(null, UpgradeStatus.INVALID);
    }

    private static Upgrade maintenance(ItemStack subject, ItemStack material) {
        var binding = RDDataComponentTypes.BOUND_DANMAKU.value();
        ItemStackTemplate bound = subject.get(binding);
        if (bound != null && bound.item().value() instanceof DanmakuItem && material.is(Items.SHEARS)) {
            if (material.isBroken()) return new Upgrade(null, UpgradeStatus.INVALID);
            subject.remove(binding);
            return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.UNBIND, bound.create());
        }

        boolean powerBlock = material.is(RDItemTags.POWER_BLOCK);
        boolean refill = powerBlock || material.is(RDItems.POWER.asItem());
        // On a bound weapon, P materials always target the ammunition, even when full.
        if (refill && (bound != null || subject.getItem() instanceof DanmakuItem)) {
            ItemStack ammo = bound == null ? subject : bound.create();
            var properties = ammo.get(RDDataComponentTypes.DANMAKU_PROPERTIES.value());
            if (!(ammo.getItem() instanceof DanmakuItem) || properties == null || properties.infinite() || !ammo.isDamaged()) {
                return new Upgrade(null, UpgradeStatus.NO_CHANGE);
            }
            repair(ammo, powerBlock ? 100 : 15);
            if (bound != null) subject.set(binding, ItemStackTemplate.fromNonEmptyStack(ammo));
            return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, powerBlock ? Fee.REFILL_FULL : Fee.REFILL);
        }
        if (subject.getItem() instanceof DanmakuItem ammo) {
            var key = RDDataComponentTypes.DANMAKU_PROPERTIES.value();
            var properties = subject.get(key);
            if (properties == null) return new Upgrade(null, UpgradeStatus.INVALID);
            if (material.is(RDItems.DANMAKU_CORE.asItem())) {
                var base = ammo.baseProperties();
                var reset = properties.withDamage(base.damage()).withCount(base.count())
                        .withSpeed(base.speed()).withSpeedVersion(base.speedVersion());
                if (reset.equals(properties) && !subject.isDamaged()) return new Upgrade(null, UpgradeStatus.NO_CHANGE);
                subject.set(key, reset);
                subject.setDamageValue(0);
                return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.RESET);
            }
            if (material.is(Items.MILK_BUCKET)) {
                var config = RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value();
                var template = ammo.baseProperties().templateId();
                if (properties.templateId().equals(template) && !subject.has(config)) {
                    return new Upgrade(null, UpgradeStatus.NO_CHANGE);
                }
                subject.set(key, properties.withTemplateId(template));
                subject.remove(config);
                return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.CLEAR_TEMPLATE, new ItemStack(Items.BUCKET));
            }
        }
        if (WeaponMaintenance.canRepair(subject.getItem()) && WeaponMaintenance.materials(subject).anyMatch(material::is)) {
            if (!subject.isDamaged()) return new Upgrade(null, UpgradeStatus.NO_CHANGE);
            repair(subject, 25);
            return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.REPAIR);
        }
        return null;
    }

    private static void repair(ItemStack stack, int percent) {
        int restored = (int) Math.ceil(stack.getMaxDamage() * (percent / 100.0));
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - restored));
    }

    public enum UpgradeStatus { READY, MISSING_SUBJECT, MISSING_MATERIAL, INVALID, LIMIT, NO_CHANGE }

    public record Upgrade(IngredientStack output, UpgradeStatus status, Fee fee, ItemStack returned) {
        public Upgrade(IngredientStack output, UpgradeStatus status, Fee fee) {
            this(output, status, fee, ItemStack.EMPTY);
        }

        private Upgrade(IngredientStack output, UpgradeStatus status) {
            this(output, status, Fee.NONE);
        }
    }

    public enum Fee {
        NONE(0), SPEED(1), DAMAGE(1), TEMPLATE(1), COUNT(2), BIND(2),
        REPAIR(1), REFILL(1), REFILL_FULL(2), RESET(1), CLEAR_TEMPLATE(1), UNBIND(2);

        private final int levels;

        Fee(int levels) {
            this.levels = levels;
        }

        public int cost(boolean creative) {
            return creative ? 0 : levels;
        }

        public boolean canAfford(int available, boolean creative) {
            return this != NONE && available >= cost(creative);
        }

        public boolean consume(ItemStack subject, ItemStack material, int available, boolean creative,
                               java.util.function.IntConsumer changeLevels) {
            if (subject.isEmpty() || material.isEmpty() || !canAfford(available, creative)) {
                return false;
            }
            subject.shrink(1);
            if (this != UNBIND) material.shrink(1);
            if (!creative) {
                changeLevels.accept(-levels);
            }
            return true;
        }
    }

    @Override
    public Boolean isMatch(IngredientStack input, IngredientStack recipe) {
        return false;
    }

    @Override
    public Codec<StrengthTableRecipe> getCodec() {
        return StrengthTableRecipe.CODEC;
    }

    @Override
    public String getTypeId() {
        return "strength_table";
    }

    @Override
    public Identifier getId() {
        return ReverieDreams.id(this.getTypeId());
    }
}
