package cc.thonly.reverie_dreams.fabric.mixin.farmersdelight;

import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;


@Pseudo
@Mixin(CuttingBoardRecipe.class)
public class CuttingBoardRecipeMixin {
    @Final
    @Shadow
    @Mutable
    private Ingredient input;
}
