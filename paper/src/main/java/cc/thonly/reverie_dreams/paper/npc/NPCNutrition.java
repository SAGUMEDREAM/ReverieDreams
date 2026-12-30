package cc.thonly.reverie_dreams.paper.npc;

/** NPCFoodDataContainer and BaseNPCLikeEntity.updateHealth, in their original tick order. */
public final class NPCNutrition {
    public record Snapshot(int food, int saturation, float exhaustion) {}

    private int food, saturation;
    private float exhaustion;
    private int healthDelay = 20;
    private int hungerDelay = 20;

    NPCNutrition(int food, int saturation, float exhaustion) {
        this.food = Math.clamp(food, 0, 20);
        this.saturation = Math.clamp(saturation, 0, this.food);
        this.exhaustion = Float.isFinite(exhaustion) ? Math.max(0, exhaustion) : 0;
    }

    Snapshot snapshot() { return new Snapshot(food, saturation, exhaustion); }

    boolean wantsInventory(double health, double maxHealth, boolean yuyuko) {
        return food < 10 || (food < 20 && (yuyuko || health < maxHealth));
    }

    boolean wantsPlate(double health) {
        return food < 10 || (food < 20 && health < 20);
    }

    static boolean nourishing(int points, float saturation) {
        return points > 0 || Math.round(saturation) > 0;
    }

    void eat(int points, float addedSaturation) {
        food = Math.clamp((long) food + points, 0, 20);
        saturation = Math.clamp((long) saturation + Math.round(addedSaturation), 0, food);
    }

    /** Signed health change for this tick. Saturation 2..5 still spends exhaustion in the source. */
    int tick(double health, double maxHealth, boolean moving, int hungerAmplifier) {
        int result = 0;
        if (health > 0 && health < maxHealth && --healthDelay <= 0) {
            if (food == 20 && saturation > 1) {
                result = Math.min(1, saturation / 6);
                healthDelay = 10;
                exhaustion += 6;
            } else if (food >= 18) {
                result = 1;
                healthDelay = 80;
                exhaustion += 6;
            } else if (food == 0 && health > maxHealth / 2) {
                result = -1;
                healthDelay = 80;
            } else {
                healthDelay = 0;
            }
        }
        if (exhaustion >= 4 && food > 0) {
            if (saturation > 0) saturation--;
            else food--;
            exhaustion = 0;
        }
        if (--hungerDelay <= 0) {
            hungerDelay = 20;
            exhaustion += (float) (hungerAmplifier * .1);
            if (moving) exhaustion += .015f;
        }
        return result;
    }
}
