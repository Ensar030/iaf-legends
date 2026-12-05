package dev.ohnelags.iaflegends.automaton.item;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.automaton.entity.Automaton;
import dev.ohnelags.iaflegends.common.DescribedItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The Control Rod of the Automaton Creator. Used on a Barb Wheel or a Bladeseeker it takes the machine over: from then on it
 * follows and defends its new owner. Used on a machine one already owns while sneaking, it sets it free again. Each use wears the rod.
 */
public class ControlRodItem extends DescribedItem {
    public ControlRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(@NotNull ItemStack stack, @NotNull Player player, @NotNull LivingEntity target, @NotNull InteractionHand hand) {
        if (!(target instanceof Automaton machine)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            boolean mine = player.getUUID().equals(machine.owner());
            if (mine && player.isShiftKeyDown()) {
                machine.setOwner(null);
            } else if (!mine) {
                machine.setOwner(player.getUUID());
                machine.heal(machine.getMaxHealth());
            } else {
                return InteractionResult.PASS;
            }
            if (player.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, machine.getX(), machine.getY() + 0.8, machine.getZ(), 25, 0.3, 0.5, 0.3, 0.2);
            }
            machine.playSound(LegendsSounds.AUTOMATON_CLAIM.get(), 1.0F, 1.0F);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return true;
    }
}
