package dev.ohnelags.iaflegends.dread.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsClientConfig;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The look of the Dreadlands: thick bluish-grey fog and an everlasting snowstorm (constant snowfall, wind-driven
 * snowflakes that change direction slowly, gusts of wind).
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class DreadlandsWeather {
    private static final float FOG_R = 0.30F;
    private static final float FOG_G = 0.34F;
    private static final float FOG_B = 0.42F;

    private DreadlandsWeather() {
    }

    static boolean inDreadlands() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == DreadPortalTravel.DREADLANDS;
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!inDreadlands() || event.getType() != FogType.NONE) {
            return; // water, lava and powder snow keep their own fog
        }
        float end = (float) Math.min(LegendsClientConfig.FOG_END.get(), event.getFarPlaneDistance());
        float start = (float) Math.min(LegendsClientConfig.FOG_START.get(), end - 1.0);
        event.setNearPlaneDistance(start);
        event.setFarPlaneDistance(end);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!inDreadlands()) {
            return;
        }
        event.setRed(FOG_R);
        event.setGreen(FOG_G);
        event.setBlue(FOG_B);
    }

    /** Wind direction in radians, turning slowly over time. */
    static float windAngle(long gameTime) {
        return (float) (Math.sin(gameTime / 900.0) * Math.PI + gameTime / 4000.0);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player player = mc.player;
        if (level == null || player == null || !inDreadlands() || mc.isPaused()) {
            return;
        }
        if (!LegendsClientConfig.BLIZZARD.get()) {
            return;
        }
        // everlasting snowfall: the Dreadlands share the overworld's weather on the server, so it is forced here
        level.setRainLevel(1.0F);
        level.setThunderLevel(0.6F);

        RandomSource random = level.getRandom();
        long time = level.getGameTime();
        float angle = windAngle(time);
        float gust = 0.6F + 0.4F * Mth.sin(time / 37.0F) * Mth.sin(time / 11.0F);
        double windX = Mth.cos(angle) * 0.55 * gust;
        double windZ = Mth.sin(angle) * 0.55 * gust;
        int count = LegendsClientConfig.BLIZZARD_PARTICLES.get();
        for (int i = 0; i < count; i++) {
            double x = player.getX() + (random.nextDouble() - 0.5) * 24 - windX * 8;
            double y = player.getY() + random.nextDouble() * 10 - 2;
            double z = player.getZ() + (random.nextDouble() - 0.5) * 24 - windZ * 8;
            if (y < level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z))) {
                continue; // no snow inside buildings and caves
            }
            level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z,
                    windX * (0.8 + random.nextDouble() * 0.4), -0.04 - random.nextDouble() * 0.05, windZ * (0.8 + random.nextDouble() * 0.4));
        }
        // gusts of wind
        if (time % 140 == 0 && level.canSeeSky(player.blockPosition().above())) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER,
                    0.12F + random.nextFloat() * 0.08F, 0.5F + random.nextFloat() * 0.2F, false);
        }
    }
}
