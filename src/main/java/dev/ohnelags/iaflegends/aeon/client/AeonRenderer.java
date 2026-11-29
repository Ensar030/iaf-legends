package dev.ohnelags.iaflegends.aeon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.AeonGeometry;
import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * The Aeon Dragon: a GeckoLib body four times its model size, plus what is not part of the model: the laser, the glow
 * of the charge, the gravity sphere of the singularity and the shimmer of time around it while an End Crystal stands.
 */
public class AeonRenderer extends GeoEntityRenderer<AeonDragon> {
    private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final int FULL_BRIGHT = 15728880;

    public AeonRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.withScale(4.0F);
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(AeonDragon dragon) {
        return 0.0F;
    }

    @Override
    public void render(@NotNull AeonDragon dragon, float entityYaw, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight) {
        super.render(dragon, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        Vec3 origin = new Vec3(Mth.lerp(partialTick, dragon.xo, dragon.getX()), Mth.lerp(partialTick, dragon.yo, dragon.getY()),
                Mth.lerp(partialTick, dragon.zo, dragon.getZ()));
        Vec3 body = origin.add(0.0, AeonGeometry.bodyOffset(), 0.0);
        float yaw = Mth.rotLerp(partialTick, dragon.yRotO, dragon.getYRot());
        long time = dragon.level().getGameTime();
        double wobble = Math.sin((time + partialTick) * 0.15);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.beaconBeam(BEAM, true));
        PoseStack.Pose pose = poseStack.last();
        Vec3 mouth = AeonGeometry.mouth(body, yaw, time).subtract(origin);
        switch (dragon.state()) {
            case LASER_CHARGE -> sphere(pose, consumer, mouth, 2.5 + wobble * 0.6, 220, 80, 255, 150);
            case LASER_FIRE -> {
                Vec3 end = dragon.beamEnd().subtract(origin);
                tube(pose, consumer, mouth, end, 1.7 + wobble * 0.2, 200, 60, 255, 120);
                tube(pose, consumer, mouth, end, 0.7, 255, 220, 255, 230);
                sphere(pose, consumer, end, 4.0 + wobble, 220, 100, 255, 140);
            }
            case SINGULARITY -> {
                Vec3 core = body.add(0.0, -20.0, 0.0).subtract(origin);
                sphere(pose, consumer, core, 13.0 + wobble * 1.5, 90, 20, 150, 110);
                sphere(pose, consumer, core, 7.0 + wobble, 20, 0, 40, 200);
            }
            default -> {
            }
        }
        if (dragon.isShielded()) {
            sphere(pose, consumer, body.subtract(origin), 40.0 + wobble, 150, 90, 255, 35);
        }
    }

    /** A UV sphere of quads, in colour only (the beacon beam texture is plain white). */
    static void sphere(PoseStack.Pose pose, VertexConsumer consumer, Vec3 centre, double radius, int r, int g, int b, int a) {
        int lon = 16;
        int lat = 8;
        for (int i = 0; i < lat; i++) {
            double a0 = Math.PI * i / lat - Math.PI / 2;
            double a1 = Math.PI * (i + 1) / lat - Math.PI / 2;
            for (int j = 0; j < lon; j++) {
                double b0 = Math.PI * 2 * j / lon;
                double b1 = Math.PI * 2 * (j + 1) / lon;
                vertex(pose, consumer, point(centre, radius, a0, b0), r, g, b, a);
                vertex(pose, consumer, point(centre, radius, a0, b1), r, g, b, a);
                vertex(pose, consumer, point(centre, radius, a1, b1), r, g, b, a);
                vertex(pose, consumer, point(centre, radius, a1, b0), r, g, b, a);
            }
        }
    }

    private static Vec3 point(Vec3 centre, double radius, double lat, double lon) {
        return centre.add(Math.cos(lat) * Math.cos(lon) * radius, Math.sin(lat) * radius, Math.cos(lat) * Math.sin(lon) * radius);
    }

    /** A six-sided tube from {@code from} to {@code to}. */
    static void tube(PoseStack.Pose pose, VertexConsumer consumer, Vec3 from, Vec3 to, double radius, int r, int g, int b, int a) {
        Vec3 along = to.subtract(from);
        if (along.lengthSqr() < 1.0E-6) {
            return;
        }
        along = along.normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(along).normalize();
        int sides = 6;
        for (int k = 0; k < sides; k++) {
            double a0 = Math.PI * 2 * k / sides;
            double a1 = Math.PI * 2 * (k + 1) / sides;
            Vec3 o0 = side.scale(Math.cos(a0) * radius).add(up.scale(Math.sin(a0) * radius));
            Vec3 o1 = side.scale(Math.cos(a1) * radius).add(up.scale(Math.sin(a1) * radius));
            vertex(pose, consumer, from.add(o0), r, g, b, a);
            vertex(pose, consumer, from.add(o1), r, g, b, a);
            vertex(pose, consumer, to.add(o1), r, g, b, a);
            vertex(pose, consumer, to.add(o0), r, g, b, a);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, Vec3 p, int r, int g, int b, int a) {
        // every element the format may want: a vertex that misses one crashes the game
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a).setUv(0.0F, 0.0F)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    static final class Model extends GeoModel<AeonDragon> {
        @Override
        public ResourceLocation getModelResource(AeonDragon dragon) {
            return IafLegends.id("geo/entity/aeon_dragon.geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(AeonDragon dragon) {
            return IafLegends.id("textures/entity/aeon/aeon_dragon.png");
        }

        @Override
        public ResourceLocation getAnimationResource(AeonDragon dragon) {
            return IafLegends.id("animations/entity/aeon_dragon.animation.json");
        }
    }
}
