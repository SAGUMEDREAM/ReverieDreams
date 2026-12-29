package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.Kappa;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;

public final class KappaRenderer<R extends EntityRenderState & GeoRenderState> extends IGeoEntityRenderer<Kappa, R> {
    private static final DataTicket<String> OUTFIT = DataTicket.create("reverie_dreams:kappa_outfit", String.class);

    public KappaRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = .4F;
    }

    @Override public void captureDefaultRenderState(Kappa entity, Void related, R state, float partial) {
        state.addGeckolibData(OUTFIT, entity.job().model(entity.style()));
        super.captureDefaultRenderState(entity, related, state, partial);
    }

    private static final class Model extends DefaultedEntityGeoModel<Kappa> {
        Model() { super(ReverieDreams.id("kappa")); }

        @Override public Identifier getModelResource(GeoRenderState state) {
            return ReverieDreams.id("entity/" + state.getOrDefaultGeckolibData(OUTFIT, "kappa_salvager_01"));
        }

        @Override public Identifier getTextureResource(GeoRenderState state) {
            return getModelResource(state).withPrefix("textures/").withSuffix(".png");
        }

        @Override public Identifier getAnimationResource(Kappa entity) {
            return ReverieDreams.id("entity/kappa");
        }
    }
}
