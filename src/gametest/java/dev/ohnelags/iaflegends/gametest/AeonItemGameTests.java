package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.aeon.AeonEvents;
import dev.ohnelags.iaflegends.aeon.Xp;
import dev.ohnelags.iaflegends.aeon.AeonLeap;
import dev.ohnelags.iaflegends.aeon.ModeGuard;
import dev.ohnelags.iaflegends.aeon.TimeRewind;
import dev.ohnelags.iaflegends.aeon.TimeWeather;
import dev.ohnelags.iaflegends.aeon.block.AeonEggBlock;
import dev.ohnelags.iaflegends.aeon.entity.AeonTamed;
import dev.ohnelags.iaflegends.registry.LegendsAttachments;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The End of Eternity, the Aeon Egg, the tamed Aeon Dragon and the dimension leap. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class AeonItemGameTests {
    private static final BlockPos AT = new BlockPos(20, 2, 20);

    private AeonItemGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "aeon_tester"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        p.experienceLevel = 0;
        p.getCooldowns().removeCooldown(LegendsItems.END_OF_ETERNITY.get());
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        return p;
    }

    private static void tick(ServerPlayer player) {
        TimeRewind.onTick(new PlayerTickEvent.Post(player));
        AeonLeap.onTick(new PlayerTickEvent.Post(player));
    }

    // --- time and weather ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theClockTurnsTheShortWay(GameTestHelper helper) {
        helper.assertTrue(TimeWeather.timeDelta(1000, 3000) == 2000, "forward");
        helper.assertTrue(TimeWeather.timeDelta(3000, 1000) == -2000, "back");
        helper.assertTrue(TimeWeather.timeDelta(23000, 1000) == 2000 && TimeWeather.timeDelta(1000, 23000) == -2000, "over midnight");
        helper.assertTrue(TimeWeather.timeDelta(24000 * 5 + 6000, 6000) == 0, "whole days do not count");
        helper.assertTrue(TimeWeather.timeCost(0) == 0 && TimeWeather.timeCost(1) == 1 && TimeWeather.timeCost(-2500) == 3, "a little costs at least a level");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theArtifactTurnsTimeForExperienceAndRestoresAtOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, AT);
        helper.assertTrue(TimeWeather.apply(p, 0, TimeWeather.KEEP_WEATHER) == TimeWeather.Result.NO_ARTIFACT, "without the artifact in the hand nothing happens");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(LegendsItems.END_OF_ETERNITY.get()));
        long before = level.getDayTime();
        int target = (int) Math.floorMod(before + 3000, 24000L);
        helper.assertTrue(TimeWeather.apply(p, target, TimeWeather.KEEP_WEATHER) == TimeWeather.Result.NOT_ENOUGH_XP, "no levels, no time");
        p.experienceLevel = 10;
        try {
            helper.assertTrue(TimeWeather.apply(p, target, TimeWeather.KEEP_WEATHER) == TimeWeather.Result.DONE, "with levels it works");
            helper.assertTrue(level.getDayTime() == before + 3000, "the clock moved by 3000: " + (level.getDayTime() - before));
            helper.assertTrue(Xp.points(p) == Xp.pointsForLevels(10) - Xp.pointsForLevels(TimeWeather.timeCost(3000)), "and it cost points: " + Xp.points(p));
            helper.assertTrue(TimeWeather.apply(p, target, TimeWeather.KEEP_WEATHER) == TimeWeather.Result.NOTHING, "no change, no cost");
        } finally {
            level.setDayTime(before); // tests run side by side: put the clock back in the same tick
        }
        p.setGameMode(GameType.CREATIVE);
        p.experienceLevel = 0;
        try {
            helper.assertTrue(TimeWeather.apply(p, target, TimeWeather.KEEP_WEATHER) == TimeWeather.Result.DONE && p.experienceLevel == 0, "creative players pay nothing");
        } finally {
            level.setDayTime(before);
        }
        helper.succeed();
    }

    // --- the rewind ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aDeadlyBlowSendsTheHolderBackAsAGhost(GameTestHelper helper) {
        ServerPlayer p = player(helper, AT);
        p.getInventory().add(new ItemStack(LegendsItems.END_OF_ETERNITY.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(LegendsItems.END_OF_ETERNITY.get()));
        Vec3 start = p.position();
        for (int i = 0; i < 30; i++) {
            TimeRewind.record(p);
        }
        p.moveTo(start.add(30.0, 0.0, 0.0));
        p.setHealth(20.0F);
        helper.assertTrue(!TimeRewind.tryRescue(p, 5.0F), "a blow that does not kill is nothing special");
        helper.assertTrue(!TimeRewind.tryRescue(p, 100.0F), "without the levels the blow kills");
        p.experienceLevel = 45;
        helper.assertTrue(TimeRewind.tryRescue(p, 100.0F), "with them the blow is turned away");
        helper.assertTrue(Xp.points(p) == Xp.pointsForLevels(45) - Xp.pointsForLevels(40), "at a price of 40 levels in points: " + Xp.points(p));
        helper.assertTrue(TimeRewind.isGhost(p) && ModeGuard.isActive(p) && p.gameMode.getGameModeForPlayer() == GameType.SPECTATOR, "the holder is a ghost");
        helper.assertTrue(!TimeRewind.tryRescue(p, 100.0F), "and cannot be rescued twice at once");
        for (int i = 0; i < 200 && TimeRewind.isGhost(p); i++) {
            tick(p);
        }
        helper.assertTrue(!TimeRewind.isGhost(p) && p.position().distanceTo(start) < 1.0, "the ghost lands where the holder stood: " + p.position());
        helper.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && !ModeGuard.isActive(p), "and is whole again, in the old mode");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theModeGuardRestoresAStrandedPlayer(GameTestHelper helper) {
        ServerPlayer p = player(helper, AT);
        p.setGameMode(GameType.ADVENTURE);
        helper.assertTrue(ModeGuard.enter(p) && p.gameMode.getGameModeForPlayer() == GameType.SPECTATOR, "spectator for a while");
        helper.assertTrue(!ModeGuard.enter(p), "one session at a time");
        ModeGuard.leave(p);
        helper.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE, "the old mode comes back");
        // a crash left the player in spectator mode with the old mode saved
        p.setData(LegendsAttachments.SAVED_MODE, GameType.SURVIVAL.getId());
        p.setGameMode(GameType.SPECTATOR);
        ModeGuard.onLogin(new PlayerEvent.PlayerLoggedInEvent(p));
        helper.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "logging in again frees them");
        helper.succeed();
    }

    // --- the egg ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void lightningHatchesTheEggForItsOwner(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos egg = helper.absolutePos(AT);
        level.setBlockAndUpdate(egg, LegendsBlocks.AEON_EGG.get().defaultBlockState());
        UUID owner = UUID.randomUUID();
        ((AeonEggBlock.Entity) level.getBlockEntity(egg)).setOwner(owner);
        LightningBolt far = EntityType.LIGHTNING_BOLT.create(level);
        far.moveTo(Vec3.atBottomCenterOf(egg.offset(40, 0, 0)));
        far.setVisualOnly(true);
        level.addFreshEntity(far);
        helper.assertTrue(level.getBlockState(egg).is(LegendsBlocks.AEON_EGG.get()), "distant lightning leaves it alone");
        LightningBolt near = EntityType.LIGHTNING_BOLT.create(level);
        near.moveTo(Vec3.atBottomCenterOf(egg.offset(2, 0, 0)));
        near.setVisualOnly(true);
        level.addFreshEntity(near);
        helper.assertTrue(!level.getBlockState(egg).is(LegendsBlocks.AEON_EGG.get()), "close lightning cracks it");
        var dragons = level.getEntitiesOfClass(AeonTamed.class, new net.minecraft.world.phys.AABB(egg).inflate(8));
        helper.assertTrue(dragons.size() == 1, "and a dragon hatches: " + dragons.size());
        AeonTamed dragon = dragons.get(0);
        helper.assertTrue(owner.equals(dragon.getOwnerUUID()) && dragon.isTame(), "it is tamed, and belongs to the one who set the egg down");
        helper.assertTrue(dragon.getDragonStage() == 1, "a baby");
        helper.assertTrue(AeonEvents.hatchNear(level, egg) == 0, "no second egg");
        dragon.discard();
        BlockPos orphan = egg.offset(10, 0, 0);
        level.setBlockAndUpdate(orphan, LegendsBlocks.AEON_EGG.get().defaultBlockState());
        AeonTamed wild = AeonEggBlock.hatch(level, orphan);
        helper.assertTrue(wild != null && !wild.isTame() && wild.getOwnerUUID() == null, "an egg nobody set down hatches a wild dragon, never an ownerless pet");
        wild.discard();
        helper.succeed();
    }

    // --- the tamed dragon ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theTamedAeonGrowsOnToStageSix(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AeonTamed dragon = LegendsEntities.AEON_TAMED.get().create(level);
        dragon.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(dragon.blockPosition()), net.minecraft.world.entity.MobSpawnType.BREEDING, null);
        dragon.hatched(null);
        dragon.setAgeInDays(125);
        dragon.refreshDirtyAttributes();
        float stage5 = dragon.getRenderSize();
        float health5 = dragon.getMaxHealth();
        helper.assertTrue(dragon.getDragonStage() == 5 && stage5 == 30.0F, "at day 125 it is a full-grown stage 5 dragon");
        dragon.setAgeInDays(AeonTamed.stageSixAge() - 5);
        helper.assertTrue(dragon.getDragonStage() == 5 && dragon.getRenderSize() > 30.0F, "it keeps growing before stage 6: " + dragon.getRenderSize());
        dragon.growDragon(5);
        dragon.refreshDirtyAttributes();
        helper.assertTrue(dragon.getDragonStage() == 6 && dragon.getRenderSize() == AeonTamed.STAGE_SIX_SIZE, "at the stage six age it is huge: " + dragon.getRenderSize());
        helper.assertTrue(dragon.getMaxHealth() > health5, "and stronger: " + dragon.getMaxHealth() + " vs " + health5);
        dragon.setAgeInDays(500);
        helper.assertTrue(dragon.getAgeInDays() == AeonTamed.stageSixAge(), "age does not run away");
        dragon.discard();
        helper.succeed();
    }

    // --- the dimension leap ---

    private static AeonTamed adult(GameTestHelper helper, ServerPlayer owner) {
        ServerLevel level = helper.getLevel();
        AeonTamed dragon = LegendsEntities.AEON_TAMED.get().create(level);
        dragon.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(dragon.blockPosition()), net.minecraft.world.entity.MobSpawnType.BREEDING, null);
        dragon.hatched(owner.getUUID());
        dragon.setAgeInDays(AeonTamed.stageSixAge());
        level.addFreshEntity(dragon);
        return dragon;
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theLeapFliesACameraAndMovesTheDragonThere(GameTestHelper helper) {
        ServerPlayer p = player(helper, AT);
        AeonTamed dragon = adult(helper, p);
        // fake players cannot ride, so the riding itself is left out here: start(player, dragon) is what start(player) calls for a rider
        helper.assertTrue(AeonLeap.start(p, dragon) && AeonLeap.hasSession(p), "the leap starts");
        helper.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.SPECTATOR && p.getVehicle() == null, "the rider is a free camera");
        helper.assertTrue(!AeonLeap.start(p), "and a rider-less press cannot start a second one");
        helper.assertTrue(dragon.isNoAi() && AeonLeap.holds(dragon), "and the dragon waits");
        Vec3 target = p.position().add(100.0, 20.0, 0.0);
        p.setPos(target);
        helper.assertTrue(AeonLeap.finish(p), "the second press ends it");
        helper.assertTrue(dragon.position().distanceTo(target) < 70.0 && dragon.position().distanceTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT))) > 90.0,
                "the dragon is where the camera was: " + dragon.position());
        helper.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && !AeonLeap.hasSession(p), "the old game mode is back");
        helper.assertTrue(p.position().distanceTo(dragon.position()) < dragon.getBbHeight() + 5.0, "the rider is at the dragon");
        helper.assertTrue(!dragon.isNoAi() && !AeonLeap.holds(dragon), "and it is free");
        helper.assertTrue(AeonLeap.readyAt(dragon) > helper.getLevel().getGameTime() + 1000, "the next leap is a long way off");
        helper.assertTrue(!AeonLeap.start(p, dragon), "so a second leap is refused for now");
        dragon.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aLongLeapIsCalledBackAndOnlyTheOwnerOnAnAdultMayLeap(GameTestHelper helper) {
        ServerPlayer p = player(helper, AT);
        AeonTamed dragon = adult(helper, p);
        AeonLeap.start(p, dragon);
        p.setPos(p.getX() + 60.0, p.getY(), p.getZ());
        AeonLeap.cancel(p);
        helper.assertTrue(!AeonLeap.hasSession(p) && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && !dragon.isNoAi(), "calling the camera back frees the dragon and the mode");
        helper.assertTrue(p.position().distanceTo(dragon.position()) < dragon.getBbHeight() + 5.0, "the rider is back at the dragon");
        helper.assertTrue(dragon.position().distanceTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT))) < 2.0, "the dragon never moved");
        dragon.getPersistentData().putLong(AeonLeap.READY_KEY, 0L);
        ServerPlayer stranger = player(helper, AT.east(5));
        AeonTamed other = adult(helper, p);
        helper.assertTrue(!AeonLeap.start(stranger, other), "a stranger may not leap on someone else's dragon");
        other.setAgeInDays(100);
        other.setOwnerUUID(stranger.getUUID());
        helper.assertTrue(!AeonLeap.start(stranger, other), "and a dragon that has not reached stage 6 may not leap at all");
        dragon.discard();
        other.discard();
        helper.succeed();
    }
}
