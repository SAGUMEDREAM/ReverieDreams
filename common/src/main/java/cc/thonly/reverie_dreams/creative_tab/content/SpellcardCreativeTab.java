package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.spellcard.LegacySpellcardDefinition;
import cc.thonly.reverie_dreams.data.danmaku.spellcard.SpellCardFrameConfigs;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.item.danmaku.SpellcardItem;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.soku.SokuMoves;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SpellcardCreativeTab {
    public static final ResourceKey<CreativeModeTab> ITEM_GROUP_KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ReverieDreams.id("02_item_group_spellcard"));
    public static final String TITLE_KEY = "item_group.touhou.spellcard";

    private SpellcardCreativeTab() {}

    public static void bootstrap() {
        ItemGroupContentHelper.registerGroup(ITEM_GROUP_KEY, builder -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                .icon(RDItems.SPELLCARD::createStack)
                .title(Component.translatable(TITLE_KEY))
                .displayItems(SpellcardCreativeTab::displayItems));
    }

    private static void displayItems(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        output.accept(RDItems.SPELLCARD.createStack());

        var registry = BuiltInRegistryProviders.DANMAKU_PATTERN;
        Set<Identifier> remaining = registry.keys();
        remaining.removeIf(id -> SokuMoves.find(id) != null);
        displayTouhouCards(output, remaining);
        remaining.stream().filter(registry::isExplicitBuiltin).forEach(id -> displayPattern(output, id));
        remaining.stream().filter(id -> !registry.isExplicitBuiltin(id))
                .sorted(Comparator.comparing(Identifier::getNamespace).thenComparing(Identifier::getPath))
                .forEach(id -> displayPattern(output, id));

        SpellCardFrameConfigs.BUILTIN_ITEMS.forEach((id, frames) -> {
            var stack = RDItems.SPELLCARD.createStack();
            stack.set(RDDataComponentTypes.SPELL_CARD_COMPONENT.value(), new LegacySpellcardDefinition(frames));
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal("BuiltIn Id: ").withStyle(ChatFormatting.YELLOW).append(Component.translatable(id)))));
            output.accept(stack);
        });
    }

    private static void displayTouhouCards(CreativeModeTab.Output output, Set<Identifier> remaining) {
        Map<String, List<Identifier>> variants = new LinkedHashMap<>();
        for (TouhouSpell spell : TouhouSpells.catalog()) {
            if (remaining.remove(spell.id())) {
                variants.computeIfAbsent(variantGroup(spell), ignored -> new ArrayList<>()).add(spell.id());
            }
        }
        variants.values().forEach(group -> group.forEach(id -> displayPattern(output, id)));
    }

    private static String variantGroup(TouhouSpell spell) {
        String path = spell.id().getPath();
        int stageEnd = path.indexOf('_', path.lastIndexOf('/') + 1);
        if (stageEnd < 0) {
            return spell.id().toString();
        }
        // Spell numbers can differ across difficulties, so match card names within the same stage and route.
        return path.substring(0, stageEnd) + ":" + spell.chineseName().replace(" -Hard-」", "」");
    }

    private static void displayPattern(CreativeModeTab.Output output, Identifier id) {
        var stack = SpellcardItem.createCard(id);
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Pattern: ").withStyle(ChatFormatting.AQUA).append(DanmakuDefaults.displayName(id)))));
        output.accept(stack);
    }
}
