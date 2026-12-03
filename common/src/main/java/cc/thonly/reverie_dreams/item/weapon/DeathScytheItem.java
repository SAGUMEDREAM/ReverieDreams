package cc.thonly.reverie_dreams.item.weapon;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import cc.thonly.reverie_dreams.api.registry.tag.ConventionalEntityTypeTags;
import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import cc.thonly.reverie_dreams.item.base.SwordItem;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;


public class DeathScytheItem extends SwordItem {
    public static final ToolMaterial TOOL_MATERIAL = new ToolMaterial(RDBlockTags.EMPTY, 1200, 7.5f, 4.5f, 12, ItemTags.NETHERITE_TOOL_MATERIALS);

    public DeathScytheItem(float attackDamage, float attackSpeed, Properties settings) {
        super(TOOL_MATERIAL, attackDamage, attackSpeed, settings.component(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(Identifier.withDefaultNamespace("base_attack_range"), 3.0f, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND).build()));
    }

    public static boolean canDrain(LivingEntity target, LivingEntity attacker) {
        if (attacker.isAlliedTo(target) || target instanceof TamableAnimal pet && pet.isTame()) {
            return false;
        }
        return target instanceof Enemy
                || target.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES)
                || target instanceof AbstractNPCEntity npc
                    && npc.getOwner() == null && npc.getTarget() == attacker;
    }

    public static void rollDrain(ServerLevel level, LivingEntity target, LivingEntity attacker) {
        if (level.getRandom().nextFloat() < 0.39f) {
            attacker.heal(1.5f);
            level.playSound(null, target.getOnPos(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }
}
