package cc.thonly.reverie_dreams.fabric.datagen.tag;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomRegistryTagProvider;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.concurrent.CompletableFuture;

/**
 * 为每名东方角色生成一张符卡标签：tag 的 registry 为 danmaku_pattern，
 * path 即角色短键（如 reverie_dreams:yuyuko），内容为该角色的全部已实现符卡。
 * 供日后按角色从标签中抽取符卡（registry.getHolder(tag) 遍历）。
 */
public class SpellCardCharacterTagProvider extends AbstractCustomRegistryTagProvider<DanmakuPattern> {
    public SpellCardCharacterTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(BuiltInRegistryProviders.DANMAKU_PATTERN, output, future);
    }

    @Override
    public void addTags(HolderLookup.Provider provider) {
        var registry = BuiltInRegistryProviders.DANMAKU_PATTERN;
        // Preserve encounter order and distinct difficulty IDs even when their timelines are equal.
        for (var spell : TouhouSpells.catalog()) {
            if (spell.patternFactory() == null) continue;
            var key = ResourceKey.create(registry.key(), spell.id());
            String characterKey = spell.characterKey();
            if (characterKey == null || !registry.containsKey(key)) {
                throw new IllegalStateException("Missing spell or owner in " + getName() + ": " + spell.id());
            }
            // entity.reverie_dreams.yuyuko -> yuyuko
            // item.reverie_dreams.spellcard.character.inaba_tewi -> inaba_tewi
            String characterPath = characterKey.substring(characterKey.lastIndexOf('.') + 1);
            valueLookupBuilder(TagKey.create(registry.key(), ReverieDreams.id(characterPath))).add(key);
        }
    }

    @Override
    public String getName() {
        return "Spell Card Character Tag Provider";
    }
}
