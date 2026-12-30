package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.tag.RDEntityTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;

public class EntityTagProvider extends FabricTagsProvider.EntityTypeTagsProvider {

    public EntityTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.@NonNull Provider wrapperLookup) {
        valueLookupBuilder(RDEntityTypeTags.HUMAN).add(EntityType.PLAYER, EntityType.VILLAGER);
        TagAppender<EntityType<?>, EntityType<?>> roleBuilder = valueLookupBuilder(RDEntityTypeTags.NPC_ROLE);

        BuiltInRegistryProviders.NPC_ROLE_TYPE.values().forEach(role -> roleBuilder.add(role.getEntityType().value()));

        // TagAppender<EntityType<?>, EntityType<?>> undead = valueLookupBuilder(EntityTypeTags.UNDEAD);
        // undead.add(RDEntityTypes.GHOST.value());

        TagAppender<EntityType<?>, EntityType<?>> yousei = valueLookupBuilder(RDEntityTypeTags.YOUSEI);
        yousei.add(RDEntityTypes.MAID_YOUSEI.value());
        yousei.add(RDEntityTypes.SUNFLOWER_YOUSEI.value());
        yousei.add(RDEntityTypes.YOUSEI.value());
        yousei.add(RDEntityTypes.ICE_FAIRY.value());

        TagAppender<EntityType<?>, EntityType<?>> yokai = valueLookupBuilder(RDEntityTypeTags.YOKAI);
        yokai.add(RDEntityTypes.YOUKAI_CAT.value(), RDEntityTypes.YOUKAI_TANUKI.value(), RDEntityTypes.YOUKAI_FOX.value());
        yokai.add(RDEntityTypes.YOUKAI_RABBIT.value(), RDEntityTypes.LEGACY_MOON_RABBIT.value());
        yokai.add(RDEntityTypes.MAID_YOUSEI.value());
        yokai.add(RDEntityTypes.SUNFLOWER_YOUSEI.value());
        yokai.add(RDEntityTypes.YOUSEI.value());
        yokai.add(RDEntityTypes.ICE_FAIRY.value());
        yokai.add(RDEntityTypes.HAIRBALL.value());
        // yokai.add(RDEntityTypes.GHOST.value());
        yokai.add(RDEntityTypes.MUSHROOM_MONSTER.value());
        yokai.add(RDEntityTypes.MAID_YOUSEI.value());
        yokai.add(RDEntityTypes.GOBLIN.value());
        yokai.add(RDEntityTypes.ONI.value());
        yokai.add(RDEntityTypes.WHITE_WOLF_TENGU.value());
        yokai.add(RDEntityTypes.CROW_TENGU.value());
        yokai.addOptionalTag(RDEntityTypeTags.YOUSEI);
    }
}
