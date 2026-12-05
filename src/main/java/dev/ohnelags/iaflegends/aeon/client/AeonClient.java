package dev.ohnelags.iaflegends.aeon.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.AeonNetwork;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The client side of the End of Eternity: its screen, and stepping the clock with the mouse wheel. */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class AeonClient {
    private AeonClient() {
    }

    public static void openScreen() {
        Minecraft.getInstance().setScreen(new TimeWeatherScreen());
    }

    /** Sneak and scroll with the artifact in the main hand: the clock turns, one notch at a time. */
    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.screen == null && player.isShiftKeyDown()
                && player.getItemInHand(InteractionHand.MAIN_HAND).is(LegendsItems.END_OF_ETERNITY.get()) && event.getScrollDeltaY() != 0.0) {
            event.setCanceled(true);
            PacketDistributor.sendToServer(new AeonNetwork.ScrollTime(event.getScrollDeltaY() > 0 ? 1 : -1));
        }
    }
}
