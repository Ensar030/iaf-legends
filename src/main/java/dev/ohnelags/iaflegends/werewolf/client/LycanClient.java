package dev.ohnelags.iaflegends.werewolf.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.werewolf.LycanEvents;
import dev.ohnelags.iaflegends.werewolf.LycanNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Wolf Amulet's key. The server decides whether it does anything (infected, carrying an amulet). */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class LycanClient {
    public static final KeyMapping TRANSFORM = new KeyMapping("key.iaf_legends.transform", InputConstants.KEY_V, "key.categories.iaf_legends");

    private LycanClient() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TRANSFORM);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        while (TRANSFORM.consumeClick()) {
            if (player != null && LycanEvents.get(player).infected()) {
                PacketDistributor.sendToServer(new LycanNetwork.ToggleForm());
            }
        }
    }
}
