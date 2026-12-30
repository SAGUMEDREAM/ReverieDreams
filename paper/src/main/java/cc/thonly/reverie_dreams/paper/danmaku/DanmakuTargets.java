package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Entity;

import java.util.UUID;

/** Common BombItem ownership and team checks, shared with flash and graze. */
public final class DanmakuTargets {
    private DanmakuTargets() {}

    public static boolean hostile(Entity viewer, UUID ownerId) {
        if (ownerId == null || ownerId.equals(viewer.getUniqueId())) return false;
        var shooter = Bukkit.getEntity(ownerId);
        return shooter != null && shooter.isValid() && shooter.getWorld() == viewer.getWorld()
                && !friendly(viewer, shooter);
    }

    public static boolean friendly(Entity actor, Entity candidate) {
        var user = ((CraftEntity) DanmakuService.canonical(actor)).getHandle();
        var target = ((CraftEntity) DanmakuService.canonical(candidate)).getHandle();
        if (target == user || user.isAlliedTo(target)) return true;
        if (user instanceof ServerPlayer player && target instanceof ServerPlayer other) {
            var world = actor.getWorld();
            var key = world.getKey();
            if (other.level() == player.level() && Ids.MOD_ID.equals(key.getNamespace())
                    && key.getKey().matches("boss_instance_[0-7]")) return true;
            if (!world.getPVP() || !player.canHarmPlayer(other)) return true;
        }
        // Recruited NPCs are backed by tamed wolves whose native owner is their recruiting player.
        if (target instanceof TamableAnimal pet) {
            var owner = pet.getOwner();
            return owner != null && (owner == user || user.isAlliedTo(owner));
        }
        return false;
    }
}
