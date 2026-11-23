package dev.ohnelags.iaflegends.dread.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** GeckoLib renderer of the Dread Queen: glowing eyes, blade and staff; a wounded look in phase 2. */
public class DreadQueenRenderer extends GeoEntityRenderer<DreadQueen> {
    private static final ResourceLocation TEXTURE = IafLegends.id("textures/entity/dread_queen/dread_queen.png");
    private static final ResourceLocation TEXTURE_INJURED = IafLegends.id("textures/entity/dread_queen/dread_queen_injured.png");

    public DreadQueenRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.6F;
        this.withScale(1.1F);
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    static final class Model extends DefaultedEntityGeoModel<DreadQueen> {
        Model() {
            super(IafLegends.id("dread_queen"), true);
        }

        @Override
        public ResourceLocation getTextureResource(DreadQueen queen) {
            return queen.getPhase() == 2 ? TEXTURE_INJURED : TEXTURE;
        }

        @Override
        public RenderType getRenderType(DreadQueen animatable, ResourceLocation texture) {
            // the helmet visor is see-through
            return RenderType.entityCutoutNoCull(texture);
        }
    }
}
