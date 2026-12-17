package cc.thonly.reverie_dreams.creative_tab.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuShape;
import cc.thonly.reverie_dreams.data.danmaku.trajectory.PlayerTrajectoryType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.List;
import java.util.Map;

public class TemplateCreativeTab implements ItemGroupContentHelper {
    public static final ResourceKey<CreativeModeTab> ITEM_GROUP_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ReverieDreams.id("03_item_group_template"));
    private static final List<PlayerTrajectoryType> TRAJECTORY_ORDER = List.of(
            // Starter trajectories.
            PlayerTrajectoryType.RAMP_SHOT, PlayerTrajectoryType.LOB_SHOT,
            PlayerTrajectoryType.BEAT_BURST, PlayerTrajectoryType.RANGE_CONVERGENCE,
            // Curved paths and shots that follow or bounce off terrain.
            PlayerTrajectoryType.WEAVE_SHOT, PlayerTrajectoryType.RETURN_ARC,
            PlayerTrajectoryType.WALL_RICOCHET, PlayerTrajectoryType.GROUND_SKIMMER,
            // Penetration, split shots and area coverage.
            PlayerTrajectoryType.NEEDLE_PIERCE, PlayerTrajectoryType.CORKSCREW_SHOT,
            PlayerTrajectoryType.STAR_FORK, PlayerTrajectoryType.PLUNGE_SHOT, PlayerTrajectoryType.LANE_SWEEP,
            // Traps, guidance and interception.
            PlayerTrajectoryType.PROXIMITY_SEED, PlayerTrajectoryType.SHORT_GUIDANCE, PlayerTrajectoryType.INTERCEPT_SHOT
    );

    public static void bootstrap() {
        ItemGroupContentHelper.registerGroup(TemplateCreativeTab.ITEM_GROUP_KEY, builder -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                .icon(() -> new ItemStack(RDItems.SPELL_CARD_TEMPLATE.asItem()))
                .title(Component.translatable("item_group.touhou.template"))
                .displayItems(TemplateCreativeTab::displayItems));
    }

    private static void displayItems(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        Map<Identifier, ItemStackTemplate> remaining = DanmakuTemplates.getRegistryItemStackView();
        for (PlayerTrajectoryType trajectory : TRAJECTORY_ORDER) {
            ItemStackTemplate template = remaining.remove(trajectory.id());
            if (template != null) {
                output.accept(template.create());
            }
        }
        remaining.values().forEach(template -> output.accept(template.create()));

        for (DanmakuShape shape : BuiltInRegistryProviders.DANMAKU_SHAPE) {
            if (!shape.getType().isDeleteFromList()) {
                output.accept(shape.getItemStackOrThrow());
            }
        }
    }
}
