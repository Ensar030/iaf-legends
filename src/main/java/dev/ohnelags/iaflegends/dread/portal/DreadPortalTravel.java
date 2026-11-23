package dev.ohnelags.iaflegends.dread.portal;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where a Dread Portal leads.
 * <ul>
 *     <li>A mausoleum portal leads to the same X/Z in the Dreadlands. The first trip builds a paired return portal there.</li>
 *     <li>The return portal leads back to the mausoleum portal it is paired with.</li>
 * </ul>
 */
public final class DreadPortalTravel {
    public static final ResourceKey<Level> DREADLANDS = ResourceKey.create(Registries.DIMENSION, IafLegends.id("dreadlands"));

    /**
     * Resolves the Dreadlands level. Gametests replace it: the gametest server builds its world from a preset and has
     * no datapack dimensions, so the tests send portals into another level instead.
     */
    public static java.util.function.Function<net.minecraft.server.MinecraftServer, ServerLevel> dreadlandsLevel =
            server -> server.getLevel(DREADLANDS);

    private DreadPortalTravel() {
    }

    public static boolean isDreadlands(ServerLevel level) {
        return level == dreadlandsLevel.apply(level.getServer());
    }

    @Nullable
    public static BlockPos findKeystone(Level level, BlockPos portalPos) {
        for (int dy = 1; dy <= DreadPortalShape.HEIGHT - 2; dy++) {
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Direction side = DreadPortalShape.along(axis);
                for (int d = -1; d <= 1; d++) {
                    BlockPos candidate = portalPos.below(dy).relative(side, d);
                    BlockState state = level.getBlockState(candidate);
                    if (state.is(LegendsBlocks.DREAD_PORTAL_KEYSTONE.get()) && state.getValue(DreadPortalKeystoneBlock.AXIS) == axis) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    public static DimensionTransition destination(ServerLevel level, Entity entity, BlockPos portalPos) {
        BlockPos keystone = findKeystone(level, portalPos);
        if (keystone == null || !(level.getBlockEntity(keystone) instanceof DreadPortalKeystoneBlockEntity source)) {
            return null;
        }
        ServerLevel target = null;
        BlockPos targetKeystone = null;
        if (source.getLinkedLevel() != null && source.getLinkedKeystone() != null) {
            target = level.getServer().getLevel(source.getLinkedLevel());
            targetKeystone = source.getLinkedKeystone();
            if (target != null && !target.getBlockState(targetKeystone).is(LegendsBlocks.DREAD_PORTAL_KEYSTONE.get())) {
                // the other side was destroyed: rebuild it on the way to the Dreadlands, otherwise give up
                if (isDreadlands(target)) {
                    targetKeystone = buildReturnPortal(target, targetKeystone.getX(), targetKeystone.getZ(), level.dimension(), keystone,
                            level.getBlockState(keystone).getValue(DreadPortalKeystoneBlock.AXIS));
                } else {
                    return null;
                }
            }
        } else if (!isDreadlands(level)) {
            target = dreadlandsLevel.apply(level.getServer());
            if (target == null) {
                return null;
            }
            Direction.Axis axis = level.getBlockState(keystone).getValue(DreadPortalKeystoneBlock.AXIS);
            targetKeystone = buildReturnPortal(target, keystone.getX(), keystone.getZ(), level.dimension(), keystone, axis);
            source.link(target.dimension(), targetKeystone);
        }
        if (target == null || targetKeystone == null) {
            return null;
        }
        Vec3 arrival = arrivalPoint(target, targetKeystone);
        Direction facing = facingAway(target, targetKeystone);
        return new DimensionTransition(target, arrival, Vec3.ZERO, facing.toYRot(), entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** Builds a platform and an awakened, paired portal at x/z in the Dreadlands. Returns the new keystone position. */
    public static BlockPos buildReturnPortal(ServerLevel dreadlands, int x, int z, ResourceKey<Level> homeLevel, BlockPos homeKeystone,
                                             Direction.Axis axis) {
        dreadlands.getChunk(x >> 4, z >> 4); // generates terrain
        int surface = dreadlands.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        surface = Math.max(dreadlands.getMinBuildHeight() + 8, Math.min(surface, dreadlands.getMaxBuildHeight() - 16));
        BlockPos platformCenter = new BlockPos(x, surface, z);
        Direction side = DreadPortalShape.along(axis);
        Direction perp = side.getClockWise();
        BlockState platform = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("iceandfire", "dread_stone_bricks")).defaultBlockState();
        for (int a = -3; a <= 3; a++) {
            for (int p = -2; p <= 2; p++) {
                BlockPos base = platformCenter.relative(side, a).relative(perp, p);
                dreadlands.setBlock(base, platform, Block.UPDATE_ALL);
                for (int y = 1; y <= DreadPortalShape.HEIGHT + 1; y++) {
                    dreadlands.setBlock(base.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        BlockPos keystone = platformCenter.above();
        BlockState keystoneState = LegendsBlocks.DREAD_PORTAL_KEYSTONE.get().defaultBlockState()
                .setValue(DreadPortalKeystoneBlock.AXIS, axis)
                .setValue(DreadPortalKeystoneBlock.SHARDS, DreadPortalKeystoneBlock.SHARDS_NEEDED);
        DreadPortalShape.build(dreadlands, keystone, axis, keystoneState);
        if (dreadlands.getBlockEntity(keystone) instanceof DreadPortalKeystoneBlockEntity be) {
            be.link(homeLevel, homeKeystone);
        }
        return keystone;
    }

    /** The open side in front of the portal. */
    static Direction facingAway(Level level, BlockPos keystone) {
        Direction.Axis axis = level.getBlockState(keystone).getOptionalValue(DreadPortalKeystoneBlock.AXIS).orElse(Direction.Axis.X);
        Direction perp = DreadPortalShape.along(axis).getClockWise();
        return isFree(level, keystone.relative(perp)) ? perp : (isFree(level, keystone.relative(perp.getOpposite())) ? perp.getOpposite() : perp);
    }

    static Vec3 arrivalPoint(Level level, BlockPos keystone) {
        return Vec3.atBottomCenterOf(keystone.relative(facingAway(level, keystone)));
    }

    private static boolean isFree(Level level, BlockPos feet) {
        return !level.getBlockState(feet).blocksMotion() && !level.getBlockState(feet.above()).blocksMotion();
    }
}
