package dev.ohnelags.iaflegends.aeon.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.AeonNetwork;
import dev.ohnelags.iaflegends.aeon.entity.AeonTamed;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The key of the dimension leap. The server decides whether it does anything. */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class AeonKeys {
    public static final KeyMapping LEAP = new KeyMapping("key.iaf_legends.aeon_leap", InputConstants.KEY_J, "key.categories.iaf_legends");

    private AeonKeys() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(LEAP);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        while (LEAP.consumeClick()) {
            // riding the dragon starts the leap; as a free camera (spectator mode) the same key ends it
            if (player != null && (player.getVehicle() instanceof AeonTamed || player.isSpectator())) {
                PacketDistributor.sendToServer(new AeonNetwork.Leap());
            }
        }
    }
}
