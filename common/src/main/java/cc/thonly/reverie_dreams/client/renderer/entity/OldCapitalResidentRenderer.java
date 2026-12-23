package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.OldCapitalResident;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.Locale;

/** The resident keeps Oni behaviour, but uses layered slim player skins. */
public final class OldCapitalResidentRenderer extends BaseNPCLikeEntityRenderer<OldCapitalResident> {
    private static final PlayerSkin[] KIMONOS = new PlayerSkin[OldCapitalResident.KIMONO_COUNT];

    static {
        for (int i = 0; i < KIMONOS.length; i++) {
            var id = ReverieDreams.id(String.format(Locale.ROOT, "entity/old_capital/kimono_%02d", i + 1));
            KIMONOS[i] = new PlayerSkin(new ClientAsset.ResourceTexture(id), null, null, PlayerModelType.SLIM, false);
        }
    }

    public OldCapitalResidentRenderer(EntityRendererProvider.Context context) {
        super(context, true);
    }

    @Override
    public void extractRenderState(OldCapitalResident resident, AvatarRenderState state, float partialTick) {
        super.extractRenderState(resident, state, partialTick);
        state.skin = KIMONOS[resident.kimono()];
        state.showHat = state.showJacket = true;
        state.showLeftSleeve = state.showRightSleeve = true;
        state.showLeftPants = state.showRightPants = true;
    }
}
