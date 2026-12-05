package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;

/** The messages of the Aeon content. All but the laser beam go from the client to the server, which checks everything again. */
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

    /** The laser of an Aeon Dragon (entity id), for the clients that see it: what it is doing and where it runs. */
    public record BeamState(int entityId, int state, net.minecraft.world.phys.Vec3 from, net.minecraft.world.phys.Vec3 to) implements CustomPacketPayload {
        public static final Type<BeamState> TYPE = new Type<>(IafLegends.id("aeon_beam"));
        public static final StreamCodec<ByteBuf, BeamState> CODEC = StreamCodec.of((buf, v) -> {
            ByteBufCodecs.VAR_INT.encode(buf, v.entityId);
            ByteBufCodecs.VAR_INT.encode(buf, v.state);
            buf.writeDouble(v.from.x).writeDouble(v.from.y).writeDouble(v.from.z);
            buf.writeDouble(v.to.x).writeDouble(v.to.y).writeDouble(v.to.z);
        }, buf -> new BeamState(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                new net.minecraft.world.phys.Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                new net.minecraft.world.phys.Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble())));

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(BeamState.TYPE, BeamState.CODEC, (payload, context) -> context.enqueueWork(
                () -> BeamView.accept(payload, context.player().level().getGameTime())));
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
