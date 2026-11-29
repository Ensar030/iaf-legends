package dev.ohnelags.iaflegends.kraken.item;

import dev.ohnelags.iaflegends.common.DescribedItem;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.kraken.entity.Kraken;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** A glowing bait that rings through the deep. Wakes every sleeping Kraken in range, and is used up. */
public class AbyssalLureItem extends DescribedItem {
    public AbyssalLureItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        double range = LegendsConfig.get(LegendsConfig.KRAKEN_LURE_RANGE);
        int woke = Kraken.wakeNear(level, player.position(), range, player);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 3.0F, 0.5F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.GLOW, player.getX(), player.getEyeY(), player.getZ(), 30, 0.6, 0.6, 0.6, 0.05);
        }
        player.getCooldowns().addCooldown(this, 40);
        if (woke == 0) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.kraken.lure_silent"), true);
            return InteractionResultHolder.success(stack);
        }
        player.displayClientMessage(Component.translatable("message.iaf_legends.kraken.lure_answered"), true);
        stack.consume(1, player);
        return InteractionResultHolder.consume(stack);
    }
}
