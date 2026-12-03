package dev.ohnelags.iaflegends.ifrit.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.ifrit.entity.Ifrit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** GeckoLib renderer of the Ifrit and his clones (smaller, with the same skin). The fire glows in the dark. */
public class IfritRenderer extends GeoEntityRenderer<Ifrit> {
    public IfritRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack poseStack, Ifrit ifrit, software.bernie.geckolib.cache.object.BakedGeoModel model,
                          net.minecraft.client.renderer.MultiBufferSource bufferSource, com.mojang.blaze3d.vertex.VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        this.scaleWidth = this.scaleHeight = ifrit.isClone() ? 0.55F : 1.0F;
        super.preRender(poseStack, ifrit, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    static final class Model extends GeoModel<Ifrit> {
        @Override
        public ResourceLocation getModelResource(Ifrit ifrit) {
            return IafLegends.id("geo/entity/ifrit.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(Ifrit ifrit) {
            return IafLegends.id("textures/entity/ifrit/ifrit.png");
        }

        @Override
        public ResourceLocation getAnimationResource(Ifrit ifrit) {
            return IafLegends.id("animations/entity/ifrit.animation.json");
        }

        @Override
        public void setCustomAnimations(Ifrit ifrit, long instanceId, AnimationState<Ifrit> state) {
            super.setCustomAnimations(ifrit, instanceId, state);
            var head = this.getAnimationProcessor().getBone("head");
            EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (head != null && data != null) {
                head.setRotX(head.getRotX() + data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(head.getRotY() + data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }
}
