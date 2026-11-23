package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.dread.entity.BlackFrost;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** M0 spikes (not shipped): Dread Queen and Black Frost work on top of the Ice and Fire CE classes. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class DreadSpikeGameTests {
    private DreadSpikeGameTests() {
    }

    private static <T extends Mob> T spawnInitialized(GameTestHelper helper, net.minecraft.world.entity.EntityType<T> type, BlockPos rel) {
        ServerLevel level = helper.getLevel();
        T mob = type.create(level);
        BlockPos pos = helper.absolutePos(rel);
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWN_EGG, null);
        level.addFreshEntity(mob);
        return mob;
    }

    /** Black Frosts bound to this queen (tests run side by side, so other tests' dragons may be close). */
    private static List<BlackFrost> blackFrostsOf(GameTestHelper helper, DreadQueen queen) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(80);
        return helper.getLevel().getEntitiesOfClass(BlackFrost.class, box, f -> queen.getUUID().equals(f.getQueenId()));
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void dreadQueenRegisteredAndEquipped(GameTestHelper helper) {
        DreadQueen queen = spawnInitialized(helper, LegendsEntities.DREAD_QUEEN.get(), new BlockPos(20, 2, 20));
        helper.assertTrue(queen.getMaxHealth() == 750.0F, "queen max health " + queen.getMaxHealth());
        helper.assertTrue(queen.getHealth() == 750.0F, "queen health " + queen.getHealth());
        helper.assertTrue(queen.getItemBySlot(EquipmentSlot.MAINHAND).is(IafItems.DREAD_QUEEN_SWORD.get()), "queen sword missing");
        helper.assertTrue(queen.getItemBySlot(EquipmentSlot.OFFHAND).is(IafItems.DREAD_QUEEN_STAFF.get()), "queen staff missing");
        helper.assertTrue(queen.isDormant(), "queen must spawn dormant");
        helper.assertTrue(queen.isAlliedTo(IafEntities.DREAD_THRALL.get().create(helper.getLevel())), "queen must be allied to dread mobs");
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(queen.isAlive() && queen.isDormant(), "queen must stay dormant without players");
            helper.assertTrue(blackFrostsOf(helper, queen).isEmpty(), "no Black Frost before awakening");
            queen.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void blackFrostIsGrownBoundIceDragon(GameTestHelper helper) {
        BlackFrost frost = spawnInitialized(helper, LegendsEntities.BLACK_FROST.get(), new BlockPos(20, 2, 20));
        helper.assertTrue(frost.getDragonStage() == 5, "Black Frost stage " + frost.getDragonStage());
        helper.assertTrue(frost.getMaxHealth() == 500.0F, "Black Frost max health " + frost.getMaxHealth());
        helper.assertTrue(!frost.isTame(), "Black Frost must not be tame");
        helper.assertTrue(frost.isAlliedTo(IafEntities.DREAD_LICH.get().create(helper.getLevel())), "Black Frost must be allied to liches");
        // let the full Ice and Fire dragon AI tick for a few seconds
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(frost.isAlive() && !frost.isModelDead(), "Black Frost died while ticking");
            helper.assertTrue(frost.getMaxHealth() == 500.0F, "health changed by dragon attribute refresh: " + frost.getMaxHealth());
            frost.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void playerAwakensQueenWhoSummonsBlackFrostOnce(GameTestHelper helper) {
        DreadQueen queen = spawnInitialized(helper, LegendsEntities.DREAD_QUEEN.get(), new BlockPos(20, 2, 20));
        // A mock ServerPlayer crashes the gametest server (Ice and Fire syncs its attachments to every player), so the
        // proximity check is fed with a FakePlayer instead of the level's player list.
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        BlockPos far = helper.absolutePos(new BlockPos(20, 2, 20)).east(60);
        player.moveTo(far.getX() + 0.5, far.getY(), far.getZ() + 0.5);
        helper.assertTrue(!queen.checkAwaken(helper.getLevel(), List.of(player)), "queen awakened by a player 60 blocks away");
        BlockPos near = helper.absolutePos(new BlockPos(10, 2, 20));
        player.moveTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
        helper.assertTrue(queen.checkAwaken(helper.getLevel(), List.of(player)), "queen did not awaken with a player 10 blocks away");

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!queen.isDormant(), "queen still dormant");
            List<BlackFrost> frosts = blackFrostsOf(helper, queen);
            helper.assertTrue(frosts.size() == 1, "expected exactly one Black Frost, found " + frosts.size());
            BlackFrost frost = frosts.get(0);
            helper.assertTrue(queen.getUUID().equals(frost.getQueenId()), "Black Frost not bound to the queen");
            helper.assertTrue(queen.getBlackFrost() == frost, "queen does not know her Black Frost");
            // a second awakening must not summon another dragon
            queen.awaken(helper.getLevel(), player);
            queen.summonBlackFrost(helper.getLevel());
            helper.assertTrue(blackFrostsOf(helper, queen).size() == 1, "Black Frost was summoned twice");

            // Black Frost does not outlive her queen
            queen.kill();
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(frost.isModelDead() || !frost.isAlive(), "Black Frost survived the queen");
                frost.discard();
                queen.discard();
                helper.succeed();
            });
        });
    }
}
