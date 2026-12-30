package cc.thonly.reverie_dreams.paper.workshop;

import java.util.Locale;

public enum WorkshopKind {
    YAGEN("grinding", 45, '\uE003', 0x392A2B),
    STONE_MILL("milling", 5, '\uE002', 0x304353),
    HERB_DRYING_TRAY("herb_drying", 2, '\uE00A', 0x49351F);

    final String recipeType;
    final int pageSize;
    final char glyph;
    final int titleColor;

    WorkshopKind(String recipeType, int pageSize, char glyph, int titleColor) {
        this.recipeType = recipeType;
        this.pageSize = pageSize;
        this.glyph = glyph;
        this.titleColor = titleColor;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public boolean tray() { return this == HERB_DRYING_TRAY; }
    int capacity() { return tray() ? 4 : 1; }
}
