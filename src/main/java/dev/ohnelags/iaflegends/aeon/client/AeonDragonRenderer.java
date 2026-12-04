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
import com.mojang.math.Axis;
import dev.ohnelags.iaflegends.aeon.AeonBinding;
import dev.ohnelags.iaflegends.aeon.AeonLaser;
import dev.ohnelags.iaflegends.aeon.BeamView;
import dev.ohnelags.iaflegends.aeon.WingCycle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * The renderer of the Ender Dragon. A dragon that carries the Aeon name is drawn with the model of the Ice and Fire
 * lightning dragon and the Aeon skin (the same one the tamed Aeon Dragon wears); any other Ender Dragon looks as it
 * always did.
 * <p>
 * The model needs an Ice and Fire dragon to read its pose from, so the renderer keeps one such dragon that is never
 * added to the world, a "proxy". It is turned and tilted the way the vanilla renderer turns and tilts the vanilla model,
 * its wings beat to the {@code flapTime} of the vanilla dragon (see WingCycle), and it stands on the ground while the
 * vanilla dragon sits on the portal. On top of that comes what is no part of the model: the laser and the crystal beams.
 */
public class AeonDragonRenderer extends EntityRenderer<EnderDragon> {
    /** Blocks per model pixel of the lightning dragon at the size it is drawn in. The vanilla head hitbox hangs 6.5 blocks in front of the body; the model's head (31 pixels) is meant to reach just past it. */
    public static final double SCALE = AeonLaser.MODEL_SCALE;
    /** Whole wing beats per tick: a steady beat of one every 25 ticks (the vanilla flapTime is far too slow at cruising speed and far too fast while hovering). */
    private static final float FLAP_PER_TICK = 0.04F;
    /** How big the dragon is drawn, as the render size of an Ice and Fire dragon (stage 5 is 30, Black Frost 42.5). */
    public static final float RENDER_SIZE = (float) (48.0 * SCALE);
    /** The model's body centre hangs this high above its feet; the body of the vanilla dragon is centred about two blocks above its position. */
    private static final double MODEL_RISE = 2.0 - 9.0 * SCALE;
    private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");
    private static final int FULL_BRIGHT = 15728880;

    private final EnderDragonRenderer vanilla;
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

    public AeonDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.vanilla = new EnderDragonRenderer(context);
        this.painter = new Painter(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EnderDragon dragon) {
        return AeonBinding.looksAeon(dragon) ? AeonTamedRenderer.TEXTURE : this.vanilla.getTextureLocation(dragon);
    }

    @Override
    public boolean shouldRender(@NotNull EnderDragon dragon, @NotNull Frustum frustum, double x, double y, double z) {
        return AeonBinding.looksAeon(dragon) ? super.shouldRender(dragon, frustum, x, y, z) : this.vanilla.shouldRender(dragon, frustum, x, y, z);
    }

