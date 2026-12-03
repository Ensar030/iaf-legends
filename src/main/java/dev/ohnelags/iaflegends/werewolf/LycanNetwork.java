package dev.ohnelags.iaflegends.werewolf;

import dev.ohnelags.iaflegends.IafLegends;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** The one message of the werewolf content: the Wolf Amulet's key, sent from the client to the server. */
public final class LycanNetwork {
    private LycanNetwork() {
    }

    /** "Change form". The server decides whether the player may (infected, with an amulet). */
    public record ToggleForm() implements CustomPacketPayload {
        public static final Type<ToggleForm> TYPE = new Type<>(IafLegends.id("toggle_form"));
        public static final StreamCodec<ByteBuf, ToggleForm> CODEC = StreamCodec.unit(new ToggleForm());

        @Override
        public @NotNull Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(ToggleForm.TYPE, ToggleForm.CODEC, (payload, context) ->
                context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        LycanEvents.toggleForm(player);
                    }
                }));
        dev.ohnelags.iaflegends.aeon.AeonNetwork.register(registrar);
        dev.ohnelags.iaflegends.ifrit.IfritNetwork.register(registrar);
    }
}
