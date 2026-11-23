package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.config.LegendsConfig;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** M2: Lich staff, portal shards, the mausoleum portal and the trip to the Dreadlands (not shipped). */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class DreadPortalGameTests {
    private DreadPortalGameTests() {
    }

    private static List<ItemStack> lichLoot(GameTestHelper helper, boolean byPlayer) {
        ServerLevel level = helper.getLevel();
        Monster lich = (Monster) IafEntities.DREAD_LICH.get().create(level);
        lich.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(5, 2, 5)));
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        LootParams.Builder params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, lich)
                .withParameter(LootContextParams.ORIGIN, lich.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player));
        if (byPlayer) {
            params.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player);
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(lich.getLootTable());
        return table.getRandomItems(params.create(LootContextParamSets.ENTITY));
    }

    private static boolean hasStaff(List<ItemStack> loot) {
        return loot.stream().anyMatch(s -> s.is(IafItems.LICH_STAFF.get()));
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void lichDropsItsStaffOnlyToPlayers(GameTestHelper helper) {
        double before = LegendsConfig.LICH_STAFF_CHANCE.get();
        try {
            LegendsConfig.LICH_STAFF_CHANCE.set(1.0);
            helper.assertTrue(hasStaff(lichLoot(helper, true)), "chance 1.0: lich killed by a player must drop its staff");
            helper.assertTrue(!hasStaff(lichLoot(helper, false)), "no staff without a player kill");
            LegendsConfig.LICH_STAFF_CHANCE.set(0.0);
            helper.assertTrue(!hasStaff(lichLoot(helper, true)), "chance 0.0: no staff");
        } finally {
            LegendsConfig.LICH_STAFF_CHANCE.set(before);
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void mausoleumsHideAtMostTwoShards(GameTestHelper helper) {
        PortalShardData data = new PortalShardData();
        RandomSource random = RandomSource.create(42);
        int structures = 4000;
        int withOne = 0;
        int withTwo = 0;
        for (long s = 0; s < structures; s++) {
            int found = 0;
            for (int chest = 0; chest < 17; chest++) {
                if (data.rollChest(s, random, 0.75, 0.05)) {
                    found++;
                }
            }
            helper.assertTrue(found <= 2, "mausoleum " + s + " gave " + found + " shards");
            helper.assertTrue(found == data.given(s), "bookkeeping");
            if (found >= 1) {
                withOne++;
            }
            if (found == 2) {
                withTwo++;
            }
        }
        double one = withOne / (double) structures;
        double two = withTwo / (double) structures;
        // first shard: 0.75 hidden, found in 17 chests with 1 - 0.7^17 (~99.8 %)
        helper.assertTrue(one > 0.70 && one < 0.80, "share with at least one shard " + one);
        // second shard: 0.75 * 0.05 = 3.75 %, minus chests not reached
        helper.assertTrue(two > 0.015 && two < 0.06, "share with two shards " + two);
        helper.succeed();
    }

    /**
     * The whole journey on a real mausoleum. The gametest server has no datapack dimensions, so the portal leads into
     * the End here; the smoke test (gradlew runSmokeServer) runs the same journey into the real Dreadlands.
     */
    @GameTest(template = "arena", timeoutTicks = 400)
    public static void mausoleumPortalAwakensWithNineShardsAndTravels(GameTestHelper helper) {
        var previous = DreadPortalTravel.dreadlandsLevel;
        DreadPortalTravel.dreadlandsLevel = server -> server.getLevel(net.minecraft.world.level.Level.END);
        try {
            String report = PortalFlow.run(helper.getLevel(), helper.absolutePos(BlockPos.ZERO).offset(1500, 0, 0), helper::assertTrue);
            dev.ohnelags.iaflegends.IafLegends.LOGGER.info("Portal journey: {}", report);
        } finally {
            DreadPortalTravel.dreadlandsLevel = previous;
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void dreadlandsWorldgenIsRegistered(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        for (String b : new String[]{"dread_wastes", "dreadwood_forest", "black_glacier", "ossuary_fields"}) {
            helper.assertTrue(biomes.containsKey(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("iaf_legends", b))), "biome " + b);
        }
        helper.assertTrue(access.registryOrThrow(Registries.NOISE_SETTINGS).containsKey(ResourceLocation.fromNamespaceAndPath("iaf_legends", "dreadlands")), "noise settings");
        var type = access.registryOrThrow(Registries.DIMENSION_TYPE).get(ResourceLocation.fromNamespaceAndPath("iaf_legends", "dreadlands"));
        helper.assertTrue(type != null && type.fixedTime().orElse(0) == 18000, "Dreadlands dimension type must be eternal night");
        helper.succeed();
    }
}
