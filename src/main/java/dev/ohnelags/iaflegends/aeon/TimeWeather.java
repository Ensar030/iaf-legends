package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** What the End of Eternity does to the sky, and what it costs. */
public final class TimeWeather {
    public static final int CLEAR = 0;
    public static final int RAIN = 1;
    public static final int THUNDER = 2;
    /** Sentinel: leave the weather as it is. */
    public static final int KEEP_WEATHER = -1;
    public static final int DAY = 24000;

    public enum Result {DONE, NO_ARTIFACT, NOT_ENOUGH_XP, NO_SKY, NOTHING}

    private TimeWeather() {
    }

    /** The shortest way from {@code current} to {@code target} on the 24000 tick clock: -12000 (back) to 12000 (forward). */
    public static int timeDelta(long current, int target) {
        int delta = Math.floorMod(target - (int) Math.floorMod(current, (long) DAY), DAY);
        return delta > DAY / 2 ? delta - DAY : delta;
    }

    /** Levels it costs to turn the clock by {@code delta} ticks (at least 1 if the clock moves at all). */
    public static int timeCost(int delta) {
        if (delta == 0) {
            return 0;
        }
        double hours = Math.abs(delta) / 1000.0;
        return Math.max(1, (int) Math.ceil(hours * LegendsConfig.AEON_TIME_COST_PER_HOUR.get()));
    }

    public static boolean holdsArtifact(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(LegendsItems.END_OF_ETERNITY.get());
    }

    /** Sets the time of day and the weather. Pass {@link #KEEP_WEATHER} to leave the weather alone. */
    public static Result apply(ServerPlayer player, int targetTime, int weather) {
        if (!holdsArtifact(player)) {
            return Result.NO_ARTIFACT;
        }
        ServerLevel level = player.serverLevel();
        if (level.dimensionType().hasFixedTime()) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.eternity.no_sky"), true);
            return Result.NO_SKY;
        }
        int delta = timeDelta(level.getDayTime(), Math.floorMod(targetTime, DAY));
        boolean weatherChange = weather != KEEP_WEATHER && weather != current(level);
        if (delta == 0 && !weatherChange) {
            return Result.NOTHING;
        }
        int cost = Xp.pointsForLevels(timeCost(delta) + (weatherChange ? LegendsConfig.AEON_WEATHER_COST.get() : 0));
        boolean free = player.getAbilities().instabuild;
        if (!free && Xp.points(player) < cost) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.eternity.no_xp", cost), true);
            return Result.NOT_ENOUGH_XP;
        }
        if (!free) {
            Xp.pay(player, cost);
        }
        if (delta != 0) {
            level.setDayTime(level.getDayTime() + delta);
        }
        if (weatherChange) {
            setWeather(player.getServer().overworld(), weather);
        }
        return Result.DONE;
    }

    public static int current(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.isThundering() ? THUNDER : overworld.isRaining() ? RAIN : CLEAR;
    }

    public static void setWeather(ServerLevel overworld, int weather) {
        int duration = 6000 + overworld.random.nextInt(6000);
        switch (weather) {
            case RAIN -> overworld.setWeatherParameters(0, duration, true, false);
            case THUNDER -> overworld.setWeatherParameters(0, duration, true, true);
            default -> overworld.setWeatherParameters(duration, 0, false, false);
        }
    }
}
