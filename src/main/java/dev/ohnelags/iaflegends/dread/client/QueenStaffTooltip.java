package dev.ohnelags.iaflegends.dread.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Explains the controls of the Staff of the Dreaded Queen in its tooltip. */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class QueenStaffTooltip {
    private QueenStaffTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (QueenStaff.isStaff(event.getItemStack())) {
            for (int i = 0; i < 4; i++) {
                event.getToolTip().add(1 + i, Component.translatable("tooltip.iaf_legends.queen_staff." + i).withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
