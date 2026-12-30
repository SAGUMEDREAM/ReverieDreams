package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Location;

public final class DanmakuAim {
    private DanmakuAim() {}

    public static DanmakuCombat.Aim projectile(ServerPlayer player, Vec3 at, float speed) {
        var owner = player.getBukkitEntity();
        var muzzle = new Location(owner.getWorld(), at.x, at.y, at.z);
        var aim = DanmakuModule.service().projectileAim(owner, muzzle, speed);
        return new DanmakuCombat.Aim(aim.getPitch(), aim.getYaw());
    }
}
