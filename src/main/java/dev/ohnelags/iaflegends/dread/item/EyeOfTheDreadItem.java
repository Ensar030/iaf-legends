package dev.ohnelags.iaflegends.dread.item;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.common.DescribedItem;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Thrown in the Dreadlands, it flies toward the nearest Dread Citadel, like an Eye of Ender toward a stronghold. */
public class EyeOfTheDreadItem extends DescribedItem {
    public static final TagKey<Structure> CITADELS = TagKey.create(Registries.STRUCTURE, IafLegends.id("dread_citadel"));

    public EyeOfTheDreadItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static BlockPos findCitadel(ServerLevel level, BlockPos from) {
        return level.findNearestMapStructure(CITADELS, from, 100, false);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.success(stack);
        }
        if (!DreadPortalTravel.isDreadlands(server)) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.eye.wrong_dimension"), true);
            return InteractionResultHolder.fail(stack);
        }
        BlockPos citadel = findCitadel(server, player.blockPosition());
        if (citadel == null) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.eye.nothing"), true);
            return InteractionResultHolder.fail(stack);
        }
        EyeOfEnder eye = new EyeOfEnder(level, player.getX(), player.getY(0.5), player.getZ());
        eye.setItem(stack);
        eye.signalTo(citadel);
        level.addFreshEntity(eye);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.5F, 0.4F);
        stack.consume(1, player);
        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }
}
