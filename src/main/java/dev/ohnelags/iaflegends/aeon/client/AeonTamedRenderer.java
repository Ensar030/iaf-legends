package dev.ohnelags.iaflegends.aeon.client;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafRenderers;
import com.iafenvoy.iceandfire.render.entity.DragonBaseEntityRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonEyesFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonMaleOverlayFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.GenericGlowingFeatureRenderer;
import com.iafenvoy.iceandfire.render.model.animator.LightningTabulaDragonAnimator;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.entity.AeonTamed;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * The tamed Aeon Dragon: the Ice and Fire lightning dragon model with its own black and violet skin and magenta eyes. Both
 * textures are painted by tools/aeon_tamed_texture.py on the 512x256 UV layout of the ice dragon.
 */
public class AeonTamedRenderer extends DragonBaseEntityRenderer<AeonTamed> {
    public static final ResourceLocation TEXTURE = IafLegends.id("textures/entity/aeon/aeon_tamed.png");
    public static final ResourceLocation TEXTURE_EYES = IafLegends.id("textures/entity/aeon/aeon_tamed_eyes.png");

    @SuppressWarnings({"unchecked", "rawtypes"})
    public AeonTamedRenderer(EntityRendererProvider.Context context) {
        super(context, (TabulaModel) TabulaModelHandlerHelper.getModel(IafRenderers.LIGHTNING_DRAGON,
                new MemorizeSupplier(LightningTabulaDragonAnimator::new)));
        this.layers.removeIf(layer -> layer instanceof DragonEyesFeatureRenderer || layer instanceof DragonMaleOverlayFeatureRenderer);
        this.addLayer(new GenericGlowingFeatureRenderer<>(this, TEXTURE_EYES));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DragonBaseEntity entity) {
        return TEXTURE;
    }
}
