package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.util.Ids;

/** Functional trinkets share the single chest/cape slot. They have no worn geometry. */
public enum CombatCharm {
    NONE(null), RIBBON("hakurei_ribbon"), TENGU("tengu_charm"), BELL("graze_bell");

    private final String id;

    CombatCharm(String path) {
        id = path == null ? null : Ids.MOD_ID + ":" + path;
    }

    static CombatCharm of(String id) {
        if (id != null) for (var charm : values()) if (id.equals(charm.id)) return charm;
        return NONE;
    }
}
