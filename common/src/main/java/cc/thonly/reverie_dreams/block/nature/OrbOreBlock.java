package cc.thonly.reverie_dreams.block.nature;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class OrbOreBlock extends Block {
    public static final DyeColor DEFAULT_COLOR = DyeColor.PURPLE;
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class,
            DyeColor.RED, DyeColor.YELLOW, DyeColor.GREEN, DyeColor.BLUE, DyeColor.PURPLE);

    public OrbOreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COLOR, DEFAULT_COLOR));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR);
    }

    public static ItemLike drop(DyeColor color) {
        return switch (color) {
            case RED -> RDItems.RED_ORB;
            case YELLOW -> RDItems.YELLOW_ORB;
            case GREEN -> RDItems.GREEN_ORB;
            case BLUE -> RDItems.BLUE_ORB;
            case PURPLE -> RDItems.PURPLE_ORB;
            default -> throw new IllegalArgumentException("Not an orb ore color: " + color);
        };
    }
}
