package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;

/** The messages of the Aeon content, all from the client to the server. The server checks everything again. */
public final class AeonNetwork {
    /** Steps of the mouse wheel: how far one notch turns the clock. */
    public static final int SCROLL_STEP = 500;

    private AeonNetwork() {
    }

    /** "Set the time of day and the weather to this" (from the screen of the End of Eternity). */
    public record SetTimeWeather(int time, int weather) implements CustomPacketPayload {
        public static final Type<SetTimeWeather> TYPE = new Type<>(IafLegends.id("set_time_weather"));
        public static final StreamCodec<ByteBuf, SetTimeWeather> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SetTimeWeather::time, ByteBufCodecs.VAR_INT, SetTimeWeather::weather, SetTimeWeather::new);

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** "Turn the clock by this many notches" (sneak and scroll with the End of Eternity). */
    public record ScrollTime(int notches) implements CustomPacketPayload {
        public static final Type<ScrollTime> TYPE = new Type<>(IafLegends.id("scroll_time"));
        public static final StreamCodec<ByteBuf, ScrollTime> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ScrollTime::notches, ScrollTime::new);

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The key of the dimension leap of the tamed Aeon Dragon. */
    public record Leap() implements CustomPacketPayload {
        public static final Type<Leap> TYPE = new Type<>(IafLegends.id("aeon_leap"));
        public static final StreamCodec<ByteBuf, Leap> CODEC = StreamCodec.unit(new Leap());

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(SetTimeWeather.TYPE, SetTimeWeather.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                TimeWeather.apply(player, payload.time(), Math.max(TimeWeather.KEEP_WEATHER, Math.min(TimeWeather.THUNDER, payload.weather())));
            }
        }));
        registrar.playToServer(ScrollTime.TYPE, ScrollTime.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                int notches = Math.max(-8, Math.min(8, payload.notches()));
                TimeWeather.apply(player, (int) Math.floorMod(player.serverLevel().getDayTime(), (long) TimeWeather.DAY) + notches * SCROLL_STEP,
                        TimeWeather.KEEP_WEATHER);
            }
        }));
        registrar.playToServer(Leap.TYPE, Leap.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                AeonLeap.toggle(player);
            }
        }));
    }
}
