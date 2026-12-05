package dev.ohnelags.iaflegends.ifrit;

import dev.ohnelags.iaflegends.IafLegends;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;

/** The key of the Pyrokinesis, from the client to the server. The server checks the ring, the cooldown and whether the player sneaks. */
public final class IfritNetwork {
    private IfritNetwork() {
    }

    public record Pyro() implements CustomPacketPayload {
        public static final Type<Pyro> TYPE = new Type<>(IafLegends.id("pyrokinesis"));
        public static final StreamCodec<ByteBuf, Pyro> CODEC = StreamCodec.unit(new Pyro());

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Pyro.TYPE, Pyro.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                Pyrokinesis.trigger(player);
            }
        }));
    }
}
