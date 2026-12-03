package dev.ohnelags.iaflegends.ifrit.block;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.ifrit.entity.Ifrit;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The altar of the Ifrit's sanctum. A Primordial Ember laid on it in the Nether calls the Ifrit, as long as none is near.
 */
public class IfritAltarBlock extends Block {
    public static final double IFRIT_CHECK_RANGE = 64.0;

    public IfritAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level,
                                                       @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand,
                                                       @NotNull BlockHitResult hit) {
        if (!stack.is(LegendsItems.PRIMORDIAL_EMBER.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            if (summon(server, pos, player) == null) {
                return ItemInteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Calls the Ifrit over the altar. Returns null (and tells the player why) if that is not possible; the ember is then kept. */
    @Nullable
    public static Ifrit summon(ServerLevel level, BlockPos altar, @Nullable Player player) {
        if (!LegendsConfig.get(LegendsConfig.IFRIT_ENABLED)) {
            tell(player, "message.iaf_legends.ifrit.disabled");
            return null;
        }
        if (level.dimension() != Level.NETHER) {
            tell(player, "message.iaf_legends.ifrit.wrong_dimension");
            return null;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            tell(player, "message.iaf_legends.ifrit.peaceful");
            return null;
        }
        if (!level.getEntitiesOfClass(Ifrit.class, new net.minecraft.world.phys.AABB(altar).inflate(IFRIT_CHECK_RANGE), e -> !e.isClone() && e.isAlive()).isEmpty()) {
            tell(player, "message.iaf_legends.ifrit.already");
            return null;
        }
        Ifrit ifrit = LegendsEntities.IFRIT.get().create(level);
        if (ifrit == null) {
            return null;
        }
        for (int rise = 3; rise <= 6; rise++) {
            ifrit.moveTo(altar.getX() + 0.5, altar.getY() + rise, altar.getZ() + 0.5, player != null ? player.getYRot() + 180.0F : 0.0F, 0.0F);
            if (level.noCollision(ifrit)) {
                ifrit.finalizeSpawn(level, level.getCurrentDifficultyAt(altar), MobSpawnType.EVENT, null);
                if (player != null) {
                    ifrit.setTarget(player);
                }
                level.addFreshEntity(ifrit);
                level.sendParticles(ParticleTypes.FLAME, altar.getX() + 0.5, altar.getY() + 2.0, altar.getZ() + 0.5, 120, 1.0, 2.0, 1.0, 0.15);
                level.sendParticles(ParticleTypes.LAVA, altar.getX() + 0.5, altar.getY() + 1.0, altar.getZ() + 0.5, 40, 1.0, 0.5, 1.0, 0.0);
                level.playSound(null, altar, SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 8.0F, 0.3F);
                level.playSound(null, altar, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
                return ifrit;
            }
        }
        tell(player, "message.iaf_legends.ifrit.no_room");
        return null;
    }

    private static void tell(@Nullable Player player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }
}
