package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.Lunarian;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public final class LunarianRenderer extends BaseNPCLikeEntityRenderer<Lunarian> {
    private static final PlayerSkin[] SKINS = new PlayerSkin[Lunarian.Profession.values().length * 4];
    static {
        for (var job : Lunarian.Profession.values()) {
            for (int i = 0; i < 4; i++) {
                var path = ReverieDreams.id("entity/lunarian/" + job.key() + "_" + i);
                SKINS[job.ordinal() * 4 + i] = new PlayerSkin(
                        new ClientAsset.ResourceTexture(path), null, null, PlayerModelType.SLIM, false);
            }
        }
    }

    public LunarianRenderer(EntityRendererProvider.Context context) {
        super(context, true);
    }

    @Override public void extractRenderState(Lunarian resident, AvatarRenderState state, float partialTick) {
        super.extractRenderState(resident, state, partialTick);
        state.skin = SKINS[resident.outfit()];
        state.showHat = state.showJacket = state.showLeftSleeve = state.showRightSleeve = true;
        state.showLeftPants = state.showRightPants = true;
    }
}
