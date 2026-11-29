package dev.ohnelags.iaflegends.goblin.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.goblin.entity.Goblin;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** GeckoLib renderer of all goblins: the tribe picks the clothes, the leaders get a headdress and more size. */
public class GoblinRenderer extends GeoEntityRenderer<Goblin> {
    public GoblinRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.35F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack poseStack, Goblin goblin, software.bernie.geckolib.cache.object.BakedGeoModel model,
                          net.minecraft.client.renderer.MultiBufferSource bufferSource, com.mojang.blaze3d.vertex.VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        this.scaleWidth = this.scaleHeight = goblin.isLeader() ? 1.4F : 1.0F;
        super.preRender(poseStack, goblin, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    static final class Model extends GeoModel<Goblin> {
        private static String geo(Goblin goblin) {
            return goblin.isLeader() ? (goblin.isCave() ? "goblin_king" : "goblin_chief") : "goblin";
        }

        @Override
        public ResourceLocation getModelResource(Goblin goblin) {
            return IafLegends.id("geo/entity/" + geo(goblin) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(Goblin goblin) {
            String name = goblin.isLeader() ? geo(goblin) : "tribe_" + (goblin.getTribeId() >= 0 ? goblin.getTribeId() : (goblin.isCave() ? 3 : 0));
            return IafLegends.id("textures/entity/goblin/" + name + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(Goblin goblin) {
            return IafLegends.id("animations/entity/goblin.animation.json");
        }

        @Override
        public void setCustomAnimations(Goblin goblin, long instanceId, AnimationState<Goblin> state) {
            super.setCustomAnimations(goblin, instanceId, state);
            var head = this.getAnimationProcessor().getBone("head");
            EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (head != null && data != null) {
                head.setRotX(head.getRotX() + data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(head.getRotY() + data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }
}
