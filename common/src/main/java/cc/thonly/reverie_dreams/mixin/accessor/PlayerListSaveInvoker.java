package cc.thonly.reverie_dreams.mixin.accessor;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerList.class)
public interface PlayerListSaveInvoker {
    @Invoker("save")
    void reverie_dreams$savePlayer(ServerPlayer player);
}
