package dev.ohnelags.iaflegends.dread.portal;

import com.mojang.serialization.MapCodec;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Dread Portal Keystone sits in every mausoleum's portal frame. It takes nine Dread Portal Shards, one per click
 * (sneak-click inserts as many as you carry). With the ninth shard the portal awakens for good.
 * Unbreakable: the portal belongs to the mausoleum.
 */
public class DreadPortalKeystoneBlock extends BaseEntityBlock {
    public static final MapCodec<DreadPortalKeystoneBlock> CODEC = simpleCodec(DreadPortalKeystoneBlock::new);
    public static final int SHARDS_NEEDED = 9;
    public static final IntegerProperty SHARDS = IntegerProperty.create("shards", 0, SHARDS_NEEDED);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public DreadPortalKeystoneBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SHARDS, 0).setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHARDS, AXIS);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new DreadPortalKeystoneBlockEntity(pos, state);
    }

    public static boolean isActive(BlockState state) {
        return state.getValue(SHARDS) >= SHARDS_NEEDED;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level,
                                                       @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand,
                                                       @NotNull BlockHitResult hit) {
        if (!stack.is(LegendsItems.DREAD_PORTAL_SHARD.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (isActive(state)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            int wanted = player.isShiftKeyDown() ? SHARDS_NEEDED - state.getValue(SHARDS) : 1;
            int inserted = insertShards(server, pos, state, Math.min(wanted, stack.getCount()));
            if (!player.getAbilities().instabuild) {
                stack.shrink(inserted);
            }
            int now = server.getBlockState(pos).getValue(SHARDS);
            player.displayClientMessage(now >= SHARDS_NEEDED
                    ? Component.translatable("message.iaf_legends.portal.awakened")
                    : Component.translatable("message.iaf_legends.portal.inserted", now, SHARDS_NEEDED), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                        @NotNull Player player, @NotNull BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            if (isActive(state)) {
                // relight a portal whose opening was blocked or broken
                if (!DreadPortalShape.isFrameIntact(server, pos, state.getValue(AXIS))) {
                    player.displayClientMessage(Component.translatable("message.iaf_legends.portal.frame_broken"), true);
                } else if (!DreadPortalShape.light(server, pos, state.getValue(AXIS))) {
                    player.displayClientMessage(Component.translatable("message.iaf_legends.portal.blocked"), true);
                }
            } else {
                player.displayClientMessage(Component.translatable("message.iaf_legends.portal.inserted", state.getValue(SHARDS), SHARDS_NEEDED), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Inserts up to {@code count} shards. Returns how many were taken. The ninth shard lights the portal
     * (shards are only taken while the frame is intact).
     */
    public static int insertShards(ServerLevel level, BlockPos pos, BlockState state, int count) {
        Direction.Axis axis = state.getValue(AXIS);
        if (count <= 0 || isActive(state)) {
            return 0;
        }
        if (!DreadPortalShape.isFrameIntact(level, pos, axis)) {
            return 0;
        }
        int before = state.getValue(SHARDS);
        int after = Math.min(SHARDS_NEEDED, before + count);
        level.setBlock(pos, state.setValue(SHARDS, after), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.7F);
        if (after >= SHARDS_NEEDED) {
            DreadPortalShape.light(level, pos, axis);
            level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        return after - before;
    }
}
