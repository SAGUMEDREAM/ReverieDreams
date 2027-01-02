package cc.thonly.reverie_dreams.recipe.type;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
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

import java.util.Objects;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

public class StrengthTableRecipeType extends BaseRecipeType<StrengthTableRecipe> {
    private static StrengthTableRecipeType INSTANCE;
    private boolean examplesPending;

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
        var main = stackList.get(0);
        var off = stackList.get(1);
        var upgrade = evaluateUpgrade(main, off);
        if (upgrade.status() != UpgradeStatus.READY) return List.of();
        return List.of(new StrengthTableRecipe(main.clone(),
                new IngredientStack(off.build().copyWithCount(upgrade.materialCount())), upgrade.output()));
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
        if (!(mainItem instanceof DanmakuItem ammo)) return new Upgrade(null, UpgradeStatus.INVALID);
        var key = RDDataComponentTypes.DANMAKU_PROPERTIES.value();
        var current = mainStack.get(key);
        if (current == null) return new Upgrade(null, UpgradeStatus.INVALID);
        if (!(offItem instanceof SpellCardTemplateItem)) {
            return DanmakuStrengthening.evaluate(mainStack, ammo, offStack, current);
        }
        var template = offStack.get(key);
        if (template == null) return new Upgrade(null, UpgradeStatus.INVALID);
        var config = RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value();
        var nextConfig = offStack.get(config);
        if (template.templateId().equals(current.templateId()) && Objects.equals(nextConfig, mainStack.get(config))) {
            return new Upgrade(null, UpgradeStatus.NO_CHANGE);
        }
        ItemStack previous = installedTemplate(mainStack, ammo, current);
        mainStack.set(key, current.withTemplateId(template.templateId()));
        if (nextConfig == null) mainStack.remove(config);
        else mainStack.set(config, nextConfig);
        mainStack.set(RDDataComponentTypes.INSTALLED_TRAJECTORY.value(),
                ItemStackTemplate.fromNonEmptyStack(offStack.copyWithCount(1)));
        return new Upgrade(new IngredientStack(mainStack), UpgradeStatus.READY, Fee.TEMPLATE, previous);
    }

    private static ItemStack installedTemplate(ItemStack ammo, DanmakuItem item, DanmakuProperties properties) {
        var installed = ammo.get(RDDataComponentTypes.INSTALLED_TRAJECTORY.value());
        if (installed != null && installed.item().value() instanceof SpellCardTemplateItem) {
            return installed.create().copyWithCount(1);
        }
        // Pre-upgrade saves only recorded the trajectory ID and settings.
        var config = RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value();
        if (properties.templateId().equals(item.baseProperties().templateId()) && !ammo.has(config)) {
            return ItemStack.EMPTY;
        }
        var template = DanmakuTemplates.createItemStackTemplate(properties.templateId()).create();
        if (ammo.has(config)) template.set(config, ammo.get(config));
        else template.remove(config);
        return template;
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
                var ranks = DanmakuUpgrades.of(subject);
                if (ranks.total() == 0 && reset.equals(properties) && !subject.isDamaged()) {
                    return new Upgrade(null, UpgradeStatus.NO_CHANGE);
                }
                subject.set(key, reset);
                subject.remove(RDDataComponentTypes.DANMAKU_UPGRADES.value());
                subject.setDamageValue(0);
                return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.RESET,
                        Fee.RESET.levels, 1, DanmakuStrengthening.refunds(ranks));
            }
            if (material.is(Items.MILK_BUCKET)) {
                var returned = installedTemplate(subject, ammo, properties);
                if (returned.isEmpty()) return new Upgrade(null, UpgradeStatus.NO_CHANGE);
                subject.set(key, properties.withTemplateId(ammo.baseProperties().templateId()));
                subject.remove(RDDataComponentTypes.DANMAKU_TRAJECTORY_CONFIG.value());
                subject.remove(RDDataComponentTypes.INSTALLED_TRAJECTORY.value());
                return new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.CLEAR_TEMPLATE,
                        Fee.CLEAR_TEMPLATE.levels, 1, List.of(returned, new ItemStack(Items.BUCKET)));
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

    public enum UpgradeStatus { READY, MISSING_SUBJECT, MISSING_MATERIAL, NEEDS_MATERIAL, INVALID, LIMIT, LEGACY, NO_CHANGE }

    public record Upgrade(IngredientStack output, UpgradeStatus status, Fee fee, int levels,
                          int materialCount, List<ItemStack> returns) {
        public Upgrade(IngredientStack output, UpgradeStatus status, Fee fee, ItemStack returned) {
            this(output, status, fee, fee.levels, 1, returned.isEmpty() ? List.of() : List.of(returned));
        }

        public Upgrade(IngredientStack output, UpgradeStatus status, Fee fee) {
            this(output, status, fee, ItemStack.EMPTY);
        }

        Upgrade(IngredientStack output, UpgradeStatus status) {
            this(output, status, Fee.NONE);
        }

        /** Primary icon for one-slot viewers. All stacks are listed in the preview. */
        public ItemStack returned() {
            return returns.isEmpty() ? ItemStack.EMPTY : returns.getFirst();
        }

        public int cost(boolean creative) {
            return creative ? 0 : levels;
        }

        public boolean canAfford(int available, boolean creative) {
            return status == UpgradeStatus.READY && fee != Fee.NONE && available >= cost(creative);
        }

        public boolean consume(ItemStack subject, ItemStack material, int available, boolean creative,
                               IntConsumer changeLevels) {
            if (subject.getCount() != 1 || subject.isEmpty() || material.isEmpty()
                    || material.getCount() < materialCount || !canAfford(available, creative)) {
                return false;
            }
            subject.shrink(1);
            if (fee != Fee.UNBIND) material.shrink(materialCount);
            if (!creative) changeLevels.accept(-levels);
            return true;
        }
    }

    public enum Fee {
        NONE(0), SPEED(1), DAMAGE(1), TEMPLATE(1), COUNT(1), RAPID(1), PRECISION(1), BIND(2),
        REPAIR(1), REFILL(1), REFILL_FULL(2), RESET(1), CLEAR_TEMPLATE(1), UNBIND(2);

        private final int levels;

        Fee(int levels) {
            this.levels = levels;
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
