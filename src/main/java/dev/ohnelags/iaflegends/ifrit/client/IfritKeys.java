package dev.ohnelags.iaflegends.ifrit.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.ifrit.IfritNetwork;
import dev.ohnelags.iaflegends.ifrit.item.PrimordialRingItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The key of the Pyrokinesis. Sneaking while pressing it puts fires out. The server decides what happens. */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class IfritKeys {
    public static final KeyMapping PYRO = new KeyMapping("key.iaf_legends.pyrokinesis", InputConstants.KEY_G, "key.categories.iaf_legends");

    private IfritKeys() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(PYRO);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        while (PYRO.consumeClick()) {
            if (player != null && PrimordialRingItem.isHeld(player)) {
                PacketDistributor.sendToServer(new IfritNetwork.Pyro());
            }
        }
    }
}
