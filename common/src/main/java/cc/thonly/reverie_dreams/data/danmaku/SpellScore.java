package cc.thonly.reverie_dreams.data.danmaku;

/** One attempt. Only a completed, hitless, unassisted run qualifies for the capture bonus. */
public final class SpellScore {
    private int grazes;
    private int precise;
    private int hits;
    private int bombs;
    private int phases;
    private boolean eligible = true;

    public void graze() { grazes++; }
    public void precise() { precise++; }
    public void hit() { hits++; }
    public void bomb() { bombs++; }
    public void phaseCleared() { phases++; }
    public void disqualify() { eligible = false; }

    public int grazes() { return grazes; }
    public int preciseCount() { return precise; }
    public int hits() { return hits; }
    public int bombs() { return bombs; }
    public int phases() { return phases; }

    public boolean captured(boolean won) {
        return won && eligible && hits == 0 && bombs == 0;
    }

    public int points(boolean won) {
        int raw = phases * 1000 + Math.min(grazes, 500) * 10 + Math.min(precise, 40) * 100;
        if (won) raw += 2000;
        if (captured(won)) raw += 3000;
        return Math.max(0, raw - hits * 250 - bombs * 500);
    }
}
