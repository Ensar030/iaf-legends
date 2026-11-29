package dev.ohnelags.iaflegends.aeon.client;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafRenderers;
import com.iafenvoy.iceandfire.render.entity.DragonBaseEntityRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonEyesFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.DragonMaleOverlayFeatureRenderer;
import com.iafenvoy.iceandfire.render.entity.feature.GenericGlowingFeatureRenderer;
import com.iafenvoy.iceandfire.render.model.animator.LightningTabulaDragonAnimator;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import com.iafenvoy.uranus.util.function.MemorizeSupplier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.AeonGeometry;
import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * The Aeon Dragon is drawn with the model of the Ice and Fire lightning dragon and a skin of its own (the same one the
 * tamed Aeon Dragon wears). The model needs an Ice and Fire dragon to read its pose from, so the renderer keeps one
 * such dragon that is never added to the world, a "proxy", and shows it wherever the Aeon Dragon is.
 * On top of that it draws what is no part of the model: the laser, the glow of the charge, the gravity sphere of the
 * singularity and the shimmer of time around the dragon while an End Crystal stands.
 */
public class AeonRenderer extends EntityRenderer<AeonDragon> {
    /** How big the dragon is drawn, as the render size of an Ice and Fire dragon (stage 5 is 30, Black Frost 42.5); the size is tied to the hitbox geometry, which is measured in pixels of this model. */
    public static final float RENDER_SIZE = (float) (48.0 * AeonGeometry.SCALE);
    /** The model hangs its body this far above its feet; the Aeon Dragon's position is the lower edge of its body hitbox. */
    private static final double MODEL_DROP = AeonGeometry.bodyOffset() - 9.0 * AeonGeometry.SCALE;
    private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final int FULL_BRIGHT = 15728880;

    private final Painter painter;
    private Proxy proxy;

    /** An Ice and Fire lightning dragon of the right size, only ever used for drawing. */
    private static final class Proxy extends LightningDragonEntity {
        Proxy(Level level) {
            super(IafEntities.LIGHTNING_DRAGON.get(), level);
        }

        @Override
        public float getRenderSize() {
            return RENDER_SIZE;
        }
    }

    /** The Ice and Fire dragon renderer with the Aeon skin. */
    private static final class Painter extends DragonBaseEntityRenderer<Proxy> {
        @SuppressWarnings({"unchecked", "rawtypes"})
        Painter(EntityRendererProvider.Context context) {
            super(context, (TabulaModel) TabulaModelHandlerHelper.getModel(IafRenderers.LIGHTNING_DRAGON,
                    new MemorizeSupplier(LightningTabulaDragonAnimator::new)));
            this.layers.removeIf(layer -> layer instanceof DragonEyesFeatureRenderer || layer instanceof DragonMaleOverlayFeatureRenderer);
            this.addLayer(new GenericGlowingFeatureRenderer<>(this, AeonTamedRenderer.TEXTURE_EYES));
        }

        @Override
        public @NotNull ResourceLocation getTextureLocation(@NotNull DragonBaseEntity entity) {
            return AeonTamedRenderer.TEXTURE;
        }
    }

    public AeonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.painter = new Painter(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull AeonDragon dragon) {
        return AeonTamedRenderer.TEXTURE;
    }

    @Override
    public boolean shouldRender(@NotNull AeonDragon dragon, @NotNull net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true; // it is huge and its parts lie far apart: let the culling box of the entity decide through the game
    }

    @Override
    public void render(@NotNull AeonDragon dragon, float entityYaw, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight) {
        if (this.proxy == null || this.proxy.level() != dragon.level()) {
            this.proxy = new Proxy(dragon.level());
        }
        this.pose(dragon, partialTick);
        poseStack.pushPose();
        poseStack.translate(0.0, -MODEL_DROP, 0.0);
        this.painter.render(this.proxy, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
        this.effects(dragon, partialTick, poseStack, bufferSource);
    }

    /** Puts the proxy where and how the Aeon Dragon is, in the pose of a flying (or, while it attacks, hovering) dragon. */
    private void pose(AeonDragon dragon, float partialTick) {
        Proxy p = this.proxy;
        p.setPos(dragon.getX(), dragon.getY(), dragon.getZ());
        p.xo = p.xOld = dragon.xo;
        p.yo = p.yOld = dragon.yo;
        p.zo = p.zOld = dragon.zo;
        p.setYRot(dragon.getYRot());
        p.yRotO = dragon.yRotO;
        p.yBodyRot = dragon.yBodyRot;
        p.yBodyRotO = dragon.yBodyRotO;
        p.yHeadRot = dragon.yHeadRot;
        p.yHeadRotO = dragon.yHeadRotO;
        p.setXRot(0.0F);
        p.xRotO = 0.0F;
        p.tickCount = dragon.tickCount;
        p.setFlying(true);
        boolean hovering = dragon.state() != AeonDragon.State.IDLE;
        p.setHovering(hovering);
        p.flyProgress = hovering ? 0.0F : 20.0F;
        p.hoverProgress = hovering ? 20.0F : 0.0F;
        p.prevAnimationProgresses[2] = p.hoverProgress;
        p.prevAnimationProgresses[3] = p.flyProgress;
        // the wing beat: the model reads its flap from a cycle the real dragons advance on their own every tick
        p.flightCycle = (int) ((dragon.tickCount + partialTick) * 2.0F) % 58;
        p.setBreathingFire(dragon.state() == AeonDragon.State.LASER_FIRE);
    }

    private void effects(AeonDragon dragon, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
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
            case LASER_CHARGE -> sphere(pose, consumer, mouth, 0.9 + wobble * 0.2, 220, 80, 255, 150);
            case LASER_FIRE -> {
                Vec3 end = dragon.beamEnd().subtract(origin);
                tube(pose, consumer, mouth, end, 0.6 + wobble * 0.08, 200, 60, 255, 120);
                tube(pose, consumer, mouth, end, 0.25, 255, 220, 255, 230);
                sphere(pose, consumer, end, 1.6 + wobble * 0.4, 220, 100, 255, 140);
            }
            case SINGULARITY -> {
                Vec3 core = dragon.core().subtract(origin);
                sphere(pose, consumer, core, 7.0 + wobble * 0.8, 90, 20, 150, 110);
                sphere(pose, consumer, core, 3.8 + wobble * 0.5, 20, 0, 40, 200);
            }
            default -> {
            }
        }
        if (dragon.isShielded()) {
            sphere(pose, consumer, body.subtract(origin), 11.0 + wobble * 0.3, 150, 90, 255, 35);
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
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
