package dev.ohnelags.iaflegends.mixin;

import com.iafenvoy.iceandfire.item.DreadQueenStaffItem;
import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Ice and Fire's {@code DreadQueenStaffItem} is an empty class. Charged and held abilities need the item itself to have
 * a use duration, so this mixin adds the item methods and hands everything to {@link QueenStaff}.
 */
@Mixin(DreadQueenStaffItem.class)
public abstract class DreadQueenStaffItemMixin extends Item {
    protected DreadQueenStaffItemMixin(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        return QueenStaff.useOn(context);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        return QueenStaff.use(level, player, hand);
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return QueenStaff.USE_DURATION;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int remaining) {
        QueenStaff.onUseTick(level, entity, remaining);
    }

    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity, int remaining) {
        QueenStaff.releaseUsing(level, entity, remaining);
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (entity instanceof Player player) {
            QueenStaff.regenerate(level, player, stack);
        }
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return QueenStaff.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return QueenStaff.barWidth(stack);
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return QueenStaff.BAR_COLOR;
    }

    @Override
    public boolean shouldCauseReequipAnimation(@NotNull ItemStack oldStack, @NotNull ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack); // no bobbing while the stamina changes
    }

    @Override
    public void onStopUsing(@NotNull ItemStack stack, @NotNull LivingEntity entity, int count) {
        QueenStaff.stopUsing(entity.level(), entity);
    }
}
