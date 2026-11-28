package dev.ohnelags.iaflegends.werewolf.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.werewolf.entity.Werewolf;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** GeckoLib renderer of the werewolf: the hermit by day, the wolf (three coats, glowing eyes) by night. */
public class WerewolfRenderer extends GeoEntityRenderer<Werewolf> {
    public static final String[] COATS = {"grey", "brown", "black"};

    public WerewolfRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.6F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    public static ResourceLocation wolfTexture(int variant) {
        return IafLegends.id("textures/entity/werewolf/werewolf_" + COATS[Math.floorMod(variant, COATS.length)] + ".png");
    }

    static final class Model extends GeoModel<Werewolf> {
        private static final ResourceLocation WOLF_GEO = IafLegends.id("geo/entity/werewolf.geo.json");
        private static final ResourceLocation WOLF_ANIM = IafLegends.id("animations/entity/werewolf.animation.json");
        private static final ResourceLocation HERMIT_GEO = IafLegends.id("geo/entity/hermit.geo.json");
        private static final ResourceLocation HERMIT_ANIM = IafLegends.id("animations/entity/hermit.animation.json");
        private static final ResourceLocation HERMIT_TEXTURE = IafLegends.id("textures/entity/werewolf/hermit.png");

        @Override
        public ResourceLocation getModelResource(Werewolf werewolf) {
            return werewolf.isTransformed() ? WOLF_GEO : HERMIT_GEO;
        }

        @Override
        public ResourceLocation getTextureResource(Werewolf werewolf) {
            return werewolf.isTransformed() ? wolfTexture(werewolf.getVariant()) : HERMIT_TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(Werewolf werewolf) {
            return werewolf.isTransformed() ? WOLF_ANIM : HERMIT_ANIM;
        }

        @Override
        public RenderType getRenderType(Werewolf animatable, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture); // the hermit's hood is open at the front
        }

        @Override
        public void setCustomAnimations(Werewolf werewolf, long instanceId, AnimationState<Werewolf> state) {
            super.setCustomAnimations(werewolf, instanceId, state);
            var head = this.getAnimationProcessor().getBone("head");
            EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (head != null && data != null) {
                // look where the creature looks, on top of the animation
                head.setRotX(head.getRotX() + data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(head.getRotY() + data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }
}
