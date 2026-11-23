package dev.ohnelags.iaflegends.dread.block;

import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Dread Altar: offering a Lich Staff on it in the Dreadlands calls the Dread Queen back (e.g. on servers where she
 * was already defeated). Only while no queen is near.
 */
public class DreadAltarBlock extends Block {
    public static final double QUEEN_CHECK_RANGE = 64.0;

    public DreadAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level,
                                                       @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand,
                                                       @NotNull BlockHitResult hit) {
        if (!stack.is(IafItems.LICH_STAFF.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            DreadQueen queen = summon(server, pos, player);
            if (queen == null) {
                return ItemInteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Calls the queen onto the altar and awakens her at once. Returns null (and tells the player why) if not possible. */
    @Nullable
    public static DreadQueen summon(ServerLevel level, BlockPos altar, @Nullable Player player) {
        if (!DreadPortalTravel.isDreadlands(level)) {
            tell(player, "message.iaf_legends.altar.wrong_dimension");
            return null;
        }
        if (!level.getEntitiesOfClass(DreadQueen.class, new AABB(altar).inflate(QUEEN_CHECK_RANGE)).isEmpty()) {
            tell(player, "message.iaf_legends.altar.queen_near");
            return null;
        }
        DreadQueen queen = LegendsEntities.DREAD_QUEEN.get().create(level);
        if (queen == null) {
            return null;
        }
        queen.moveTo(altar.getX() + 0.5, altar.getY() + 1, altar.getZ() + 0.5, player != null ? player.getYRot() + 180 : 0, 0);
        queen.finalizeSpawn(level, level.getCurrentDifficultyAt(altar), MobSpawnType.TRIGGERED, null);
        level.addFreshEntity(queen);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, queen.getX(), queen.getY() + 1, queen.getZ(), 80, 0.6, 1.2, 0.6, 0.05);
        level.sendParticles(ParticleTypes.SNOWFLAKE, queen.getX(), queen.getY() + 1, queen.getZ(), 200, 3, 2, 3, 0.1);
        queen.awaken(level, player);
        return queen;
    }

    private static void tell(@Nullable Player player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }
}
