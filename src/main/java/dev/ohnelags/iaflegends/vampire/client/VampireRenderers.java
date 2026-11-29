package dev.ohnelags.iaflegends.vampire.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.vampire.entity.CastleVampire;
import dev.ohnelags.iaflegends.vampire.entity.CaveVampire;
import dev.ohnelags.iaflegends.vampire.entity.VampireLord;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** GeckoLib renderers of the vampires. The Lord reuses the castle vampire's model, bigger, in his own colours. */
public final class VampireRenderers {
    private VampireRenderers() {
    }

    private static ResourceLocation texture(String name) {
        return IafLegends.id("textures/entity/vampire/" + name + ".png");
    }

    /** One model class for all three: the geometry, animation and texture are named after the entity. */
    static final class Model<T extends net.minecraft.world.entity.Entity & GeoEntity> extends GeoModel<T> {
        private final String geo;
        private final String texture;

        Model(String geo, String texture) {
            this.geo = geo;
            this.texture = texture;
        }

        @Override
        public ResourceLocation getModelResource(T animatable) {
            return IafLegends.id("geo/entity/" + this.geo + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(T animatable) {
            return texture(this.texture);
        }

        @Override
        public ResourceLocation getAnimationResource(T animatable) {
            return IafLegends.id("animations/entity/" + this.geo + ".animation.json");
        }

        @Override
        public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {
            super.setCustomAnimations(animatable, instanceId, state);
            var head = this.getAnimationProcessor().getBone("head");
            EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (head != null && data != null) {
                head.setRotX(head.getRotX() + data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(head.getRotY() + data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }

    public static class Cave extends GeoEntityRenderer<CaveVampire> {
        public Cave(EntityRendererProvider.Context context) {
            super(context, new Model<>("cave_vampire", "cave_vampire"));
            this.shadowRadius = 0.3F;
            this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    public static class Castle extends GeoEntityRenderer<CastleVampire> {
        public Castle(EntityRendererProvider.Context context) {
            super(context, new Model<>("castle_vampire", "castle_vampire"));
            this.shadowRadius = 0.5F;
            this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    public static class Lord extends GeoEntityRenderer<VampireLord> {
        public Lord(EntityRendererProvider.Context context) {
            super(context, new Model<>("castle_vampire", "vampire_lord"));
            this.withScale(1.25F);
            this.shadowRadius = 0.7F;
            this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }
}
