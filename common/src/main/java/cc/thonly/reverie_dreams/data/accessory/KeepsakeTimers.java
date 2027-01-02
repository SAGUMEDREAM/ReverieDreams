package cc.thonly.reverie_dreams.data.accessory;

import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Cooldowns belong to the player. Changing dimensions, swapping stacks or rejoining must not reset them. */
public final class KeepsakeTimers {
    long watchReady;
    long miracleDay = Long.MIN_VALUE;
    public boolean portableDream;
    long doorReady;
    long medicineReady;
    private int protectedXp;
    private int dropLimit = Integer.MAX_VALUE;

    public static KeepsakeTimers of(ServerPlayer player) {
        return AccessoryEffects.state(player).timers;
    }

    public void read(ValueInput input) {
        portableDream = input.getBooleanOr("ReveriePortableDream", false);
        watchReady = input.getLongOr("ReverieWatchReady", 0);
        miracleDay = input.getLongOr("ReverieMiracleDay", Long.MIN_VALUE);
        doorReady = input.getLongOr("ReverieRearDoorReady", 0);
        medicineReady = input.getLongOr("ReverieMedicineReady", 0);
    }

    public void write(ValueOutput output) {
        if (portableDream) output.putBoolean("ReveriePortableDream", true);
        if (watchReady > 0) output.putLong("ReverieWatchReady", watchReady);
        if (miracleDay != Long.MIN_VALUE) output.putLong("ReverieMiracleDay", miracleDay);
        if (doorReady > 0) output.putLong("ReverieRearDoorReady", doorReady);
        if (medicineReady > 0) output.putLong("ReverieMedicineReady", medicineReady);
    }

    public void beforeDeath(ServerPlayer player) {
        protectedXp = 0;
        dropLimit = Integer.MAX_VALUE;
        if (player.isSpectator() || player.level().getGameRules().get(GameRules.KEEP_INVENTORY)
                || !Keepsake.KOMACHI.wornBy(player)) return;
        // totalExperience also counts spent levels. Use the current bar to avoid minting XP.
        int level = player.experienceLevel;
        double base = level <= 16 ? level * (level + 6.0)
                : level <= 31 ? 2.5 * level * level - 40.5 * level + 360
                : 4.5 * level * level - 162.5 * level + 2220;
        int xp = (int) (base + Math.round(player.experienceProgress * player.getXpNeededForNextLevel()));
        protectedXp = xp / 2;
        dropLimit = xp - protectedXp;
    }

    public int limitDrop(int vanilla) {
        return Math.min(dropLimit, vanilla);
    }

    public void restore(ServerPlayer player, boolean keepEverything) {
        var next = of(player);
        next.portableDream = portableDream;
        next.watchReady = watchReady;
        next.miracleDay = miracleDay;
        next.medicineReady = medicineReady;
        next.doorReady = doorReady;
        if (!keepEverything && protectedXp > 0 && player.experienceLevel == 0 && player.experienceProgress == 0) {
            player.giveExperiencePoints(protectedXp);
        }
        protectedXp = 0;
        dropLimit = Integer.MAX_VALUE;
    }
}
