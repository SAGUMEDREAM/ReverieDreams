package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.heaven.HeavenFauna;
import cc.thonly.reverie_dreams.world.heaven.HeavenSpecies;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public final class HeavenFaunaRenderer<R extends EntityRenderState & GeoRenderState>
        extends IGeoEntityRenderer<HeavenFauna, R> {
    private static final DataTicket<Integer> PATTERN = DataTicket.create("heaven_koi_pattern", Integer.class);

    public HeavenFaunaRenderer(EntityRendererProvider.Context context, HeavenSpecies species) {
        super(context, new DefaultedEntityGeoModel<HeavenFauna>(ReverieDreams.id("heaven/" + species.id)) {
            @Override public Identifier getTextureResource(GeoRenderState state) {
                int variant = state.getOrDefaultGeckolibData(PATTERN, 0);
                if (variant == 0) return super.getTextureResource(state);
                return buildFormattedTexturePath(ReverieDreams.id("heaven/" + species.id + "_" + variant));
            }
        });
        this.shadowRadius = species.width * .38f;
    }

    @Override public void captureDefaultRenderState(HeavenFauna entity, Void relatedObject, R state, float partialTick) {
        if (entity.species == HeavenSpecies.KOI) {
            state.addGeckolibData(PATTERN, entity.pattern());
        }
        super.captureDefaultRenderState(entity, relatedObject, state, partialTick);
    }
}
