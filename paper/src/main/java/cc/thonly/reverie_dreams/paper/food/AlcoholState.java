package cc.thonly.reverie_dreams.paper.food;

/** Paper substitutes for the two non-vanilla effects. Level is one-based, zero means sober. */
public record AlcoholState(int protectionTicks, int level, int tipsyTicks) {
    static final int LIMIT = 5 * 60 * 20;
    static final AlcoholState EMPTY = new AlcoholState(0, 0, 0);

    public AlcoholState {
        protectionTicks = Math.clamp(protectionTicks, 0, LIMIT);
        level = tipsyTicks > 0 ? Math.clamp(level, 0, 4) : 0;
        tipsyTicks = level > 0 ? Math.min(LIMIT, tipsyTicks) : 0;
    }

    AlcoholState tick() {
        return new AlcoholState(protectionTicks - 1, level, tipsyTicks - 1);
    }

    AlcoholState settle(boolean clear, int reduction, int delta, int baseTicks, int newProtection) {
        int next = clear ? 0 : Math.max(0, level - Math.max(0, reduction));
        int ticks = next == 0 ? 0 : tipsyTicks;
        // A cup granting protection blocks its own penalties, but only pre-existing protection
        // stops added levels. The original handler first sobers up, then adds alcohol.
        if (delta > 0 && protectionTicks == 0) {
            ticks = next == 0 ? Math.max(400, baseTicks) : Math.clamp((long) Math.max(ticks, baseTicks) + 200, 0, LIMIT);
            next = Math.clamp((long) next + delta, 0, 4);
        }
        return new AlcoholState(Math.clamp((long) protectionTicks + newProtection, 0, LIMIT), next, ticks);
    }
}
