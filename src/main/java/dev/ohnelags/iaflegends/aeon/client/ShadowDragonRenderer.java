package dev.ohnelags.iaflegends.aeon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.jetbrains.annotations.NotNull;

/**
 * The renderer of the vanilla Ender Dragon, with one change: a dragon that the Aeon Dragon has made invisible (its
 * shadow) draws nothing. Any other Ender Dragon looks as it always did.
 */
public class ShadowDragonRenderer extends EntityRenderer<EnderDragon> {
    private final EnderDragonRenderer vanilla;

    public ShadowDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.vanilla = new EnderDragonRenderer(context);
    }

    @Override
    public void render(@NotNull EnderDragon dragon, float yaw, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight) {
        if (!dragon.isInvisible()) {
            this.vanilla.render(dragon, yaw, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    @Override
    public boolean shouldRender(@NotNull EnderDragon dragon, @NotNull Frustum frustum, double x, double y, double z) {
        return !dragon.isInvisible() && this.vanilla.shouldRender(dragon, frustum, x, y, z);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EnderDragon dragon) {
        return this.vanilla.getTextureLocation(dragon);
    }
}
