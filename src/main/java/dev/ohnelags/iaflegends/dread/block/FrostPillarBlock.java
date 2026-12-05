package dev.ohnelags.iaflegends.dread.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/** Magic ice raised by the Staff of the Dreaded Queen. Crumbles when its scheduled tick comes. Drops nothing. */
public class FrostPillarBlock extends Block {
    public FrostPillarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        level.levelEvent(2001, pos, Block.getId(state)); // break particles and sound
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }
}
