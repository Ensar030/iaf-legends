package dev.ohnelags.iaflegends.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Sable-dependent half of the ship test. Not a test holder, so it is only loaded when Sable is present. */
final class ShipRig {
    private ShipRig() {
    }

    static void run(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos o = helper.absolutePos(new BlockPos(18, 12, 18));
        java.util.List<BlockPos> blocks = new java.util.ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockPos p = o.offset(x, 0, z);
                level.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 3);
                blocks.add(p);
            }
        }
        var bounds = new dev.ryanhcode.sable.companion.math.BoundingBox3i(o.offset(-2, 0, -2), o.offset(2, 0, 2));
        var ship = dev.ryanhcode.sable.api.SubLevelAssemblyHelper.assembleBlocks(level, o, blocks, bounds);
        helper.assertTrue(ship != null, "the ship was assembled");
        helper.runAfterDelay(5, () -> {
            var box = ship.getPlot().getBoundingBox();
            int before = 0;
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (!level.getBlockState(p).isAir()) {
                    before++;
                }
            }
            var centre = ship.boundingBox().center();
            Vec3 point = new Vec3(centre.x, centre.y, centre.z);
            var hooks = dev.ohnelags.iaflegends.kraken.compat.ShipHooks.class;
            helper.assertTrue(dev.ohnelags.iaflegends.kraken.compat.ShipHooks.occupiedShipsNear(level, point, 50.0).isEmpty(),
                    "a ship without a player aboard is left alone");
            helper.assertTrue(dev.ohnelags.iaflegends.kraken.compat.ShipHooks.tearHull(level, ship.getUniqueId(), point), "a hull block tore out");
            dev.ohnelags.iaflegends.kraken.compat.ShipHooks.pull(level, ship.getUniqueId(), point.add(10, 0, 0));
            int after = 0;
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (!level.getBlockState(p).isAir()) {
                    after++;
                }
            }
            helper.assertTrue(after == before - 1, "exactly one block left the hull: " + before + " -> " + after);
            helper.succeed();
        });
    }
}
