package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.trajectory.PlayerTrajectoryType;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractRecipeTypeProvider;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.base.RoleCard;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class GensokyoAltarRecipeProvider extends AbstractRecipeTypeProvider {
    public final Factory<GensokyoAltarRecipe> factory = this.getOrCreateFactory(RecipeManager.GENSOKYO_ALTAR, GensokyoAltarRecipe.class);

    public GensokyoAltarRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    public void configured(HolderLookup.Provider provider) {
        this.configuredRecipe();
        this.configuredRoleCardRecipe();
        this.trajectoryTemplate(PlayerTrajectoryType.STAR_FORK, Items.GUNPOWDER, Items.GLOWSTONE_DUST);
        this.trajectoryTemplate(PlayerTrajectoryType.PLUNGE_SHOT, Items.PHANTOM_MEMBRANE, Items.QUARTZ);
        this.trajectoryTemplate(PlayerTrajectoryType.GROUND_SKIMMER, Items.RABBIT_FOOT, Items.SLIME_BALL);
        this.trajectoryTemplate(PlayerTrajectoryType.PROXIMITY_SEED, Items.TRIPWIRE_HOOK, Items.REDSTONE);
        // Acquisition before the corresponding STG challenges exist.
        this.trajectoryTemplate(PlayerTrajectoryType.LANE_SWEEP, Items.COPPER_BLOCK, Items.REPEATER);
        this.trajectoryTemplate(PlayerTrajectoryType.SHORT_GUIDANCE, Items.SPYGLASS, Items.BREEZE_ROD);
        this.trajectoryTemplate(PlayerTrajectoryType.INTERCEPT_SHOT, Items.AMETHYST_SHARD, Items.PRISMARINE_SHARD);
    }

    private void trajectoryTemplate(PlayerTrajectoryType type, Item material, Item catalyst) {
        this.factory.register(ReverieDreams.id("danmaku_trajectory/" + type.id().getPath()), new GensokyoAltarRecipe(
                this.ofItem(Items.PAPER),
                List.of(this.ofEmpty(), this.ofItem(material), this.ofEmpty(), this.ofItem(RDItems.POWER, 2),
                        this.ofItem(RDItems.POWER, 2), this.ofEmpty(), this.ofItem(catalyst), this.ofEmpty()),
                IngredientStack.of(DanmakuTemplates.createItemStackTemplate(type.id()))));
    }

    private void configuredRecipe() {
        OfudaRecipes.generate(this);
        AltarArtifactRecipes.generate(this);
        AltarWeaponRecipes.generate(this);
        AltarEquipmentRecipes.generate(this);
        AltarAdornmentRecipes.generate(this);
        AltarKeepsakeRecipes.generate(this);
    }

    private void configuredRoleCardRecipe() { AltarRoleCardRecipes.generate(this); }

    public void registerRoleCard(RoleCard.RecipeBuilder builder) {
        this.factory.register(builder.getRoleCard().getId(), builder.getResult());
    }

    public void registerRoleCard(Identifier identifier, RoleCard.RecipeBuilder builder) {
        this.factory.register(identifier, builder.getResult());
    }

    @Override
    public String getName() {
        return "Gensokyo Altar Recipe Provider";
    }
}
