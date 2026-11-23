package dev.ohnelags.iaflegends.gametest;

import dev.ohnelags.iaflegends.dread.loot.PortalShardData;
import dev.ohnelags.iaflegends.dread.loot.PortalShardLootModifier;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalKeystoneBlock;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalKeystoneBlockEntity;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalShape;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The full portal journey, shared by the gametest and the smoke test on a real server:
 * place a mausoleum, loot its chests, awaken the portal with 9 shards, travel to the Dreadlands and back.
 */
public final class PortalFlow {
    public interface Check {
        void that(boolean ok, String message);
    }

    private PortalFlow() {
    }

    /**
     * Places a real Ice and Fire mausoleum like /place structure, but also records the structure start in the chunks
     * (as world generation does), so the structure can be looked up afterwards.
     * Ice and Fire generates a mausoleum in only 50 % of the attempts, so a few chunks are tried.
     */
    public static BlockPos placeMausoleum(ServerLevel level, BlockPos base) {
        net.minecraft.world.level.levelgen.structure.Structure structure = level.registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(PortalShardLootModifier.MAUSOLEUM);
        var generator = level.getChunkSource().getGenerator();
        for (int attempt = 0; attempt < 40; attempt++) {
            net.minecraft.world.level.ChunkPos startChunk = new net.minecraft.world.level.ChunkPos(base.offset(attempt * 96, 0, 0));
            for (int cx = -3; cx <= 3; cx++) {
                for (int cz = -3; cz <= 3; cz++) {
                    level.getChunk(startChunk.x + cx, startChunk.z + cz);
                }
            }
            StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), startChunk, 0, level, b -> true);
            if (!start.isValid()) {
                continue;
            }
            var box = start.getBoundingBox();
            net.minecraft.world.level.ChunkPos min = new net.minecraft.world.level.ChunkPos(box.minX() >> 4, box.minZ() >> 4);
            net.minecraft.world.level.ChunkPos max = new net.minecraft.world.level.ChunkPos(box.maxX() >> 4, box.maxZ() >> 4);
            level.getChunk(startChunk.x, startChunk.z).setStartForStructure(structure, start);
            net.minecraft.world.level.ChunkPos.rangeClosed(min, max).forEach(cp ->
                    level.getChunk(cp.x, cp.z).addReferenceForStructure(structure, startChunk.toLong()));
            net.minecraft.world.level.ChunkPos.rangeClosed(min, max).forEach(cp -> start.placeInChunk(level, level.structureManager(), generator,
                    level.getRandom(), new net.minecraft.world.level.levelgen.structure.BoundingBox(cp.getMinBlockX(), level.getMinBuildHeight(),
                            cp.getMinBlockZ(), cp.getMaxBlockX(), level.getMaxBuildHeight(), cp.getMaxBlockZ()), cp));
            return box.getCenter();
        }
        throw new IllegalStateException("no mausoleum could be generated in 40 chunks");
    }

    static List<BlockPos> find(ServerLevel level, BlockPos center, Predicate<BlockState> test) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-48, -32, -48), center.offset(48, 64, 48))) {
            if (test.test(level.getBlockState(p))) {
                out.add(p.immutable());
            }
        }
        return out;
    }

    /** Runs the journey. Returns a short report. */
    public static String run(ServerLevel level, BlockPos base, Check check) {
        BlockPos origin = placeMausoleum(level, base);

        List<BlockPos> keystones = find(level, origin, s -> s.is(LegendsBlocks.DREAD_PORTAL_KEYSTONE.get()));
        check.that(keystones.size() == 1, "expected one keystone in the mausoleum, found " + keystones.size());
        BlockPos keystone = keystones.get(0);
        BlockState state = level.getBlockState(keystone);
        Direction.Axis axis = state.getValue(DreadPortalKeystoneBlock.AXIS);
        check.that(state.getValue(DreadPortalKeystoneBlock.SHARDS) == 0, "keystone must start empty");
        check.that(DreadPortalShape.isFrameIntact(level, keystone, axis), "portal frame in the mausoleum is not intact");

        StructureStart start = PortalShardLootModifier.mausoleumAt(level, keystone);
        check.that(start != null, "keystone not inside a mausoleum structure");
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        int shards = 0;
        int chests = 0;
        for (BlockPos chestPos : find(level, origin, s -> s.is(Blocks.CHEST))) {
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                chest.unpackLootTable(player);
                chests++;
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    ItemStack stack = chest.getItem(i);
                    if (stack.is(LegendsItems.DREAD_PORTAL_SHARD.get())) {
                        shards += stack.getCount();
                    }
                }
            }
        }
        check.that(chests >= 10, "mausoleum chests found: " + chests);
        check.that(shards <= 2, "a mausoleum gave " + shards + " shards");
        check.that(shards == PortalShardData.get(level).given(start.getChunkPos().toLong()), "shard bookkeeping mismatch");

        check.that(DreadPortalKeystoneBlock.insertShards(level, keystone, level.getBlockState(keystone), 8) == 8, "8 shards not taken");
        check.that(!DreadPortalKeystoneBlock.isActive(level.getBlockState(keystone)), "portal awake with 8 shards");
        check.that(!level.getBlockState(keystone.above()).is(LegendsBlocks.DREAD_PORTAL.get()), "portal surface before the 9th shard");
        check.that(DreadPortalKeystoneBlock.insertShards(level, keystone, level.getBlockState(keystone), 5) == 1, "only one more shard fits");
        check.that(DreadPortalKeystoneBlock.isActive(level.getBlockState(keystone)), "portal not awake with 9 shards");
        for (BlockPos p : DreadPortalShape.openingPositions(keystone, axis)) {
            check.that(level.getBlockState(p).is(LegendsBlocks.DREAD_PORTAL.get()), "opening not filled at " + p);
        }

        BlockPos portal = keystone.above(2);
        Pig pig = EntityType.PIG.create(level);
        pig.moveTo(Vec3.atBottomCenterOf(portal));
        level.addFreshEntity(pig);
        DimensionTransition there = DreadPortalTravel.destination(level, pig, portal);
        ServerLevel expected = DreadPortalTravel.dreadlandsLevel.apply(level.getServer());
        check.that(there != null && there.newLevel() == expected, "portal does not lead to the Dreadlands");
        ServerLevel dreadlands = there.newLevel();
        Entity arrived = pig.changeDimension(there);
        check.that(arrived != null && arrived.level() == dreadlands, "pig did not arrive in the Dreadlands");

        DreadPortalKeystoneBlockEntity home = (DreadPortalKeystoneBlockEntity) level.getBlockEntity(keystone);
        BlockPos returnKeystone = home.getLinkedKeystone();
        check.that(home.getLinkedLevel() == dreadlands.dimension() && returnKeystone != null, "mausoleum portal not linked");
        check.that(DreadPortalKeystoneBlock.isActive(dreadlands.getBlockState(returnKeystone)), "return portal not awake");
        check.that(arrived.blockPosition().distManhattan(returnKeystone) <= 3, "arrived far from the return portal");

        DimensionTransition back = DreadPortalTravel.destination(dreadlands, arrived, returnKeystone.above(2));
        check.that(back != null && back.newLevel() == level, "return portal does not lead home");
        check.that(BlockPos.containing(back.pos()).distManhattan(keystone) <= 2, "return arrival not at the mausoleum portal: " + back.pos());

        DimensionTransition again = DreadPortalTravel.destination(level, player, portal);
        check.that(again != null && BlockPos.containing(again.pos()).distManhattan(returnKeystone) <= 2, "second trip went elsewhere");
        arrived.discard();
        return "mausoleum at " + origin + ", keystone " + keystone + ", shards from chests " + shards + "/" + chests
                + " chests, return portal " + returnKeystone + " in " + dreadlands.dimension().location()
                + " (biome " + dreadlands.getBiome(returnKeystone).unwrapKey().map(k -> k.location().toString()).orElse("?") + ")";
    }
}
