package dev.ohnelags.iaflegends.dread.portal;

import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometry of a Dread Portal, relative to its keystone (middle of the bottom row):
 * a frame 5 wide and 6 tall along the keystone's horizontal axis, with a 3x4 opening.
 */
public final class DreadPortalShape {
    public static final int HALF_WIDTH = 2;
    public static final int HEIGHT = 6;

    private DreadPortalShape() {
    }

    public static Direction along(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    public static List<BlockPos> framePositions(BlockPos keystone, Direction.Axis axis) {
        Direction side = along(axis);
        List<BlockPos> out = new ArrayList<>();
        for (int d = -HALF_WIDTH; d <= HALF_WIDTH; d++) {
            for (int y = 0; y < HEIGHT; y++) {
                boolean edge = Math.abs(d) == HALF_WIDTH || y == 0 || y == HEIGHT - 1;
                if (edge && !(d == 0 && y == 0)) {
                    out.add(keystone.relative(side, d).above(y));
                }
            }
        }
        return out;
    }

    public static List<BlockPos> openingPositions(BlockPos keystone, Direction.Axis axis) {
        Direction side = along(axis);
        List<BlockPos> out = new ArrayList<>();
        for (int d = -HALF_WIDTH + 1; d <= HALF_WIDTH - 1; d++) {
            for (int y = 1; y < HEIGHT - 1; y++) {
                out.add(keystone.relative(side, d).above(y));
            }
        }
        return out;
    }

    /** All frame blocks are Dread stone (tag iaf_legends:dread_portal_frame). */
    public static boolean isFrameIntact(Level level, BlockPos keystone, Direction.Axis axis) {
        for (BlockPos pos : framePositions(keystone, axis)) {
            if (!level.getBlockState(pos).is(LegendsBlocks.DREAD_PORTAL_FRAME)) {
                return false;
            }
        }
        return true;
    }

    /** Fills the opening with portal blocks. Returns false if the opening is blocked by solid blocks. */
    public static boolean light(Level level, BlockPos keystone, Direction.Axis axis) {
        List<BlockPos> opening = openingPositions(keystone, axis);
        for (BlockPos pos : opening) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(LegendsBlocks.DREAD_PORTAL.get()) && !state.canBeReplaced()) {
                return false;
            }
        }
        BlockState portal = LegendsBlocks.DREAD_PORTAL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
        for (BlockPos pos : opening) {
            level.setBlock(pos, portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return true;
    }

    /** Builds a complete frame (Dread stone bricks) with an active keystone and portal. Used for the return portal. */
    public static void build(Level level, BlockPos keystone, Direction.Axis axis, BlockState keystoneState) {
        BlockState frame = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("iceandfire", "dread_stone_bricks_chiseled"))
                .defaultBlockState();
        for (BlockPos pos : framePositions(keystone, axis)) {
            level.setBlock(pos, frame, Block.UPDATE_ALL);
        }
        level.setBlock(keystone, keystoneState, Block.UPDATE_ALL);
        light(level, keystone, axis);
    }
}
