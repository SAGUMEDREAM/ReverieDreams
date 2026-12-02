package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** World-owned identity survives data-pack replacement of the dimension generator. */
final class GensokyoWorldLayoutState extends SavedData {
    static final SavedDataType<GensokyoWorldLayoutState> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("reverie_dreams","gensokyo_vertical_layout"),
            () -> new GensokyoWorldLayoutState(GensokyoVerticalLayout.LEGACY),
            GensokyoVerticalLayout.CODEC.xmap(GensokyoWorldLayoutState::new,state -> state.layout),
            DataFixTypes.LEVEL);
    final GensokyoVerticalLayout layout;

    GensokyoWorldLayoutState(GensokyoVerticalLayout layout) { this.layout=layout; }
}
