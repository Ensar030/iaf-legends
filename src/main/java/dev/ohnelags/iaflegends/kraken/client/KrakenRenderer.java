package dev.ohnelags.iaflegends.kraken.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.kraken.TentacleGeometry;
import dev.ohnelags.iaflegends.kraken.entity.Kraken;
import dev.ohnelags.iaflegends.kraken.entity.KrakenPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * The Kraken: a GeckoLib body (mantle, head, beak, glowing eyes) and eight tentacles that are drawn here as tubes
 * from the body to the tentacle parts the server places (see {@link TentacleGeometry}).
 */
public class KrakenRenderer extends GeoEntityRenderer<Kraken> {
    private static final ResourceLocation TEXTURE = IafLegends.id("textures/entity/kraken/kraken.png");
    private static final int SEGMENTS = 14;

    public KrakenRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.withScale(2.0F);
        this.shadowRadius = 3.0F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(Kraken kraken) {
        return 0.0F;
    }

    @Override
    public void render(@NotNull Kraken kraken, float entityYaw, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight) {
        super.render(kraken, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        this.renderTentacles(kraken, partialTick, poseStack, bufferSource, packedLight);
    }

    private void renderTentacles(Kraken kraken, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light) {
        Vec3 origin = new Vec3(Mth.lerp(partialTick, kraken.xo, kraken.getX()), Mth.lerp(partialTick, kraken.yo, kraken.getY()),
                Mth.lerp(partialTick, kraken.zo, kraken.getZ()));
        Vec3 centre = origin.add(0.0, kraken.getBbHeight() / 2.0, 0.0);
        float yaw = Mth.rotLerp(partialTick, kraken.yRotO, kraken.getYRot());
        double time = kraken.level().getGameTime() + partialTick;
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            KrakenPart part = kraken.tentaclePart(i);
            Vec3 anchor = TentacleGeometry.anchor(i, centre, yaw);
            boolean severed = kraken.isSevered(i);
            boolean reaching = kraken.heldBy(i) != -1;
            // a tentacle at rest is worked out from the body drawn this frame, so it never lags behind (and floats away
            // from) a moving Kraken; only one that holds something follows its part
            Vec3 tip = reaching
                    ? new Vec3(Mth.lerp(partialTick, part.xo, part.getX()), Mth.lerp(partialTick, part.yo, part.getY()),
                    Mth.lerp(partialTick, part.zo, part.getZ())).add(0.0, part.getBbHeight() / 2.0, 0.0)
                    : TentacleGeometry.tip(i, centre, yaw, kraken.level().getGameTime(), kraken.isSleeping(), severed, 0.0F, null);
            tube(poseStack, consumer, light, anchor.subtract(origin), tip.subtract(origin), i, time, severed, reaching);
        }
    }

    /** One tentacle: a four-sided tube along a bent curve from {@code from} to {@code to}, thick at the root. */
    private static void tube(PoseStack poseStack, VertexConsumer consumer, int light, Vec3 from, Vec3 to, int index, double time,
                             boolean severed, boolean reaching) {
        Vec3 span = to.subtract(from);
        double length = span.length();
        Vec3 along = length > 1.0E-4 ? span.scale(1.0 / length) : new Vec3(0, -1, 0);
        Vec3 side = along.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-4) {
            side = new Vec3(1, 0, 0);
        }
        side = side.normalize();
        Vec3 up = side.cross(along).normalize();
        double sag = reaching ? 0.15 : Math.min(1.6, 0.3 + length * 0.25);
        double wave = severed ? 0.0 : (reaching ? 0.25 : 0.55);
        Vec3[] centres = new Vec3[SEGMENTS + 1];
        double[] radii = new double[SEGMENTS + 1];
        for (int k = 0; k <= SEGMENTS; k++) {
            double t = k / (double) SEGMENTS;
            double bow = Math.sin(t * Math.PI);
            double sway = Math.sin(time * 0.12 + index * 1.7 + t * 5.0) * wave * bow;
            centres[k] = from.add(span.scale(t)).add(up.scale(-sag * bow * 0.0 + sway * 0.5)).add(0.0, -sag * bow, 0.0).add(side.scale(sway));
            radii[k] = Mth.lerp(t, severed ? 0.4 : 0.55, severed ? 0.25 : 0.12);
        }
        PoseStack.Pose pose = poseStack.last();
        for (int k = 0; k < SEGMENTS; k++) {
            Vec3 a = centres[k];
            Vec3 b = centres[k + 1];
            Vec3 dir = b.subtract(a);
            if (dir.lengthSqr() < 1.0E-8) {
                continue;
            }
            dir = dir.normalize();
            Vec3 s = dir.cross(new Vec3(0, 1, 0));
            if (s.lengthSqr() < 1.0E-4) {
                s = new Vec3(1, 0, 0);
            }
            s = s.normalize();
            Vec3 u = s.cross(dir).normalize();
            float v0 = k * 32.0F / SEGMENTS / 128.0F;
            float v1 = (k + 1) * 32.0F / SEGMENTS / 128.0F;
            // faces: +s, +u, -s, -u (the last one is the underside with suckers)
            Vec3[] normals = {s, u, s.scale(-1), u.scale(-1)};
            for (int f = 0; f < 4; f++) {
                Vec3 n = normals[f];
                Vec3 t1 = f % 2 == 0 ? u : s;
                Vec3 t2 = f % 2 == 0 ? u.scale(-1) : s.scale(-1);
                // the corners of this face at both ends of the segment
                Vec3 c1a = a.add(n.scale(radii[k])).add(t1.scale(radii[k]));
                Vec3 c2a = a.add(n.scale(radii[k])).add(t2.scale(radii[k]));
                Vec3 c1b = b.add(n.scale(radii[k + 1])).add(t1.scale(radii[k + 1]));
                Vec3 c2b = b.add(n.scale(radii[k + 1])).add(t2.scale(radii[k + 1]));
                float u0 = (f == 3 ? 112.0F : 96.0F) / 128.0F;
                float u1 = (f == 3 ? 128.0F : 112.0F) / 128.0F;
                vertex(consumer, pose, c1a, u0, v0, light, n);
                vertex(consumer, pose, c2a, u1, v0, light, n);
                vertex(consumer, pose, c2b, u1, v1, light, n);
                vertex(consumer, pose, c1b, u0, v1, light, n);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 p, float u, float v, int light, Vec3 n) {
        consumer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    static final class Model extends GeoModel<Kraken> {
        private static final ResourceLocation GEO = IafLegends.id("geo/entity/kraken.geo.json");
        private static final ResourceLocation ANIM = IafLegends.id("animations/entity/kraken.animation.json");

        @Override
        public ResourceLocation getModelResource(Kraken kraken) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(Kraken kraken) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(Kraken kraken) {
            return ANIM;
        }
    }
}
