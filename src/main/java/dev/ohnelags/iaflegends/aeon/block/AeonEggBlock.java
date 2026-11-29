package dev.ohnelags.iaflegends.aeon.block;

import com.mojang.serialization.MapCodec;
import dev.ohnelags.iaflegends.aeon.entity.AeonTamed;
import dev.ohnelags.iaflegends.registry.LegendsBlockEntities;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The Aeon Egg: pitch black, veined with violet. It lies on the exit portal after the Aeon Dragon has fallen. Whoever
 * carries it away and sets it down is its owner; it hatches when lightning strikes close to it.
 */
public class AeonEggBlock extends BaseEntityBlock {
    public static final MapCodec<AeonEggBlock> CODEC = simpleCodec(AeonEggBlock::new);
    private static final VoxelShape SHAPE = box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public AeonEggBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof Entity egg) {
            egg.setOwner(player.getUUID());
        }
    }

    /** The egg cracks: a baby Aeon Dragon belonging to the egg's owner (or to nobody, if the egg came from the portal). */
    public static @Nullable AeonTamed hatch(ServerLevel level, BlockPos pos) {
        UUID owner = level.getBlockEntity(pos) instanceof Entity egg ? egg.owner() : null;
        if (owner == null) {
            Player nearest = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 48.0, false);
            owner = nearest != null ? nearest.getUUID() : null; // an egg from the portal belongs to whoever is there when it cracks
        }
        AeonTamed dragon = LegendsEntities.AEON_TAMED.get().create(level);
        if (dragon == null) {
            return null;
        }
        dragon.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), net.minecraft.world.entity.MobSpawnType.BREEDING, null);
        dragon.hatched(owner);
        level.removeBlock(pos, false);
        level.addFreshEntity(dragon);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 80, 0.4, 0.5, 0.4, 0.3);
        level.playSound(null, pos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.BLOCKS, 2.0F, 1.4F);
        return dragon;
    }

    /** What the egg remembers: who set it down. */
    public static class Entity extends BlockEntity {
        private @Nullable UUID owner;

        public Entity(BlockPos pos, BlockState state) {
            super(LegendsBlockEntities.AEON_EGG.get(), pos, state);
        }

        public @Nullable UUID owner() {
            return this.owner;
        }

        public void setOwner(UUID owner) {
            this.owner = owner;
            this.setChanged();
        }

        @Override
        protected void saveAdditional(@NotNull net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.@NotNull Provider provider) {
            super.saveAdditional(tag, provider);
            if (this.owner != null) {
                tag.putUUID("Owner", this.owner);
            }
        }

        @Override
        protected void loadAdditional(@NotNull net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.@NotNull Provider provider) {
            super.loadAdditional(tag, provider);
            this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        }
    }
}
