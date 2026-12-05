package dev.ohnelags.iaflegends.unicorn.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.unicorn.entity.Unicorn;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.EnumMap;
import java.util.Map;

/** GeckoLib renderer: one model, one texture per mane colour, foals at half size. */
public class UnicornRenderer extends GeoEntityRenderer<Unicorn> {
    public UnicornRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.75F;
    }

    @Override
    public void preRender(PoseStack poseStack, Unicorn unicorn, BakedGeoModel model, @Nullable MultiBufferSource bufferSource,
                          @Nullable VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                          int colour) {
        float scale = unicorn.isBaby() ? 0.5F : 1.0F;
        this.withScale(scale);
        this.shadowRadius = 0.75F * scale;
        super.preRender(poseStack, unicorn, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    static final class Model extends DefaultedEntityGeoModel<Unicorn> {
        private static final Map<Unicorn.ManeColor, ResourceLocation> TEXTURES = new EnumMap<>(Unicorn.ManeColor.class);

        static {
            for (Unicorn.ManeColor color : Unicorn.ManeColor.values()) {
                TEXTURES.put(color, IafLegends.id("textures/entity/unicorn/unicorn_" + color.key() + ".png"));
            }
        }

        Model() {
            super(IafLegends.id("unicorn"), false);
        }

        @Override
        public void setCustomAnimations(Unicorn unicorn, long instanceId, software.bernie.geckolib.animation.AnimationState<Unicorn> state) {
            super.setCustomAnimations(unicorn, instanceId, state);
            // the whole neck turns with the head, round the base of the neck, not the head round its own joint
            dev.ohnelags.iaflegends.client.HeadLook.apply(getAnimationProcessor().getBone("neck"),
                    state.getData(software.bernie.geckolib.constant.DataTickets.ENTITY_MODEL_DATA));
        }

        @Override
        public ResourceLocation getTextureResource(Unicorn unicorn) {
            return TEXTURES.get(unicorn.getManeColor());
        }

        @Override
        public RenderType getRenderType(Unicorn animatable, ResourceLocation texture) {
            return RenderType.entityCutoutNoCull(texture);
        }
    }
}
