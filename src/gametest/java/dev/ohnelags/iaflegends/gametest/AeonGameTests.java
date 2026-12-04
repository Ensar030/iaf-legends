package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.aeon.AeonBinding;
import dev.ohnelags.iaflegends.aeon.AeonLaser;
import dev.ohnelags.iaflegends.aeon.WingCycle;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * The Aeon Dragon is the vanilla Ender Dragon of the fight; only its fire is a laser. These tests run in the real End, where
 * every test gets a stretch of its own (64 blocks east of the one before).
 */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class AeonGameTests {
    private AeonGameTests() {
    }

    // --- pure helpers ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theLaserTurnsOnlyAsFastAsItMay(GameTestHelper helper) {
        Vec3 from = new Vec3(1, 0, 0);
        Vec3 to = new Vec3(0, 0, 1);
        Vec3 turned = AeonLaser.turnVector(from, to, AeonLaser.TURN);
        double angle = Math.toDegrees(Math.acos(from.dot(turned)));
        helper.assertTrue(Math.abs(angle - AeonLaser.TURN) < 0.01, "it turns by the limit: " + angle);
        helper.assertTrue(AeonLaser.turnVector(from, from, 5.0F).distanceTo(from) < 1.0E-6, "and stays when aimed");
        helper.assertTrue(Math.abs(AeonLaser.distanceToSegment(new Vec3(5, 3, 0), new Vec3(0, 0, 0), new Vec3(10, 0, 0)) - 3.0) < 1.0E-6,
                "the beam hurts what lies within its width of the line");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theWingsBeatThroughAllSixPosesOfTheModel(GameTestHelper helper) {
        boolean[] seen = new boolean[6];
        float flap = 0.0F;
        for (int tick = 0; tick < 400; tick++) {
            float old = flap;
            flap += 0.04F; // about the flap time per tick of a dragon in a hold pattern
            for (float partial = 0.0F; partial < 1.0F; partial += 0.25F) {
                int cycle = WingCycle.flightCycle(WingCycle.phase(old, flap, partial), partial);
                helper.assertTrue(cycle >= 0 && cycle < WingCycle.LENGTH, "the cycle stays inside the model's poses: " + cycle);
                seen[cycle / 10] = true;
            }
        }
        for (int pose = 0; pose < seen.length; pose++) {
            helper.assertTrue(seen[pose], "the wings pass through pose " + pose);
        }
        float a = WingCycle.phase(0.0F, 0.5F, 0.0F);
        float b = WingCycle.phase(0.0F, 0.5F, 1.0F);
        helper.assertTrue(a == 0.0F && Math.abs(b - 30.0F) < 1.0E-3, "half a vanilla beat is half the cycle: " + a + " " + b);
        helper.assertTrue(WingCycle.phase(0.0F, 100.0F, 1.0F) < WingCycle.LENGTH, "however long it flies");
        helper.succeed();
    }

    // --- the dragon in the real End ---

    private static final java.util.concurrent.atomic.AtomicInteger SLOTS = new java.util.concurrent.atomic.AtomicInteger();

    private interface EndTest {
        void run(ServerLevel end, EnderDragon dragon, Vec3 origin);
    }

    /** A vanilla Ender Dragon of the fight, facing +z, hanging still at y 100 over the stretch's middle. */
    private static EnderDragon dragon(ServerLevel end, Vec3 origin, boolean inTheFight) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(end);
        dragon.setDragonFight(inTheFight ? end.getDragonFight() : null); // a dragon that is not part of a fight is never made the Aeon Dragon
        dragon.setFightOrigin(BlockPos.containing(origin));
        dragon.moveTo(origin.x, 100.0, origin.z, 180.0F, 0.0F);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        end.addFreshEntity(dragon);
        return dragon;
    }

    private static Vec3 stretch() {
        return new Vec3(8.0 + SLOTS.getAndIncrement() * 64.0, 64.0, 8.0);
    }

    private static void forceAround(ServerLevel end, Vec3 origin, boolean force) {
        int cx = (int) Math.floor(origin.x) >> 4;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = -4; dz <= 7; dz++) {
                end.setChunkForced(cx + dx, dz, force);
            }
        }
    }

    /** A test with a dragon in the End that has been made the Aeon Dragon. Runs once the chunks have loaded. */
    private static void inTheEnd(GameTestHelper helper, boolean aeon, EndTest test) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null && end.getDragonFight() != null, "the End has a dragon fight");
        Vec3 origin = stretch();
        forceAround(end, origin, true);
        EnderDragon dragon = dragon(end, origin, aeon);
        helper.runAfterDelay(160, () -> {
            try {
                helper.assertTrue(end.hasChunk((int) Math.floor(origin.x) >> 4, 0), "the chunk of the fight is loaded");
                dragon.tickCount = 40;
                if (aeon) {
                    AeonBinding.tick(end, dragon);
                    helper.assertTrue(AeonBinding.isBound(dragon), "the dragon is the Aeon Dragon");
                }
                dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
                test.run(end, dragon, origin);
                helper.succeed();
            } finally {
                AeonLaser.overridePlayers(null);
                forceAround(end, origin, false);
                dragon.discard();
            }
        });
    }

    private static ServerPlayer player(ServerLevel end, String name) {
        ServerPlayer p = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), name));
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theDragonOfTheFightBecomesTheAeonDragonAndFliesAsBefore(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            helper.assertTrue(AeonBinding.looksAeon(dragon), "it carries the Aeon name that the client draws it by");
            helper.assertTrue(!dragon.isInvisible() && !dragon.isSilent(), "and is neither invisible nor silent");
            helper.assertTrue(dragon.getMaxHealth() == (float) (double) LegendsConfig.AEON_HEALTH.get(), "its health is the Aeon's: " + dragon.getMaxHealth());
            helper.assertTrue(dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOVERING, "its phases are not touched");
            helper.assertTrue(Math.abs(dragon.getY() - 100.0) < 8.0, "nor is where it is: " + dragon.getY());
            EnderDragon plain = EntityType.ENDER_DRAGON.create(end);
            helper.assertTrue(!AeonBinding.looksAeon(plain), "a dragon without the name is no Aeon Dragon");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theFireballOfTheStrafingRunBecomesTheLaser(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            DragonFireball ball = new DragonFireball(end, dragon, new Vec3(0.0, 0.0, 1.0));
            ball.moveTo(AeonLaser.mouth(dragon));
            helper.assertTrue(!end.addFreshEntity(ball), "the fireball never enters the world");
            helper.assertTrue(AeonLaser.isActive(dragon) && AeonLaser.state(dragon) == AeonLaser.CHARGE, "the laser charges instead");
            double ahead = AeonLaser.mouth(dragon).subtract(dragon.position()).dot(AeonLaser.heading(dragon));
            helper.assertTrue(ahead > 3.0, "at the mouth, on the side the vanilla head hangs: " + ahead);
            // a second fireball while it charges does not restart it
            DragonFireball again = new DragonFireball(end, dragon, new Vec3(0.0, 0.0, 1.0));
            end.addFreshEntity(again);
            helper.assertTrue(AeonLaser.state(dragon) == AeonLaser.CHARGE, "it is still charging");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theAeonDragonFliesAttackRunsAtAPlayerInRhythm(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            ServerPlayer player = player(end, "run_target");
            player.moveTo(origin.x, origin.y, origin.z + 30.0);
            AeonLaser.overridePlayers(() -> List.of(player));
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            dragon.tickCount = 7;
            AeonBinding.tick(end, dragon);
            helper.assertTrue(dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOLDING_PATTERN, "not between two beats");
            dragon.tickCount = LegendsConfig.AEON_STRAFE_INTERVAL.get();
            AeonBinding.tick(end, dragon);
            helper.assertTrue(dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.STRAFE_PLAYER, "on the beat it attacks");
            // a creative player is not hunted
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            player.setGameMode(GameType.CREATIVE);
            AeonBinding.tick(end, dragon);
            helper.assertTrue(dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOLDING_PATTERN, "creative players are left alone");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theBreathOfThePerchedDragonBecomesTheLaser(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_FLAMING);
            AreaEffectCloud cloud = new AreaEffectCloud(end, dragon.getX(), dragon.getY(), dragon.getZ());
            cloud.setOwner(dragon);
            helper.assertTrue(!end.addFreshEntity(cloud), "the breath cloud never enters the world");
            helper.assertTrue(AeonLaser.isActive(dragon), "the laser fires instead");
            // a cloud that is none of the dragon's breath is left alone
            AreaEffectCloud other = new AreaEffectCloud(end, dragon.getX(), dragon.getY(), dragon.getZ());
            helper.assertTrue(end.addFreshEntity(other), "other clouds are not touched");
            other.discard();
            dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void aDragonThatIsNotTheAeonKeepsItsFire(GameTestHelper helper) {
        inTheEnd(helper, false, (end, dragon, origin) -> {
            DragonFireball ball = new DragonFireball(end, dragon, new Vec3(0.0, 0.0, 1.0));
            ball.moveTo(dragon.position());
            helper.assertTrue(end.addFreshEntity(ball), "the fireball of a vanilla dragon flies");
            helper.assertTrue(!AeonLaser.isActive(dragon), "and there is no laser");
            ball.discard();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void withTheAeonContentOffTheFireballFliesAgain(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            LegendsConfig.AEON_ENABLED.set(false);
            try {
                DragonFireball ball = new DragonFireball(end, dragon, new Vec3(0.0, 0.0, 1.0));
                ball.moveTo(dragon.position());
                helper.assertTrue(end.addFreshEntity(ball), "the fireball flies");
                helper.assertTrue(!AeonLaser.isActive(dragon), "no laser");
                ball.discard();
                AeonBinding.tick(end, dragon);
                helper.assertTrue(!AeonBinding.isBound(dragon) && !AeonBinding.looksAeon(dragon) && dragon.getMaxHealth() <= 200.0F,
                        "and the dragon is the vanilla dragon again, in name and health");
            } finally {
                LegendsConfig.AEON_ENABLED.set(true);
            }
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theLaserChargesFiresAndHurtsWhatStandsInIt(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            Vec3 at = AeonLaser.mouth(dragon).add(0.0, 0.0, 50.0);
            net.minecraft.world.entity.monster.Zombie zombie = new net.minecraft.world.entity.monster.Zombie(end);
            zombie.moveTo(at.x, at.y, at.z);
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            end.addFreshEntity(zombie);
            ServerPlayer player = player(end, "laser_target");
            player.moveTo(at.x, at.y, at.z + 10.0);
            AeonLaser.overridePlayers(() -> List.of(player));
            AeonLaser.start(dragon, new Vec3(0.0, 0.0, 1.0));
            helper.assertTrue(AeonLaser.state(dragon) == AeonLaser.CHARGE, "it starts by charging");
            float health = zombie.getHealth();
            boolean fired = false;
            for (int t = 0; t < AeonLaser.CHARGE_TICKS + AeonLaser.FIRE_TICKS + 5; t++) {
                AeonLaser.tick(end, dragon);
                fired |= AeonLaser.state(dragon) == AeonLaser.FIRE;
            }
            helper.assertTrue(fired, "then fires");
            helper.assertTrue(zombie.getHealth() < health, "and the beam hurts what lies in it: " + zombie.getHealth());
            helper.assertTrue(!AeonLaser.isActive(dragon), "afterwards it is over");
            zombie.discard();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theLaserStopsWhenTheDragonDies(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            ServerPlayer player = player(end, "dying_target");
            player.moveTo(dragon.getX(), dragon.getY(), dragon.getZ() + 40.0);
            AeonLaser.overridePlayers(() -> List.of(player));
            AeonLaser.start(dragon, Vec3.ZERO);
            AeonLaser.tick(end, dragon);
            helper.assertTrue(AeonLaser.isActive(dragon), "it runs");
            dragon.getPhaseManager().setPhase(EnderDragonPhase.DYING);
            AeonLaser.tick(end, dragon);
            helper.assertTrue(!AeonLaser.isActive(dragon), "and stops with the death of the dragon");
        });
    }

    /** Fires one laser at a zombie that walks sideways with the player (or stands still). Returns how many hits it took. */
    private static int laserHits(ServerLevel end, EnderDragon dragon, double sidewaysPerTick) {
        Vec3 at = AeonLaser.mouth(dragon).add(0.0, 0.0, 85.0);
        net.minecraft.world.entity.monster.Zombie zombie = new net.minecraft.world.entity.monster.Zombie(end);
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000.0);
        zombie.setHealth(1000.0F);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.moveTo(at.x, at.y, at.z);
        end.addFreshEntity(zombie);
        ServerPlayer player = player(end, "laser_runner");
        AeonLaser.overridePlayers(() -> List.of(player));
        player.moveTo(at.x, at.y, at.z);
        AeonLaser.start(dragon, new Vec3(0.0, 0.0, 1.0));
        float damage = 0.0F;
        for (int t = 0; t < AeonLaser.CHARGE_TICKS + AeonLaser.FIRE_TICKS; t++) {
            double x = at.x + sidewaysPerTick * t;
            player.moveTo(x, at.y, at.z);
            zombie.moveTo(x, at.y, at.z);
            zombie.invulnerableTime = 0;
            float before = zombie.getHealth();
            AeonLaser.tick(end, dragon);
            damage += before - zombie.getHealth();
        }
        zombie.discard();
        return Math.round(damage / LegendsConfig.AEON_LASER_DAMAGE.get().floatValue());
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void aRunningPlayerOutrunsTheLaserButAStandingOneDoesNot(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            int standing = laserHits(end, dragon, 0.0);
            int running = laserHits(end, dragon, 0.28);
            helper.assertTrue(standing >= 3, "a player who stands still is burnt again and again: " + standing);
            helper.assertTrue(running <= 1, "a sprinter takes at most one hit: " + running);
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theLaserBurnsEndStoneButNotObsidian(GameTestHelper helper) {
        inTheEnd(helper, true, (end, dragon, origin) -> {
            Vec3 mouth = AeonLaser.mouth(dragon);
            int x0 = (int) Math.floor(mouth.x);
            int y0 = (int) Math.floor(mouth.y);
            int z0 = (int) Math.floor(mouth.z) + 12;
            for (int x = x0 - 2; x <= x0 + 2; x++) {
                for (int y = y0 - 2; y <= y0 + 2; y++) {
                    end.setBlock(new BlockPos(x, y, z0), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), 2);
                    end.setBlock(new BlockPos(x, y, z0 + 1), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 2);
                }
            }
            ServerPlayer player = player(end, "crater_target");
            player.moveTo(mouth.x, mouth.y, z0 + 4.0);
            AeonLaser.overridePlayers(() -> List.of(player));
            AeonLaser.start(dragon, new Vec3(0.0, 0.0, 1.0));
            for (int t = 0; t < AeonLaser.CHARGE_TICKS + AeonLaser.FIRE_TICKS; t++) {
                AeonLaser.tick(end, dragon);
            }
            helper.assertTrue(end.getBlockState(new BlockPos(x0, y0, z0)).isAir(), "end stone burns away where the beam lands");
            helper.assertTrue(end.getBlockState(new BlockPos(x0, y0, z0 + 1)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "obsidian does not");
            helper.assertTrue(AeonLaser.burns(net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState())
                    && !AeonLaser.burns(net.minecraft.world.level.block.Blocks.BEDROCK.defaultBlockState())
                    && !AeonLaser.burns(net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME.defaultBlockState()), "the portal and bedrock are safe");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void anOldInvisibleShadowShowsAndSoundsAgain(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        Vec3 origin = stretch();
        forceAround(end, origin, true);
        EnderDragon dragon = dragon(end, origin, true);
        helper.runAfterDelay(160, () -> {
            try {
                // what a world of an older version holds: an invisible, silent dragon that points at a separate Aeon entity
                dragon.setInvisible(true);
                dragon.setSilent(true);
                dragon.getPersistentData().putUUID("iaf_legends_aeon", UUID.randomUUID());
                AeonBinding.tick(end, dragon);
                helper.assertTrue(!dragon.isInvisible() && !dragon.isSilent(), "it is drawn and heard again");
                helper.assertTrue(!dragon.getPersistentData().hasUUID("iaf_legends_aeon") && AeonBinding.isBound(dragon), "and it is the Aeon Dragon itself now");
                helper.succeed();
            } finally {
                forceAround(end, origin, false);
                dragon.discard();
            }
        });
    }
}