    @Override
    public void render(@NotNull EnderDragon dragon, float entityYaw, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight) {
        if (!AeonBinding.looksAeon(dragon)) {
            this.vanilla.render(dragon, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            return;
        }
        if (this.proxy == null || this.proxy.level() != dragon.level()) {
            this.proxy = new Proxy(dragon.level());
        }
        BeamView.View beam = BeamView.of(dragon.getId(), dragon.level().getGameTime());
        this.pose(dragon, partialTick, beam != null && beam.state() == AeonLaser.FIRE);
        poseStack.pushPose();
        // the same turn and tilt the vanilla renderer gives the vanilla model: it flies towards -z of this frame
        float yaw = (float) dragon.getLatencyPos(7, partialTick)[0];
        float climb = (float) (dragon.getLatencyPos(5, partialTick)[1] - dragon.getLatencyPos(10, partialTick)[1]);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(climb * 10.0F));
        poseStack.translate(0.0, MODEL_RISE, 0.0);
        this.painter.render(this.proxy, 180.0F, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
        this.crystalBeam(dragon, partialTick, poseStack, bufferSource, packedLight);
        if (beam != null) {
            this.laser(dragon, beam, partialTick, poseStack, bufferSource);
        }
    }

    /** Puts the proxy where the dragon is, in the pose of a flying dragon whose wings beat with the vanilla dragon's, or of one that stands. */
    private void pose(EnderDragon dragon, float partialTick, boolean breathing) {
        Proxy p = this.proxy;
        p.setPos(dragon.getX(), dragon.getY(), dragon.getZ());
        p.xo = p.xOld = dragon.getX();
        p.yo = p.yOld = dragon.getY();
        p.zo = p.zOld = dragon.getZ();
        // the proxy faces -z of the frame the renderer sets up: yaw 180 for the model
        p.setYRot(180.0F);
        p.yRotO = 180.0F;
        p.yBodyRot = p.yBodyRotO = 180.0F;
        p.yHeadRot = p.yHeadRotO = 180.0F;
        p.setXRot(0.0F);
        p.xRotO = 0.0F;
        p.tickCount = dragon.tickCount;
        p.hurtTime = dragon.hurtTime;
        p.hurtDuration = 10;
        boolean sitting = dragon.getPhaseManager().getCurrentPhase().isSitting();
        p.setFlying(!sitting);
        p.setHovering(false);
        p.setOnGround(sitting);
        p.flyProgress = sitting ? 0.0F : 20.0F;
        p.hoverProgress = 0.0F;
        p.prevAnimationProgresses[2] = 0.0F;
        p.prevAnimationProgresses[3] = p.flyProgress;
        if (!sitting) {
            float beat = (dragon.tickCount + partialTick) * FLAP_PER_TICK;
            p.flightCycle = WingCycle.flightCycle(WingCycle.phase(beat, beat, 0.0F), partialTick);
        }
        p.setBreathingFire(breathing);
    }

    /** The beams that heal the dragon from the nearest End Crystal, as the vanilla renderer draws them. */
    private void crystalBeam(EnderDragon dragon, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        if (dragon.nearestCrystal == null) {
            return;
        }
        poseStack.pushPose();
        float dx = (float) (dragon.nearestCrystal.getX() - Mth.lerp(partialTick, dragon.xo, dragon.getX()));
        float dy = (float) (dragon.nearestCrystal.getY() - Mth.lerp(partialTick, dragon.yo, dragon.getY()));
        float dz = (float) (dragon.nearestCrystal.getZ() - Mth.lerp(partialTick, dragon.zo, dragon.getZ()));
        EnderDragonRenderer.renderCrystalBeams(dx, dy + EndCrystalRenderer.getY(dragon.nearestCrystal, partialTick), dz, partialTick,
                dragon.tickCount, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    private void laser(EnderDragon dragon, BeamView.View beam, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
        Vec3 origin = new Vec3(Mth.lerp(partialTick, dragon.xo, dragon.getX()), Mth.lerp(partialTick, dragon.yo, dragon.getY()),
                Mth.lerp(partialTick, dragon.zo, dragon.getZ()));
        double wobble = Math.sin((dragon.level().getGameTime() + partialTick) * 0.15);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.beaconBeam(BEAM, true));
        PoseStack.Pose pose = poseStack.last();
        Vec3 mouth = beam.from().subtract(origin);
        if (beam.state() == AeonLaser.CHARGE) {
            sphere(pose, consumer, mouth, 1.6 + wobble * 0.3, 220, 80, 255, 150);
        } else {
            Vec3 end = beam.to().subtract(origin);
            tube(pose, consumer, mouth, end, 1.0 + wobble * 0.1, 200, 60, 255, 120);
            tube(pose, consumer, mouth, end, 0.4, 255, 220, 255, 230);
            sphere(pose, consumer, end, 1.6 + wobble * 0.4, 220, 100, 255, 140);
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
