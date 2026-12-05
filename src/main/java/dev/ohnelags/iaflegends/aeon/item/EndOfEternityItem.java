package dev.ohnelags.iaflegends.aeon.item;

import dev.ohnelags.iaflegends.common.DescribedItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The End of Eternity. In the main hand it turns the sky (right click: a small screen; sneak and scroll: step by step),
 * in the offhand it snatches its holder from the jaws of death. Both cost experience.
 */
public class EndOfEternityItem extends DescribedItem {
    public EndOfEternityItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack); // in the offhand it only waits
        }
        if (level.isClientSide) {
            dev.ohnelags.iaflegends.aeon.client.AeonClient.openScreen();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return true;
    }
}
