package dev.ohnelags.iaflegends.dread.client;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafRenderers;
import com.iafenvoy.iceandfire.render.entity.DragonBaseEntityRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonEyesFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonMaleOverlayFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.GenericGlowingFeatureRenderer;
import com.iafenvoy.iceandfire.render.model.animator.IceDragonTabulaModelAnimator;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import dev.ohnelags.iaflegends.dread.entity.BlackFrost;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Renders Black Frost with the Ice and Fire ice dragon model and the black_frost texture that Ice and Fire CE ships
 * unused (same 512x256 UV layout as the ice dragon textures).
 */
public class BlackFrostRenderer extends DragonBaseEntityRenderer<BlackFrost> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("iceandfire", "textures/entity/dread/black_frost.png");
    public static final ResourceLocation TEXTURE_EYES = ResourceLocation.fromNamespaceAndPath("iceandfire", "textures/entity/dread/black_frost_eyes.png");

    @SuppressWarnings({"unchecked", "rawtypes"})
    public BlackFrostRenderer(EntityRendererProvider.Context context) {
        super(context, (TabulaModel) TabulaModelHandlerHelper.getModel(IafRenderers.ICE_DRAGON,
                new MemorizeSupplier(IceDragonTabulaModelAnimator::new)));
        // The colour-based layers of the normal dragons would draw ice dragon colours on top of Black Frost.
        this.layers.removeIf(layer -> layer instanceof DragonEyesFeatureRenderer || layer instanceof DragonMaleOverlayFeatureRenderer);
        this.addLayer(new GenericGlowingFeatureRenderer<>(this, TEXTURE_EYES));
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DragonBaseEntity entity) {
        return TEXTURE;
    }
}
