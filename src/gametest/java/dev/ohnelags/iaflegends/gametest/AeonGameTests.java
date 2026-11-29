package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.aeon.AeonBinding;
import dev.ohnelags.iaflegends.aeon.AeonBrain;
import dev.ohnelags.iaflegends.aeon.AeonGeometry;
import dev.ohnelags.iaflegends.aeon.Singularity;
import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The Aeon Dragon: pure decisions, the singularity, and the binding to the vanilla dragon in the real End. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class AeonGameTests {
    private AeonGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    // --- pure decisions ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theDragonKeepsItsDistanceAndStaysHigh(GameTestHelper helper) {
        Vec3 centre = new Vec3(0, 64, 0);
        Vec3 target = new Vec3(30, 70, 0);
        Vec3 point = AeonBrain.hoverPoint(new Vec3(0, 120, 0), target, centre);
        double flat = Math.hypot(point.x - target.x, point.z - target.z);
        helper.assertTrue(Math.abs(flat - AeonBrain.KEEP_AWAY) < 1.0 || Math.hypot(point.x, point.z) <= AeonBrain.LEASH + 0.01,
                "it hovers a long way from the player: " + flat);
        helper.assertTrue(point.y >= AeonBrain.MIN_HEIGHT && point.y <= AeonBrain.MAX_HEIGHT, "and high: " + point.y);
        helper.assertTrue(AeonBrain.hoverPoint(new Vec3(0, 90, 0), new Vec3(30, 250, 0), centre).y <= AeonBrain.MAX_HEIGHT, "it keeps below its ceiling even when the player flies far above");
        helper.assertTrue(AeonBrain.patrol(centre, 0).y <= AeonBrain.MAX_HEIGHT && AeonBrain.patrol(centre, 600).y >= AeonBrain.MIN_HEIGHT, "its rounds stay inside the band");
        Vec3 far = AeonBrain.hoverPoint(new Vec3(500, 120, 0), new Vec3(520, 70, 0), centre);
        helper.assertTrue(Math.hypot(far.x, far.z) <= AeonBrain.LEASH + 0.01, "it never strays from the island");
        helper.assertTrue(AeonBrain.hoverPoint(new Vec3(5, 120, 5), new Vec3(5, 70, 5), centre) != null, "even straight above the player");
        Vec3 blink = AeonBrain.blinkPoint(new Vec3(0, 120, 0), new Vec3(-20, 120, 0), centre);
        helper.assertTrue(blink.x > 20 && blink.x <= AeonBrain.LEASH, "a blink goes away from the threat: " + blink);
        helper.assertTrue(!AeonBrain.isAerialThreat(player(helper, "walker")), "a player on foot is no aerial threat");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void thePartsLieAroundTheBodyAndFollowTheYaw(GameTestHelper helper) {
        Vec3 body = new Vec3(0, 100, 0);
        Vec3 head = AeonGeometry.partCentre(AeonGeometry.HEAD, body, 0.0F, 0);
        Vec3 tail = AeonGeometry.partCentre(AeonGeometry.TAIL_3, body, 0.0F, 0);
        helper.assertTrue(head.z > body.z + 8 && tail.z < body.z - 8, "the head leads, the tail trails (yaw 0 faces south)");
        Vec3 turned = AeonGeometry.partCentre(AeonGeometry.HEAD, body, 90.0F, 0);
        helper.assertTrue(turned.x < body.x - 8, "yaw 90 faces west");
        helper.assertTrue(AeonGeometry.partCentre(AeonGeometry.WING_LEFT, body, 0.0F, 7).equals(AeonGeometry.partCentre(AeonGeometry.WING_LEFT, body, 0.0F, 7)),
                "the same inputs give the same part");
        helper.succeed();
    }

    // --- the singularity ---

    private static final Vec3 CORE = new Vec3(0, 100, 0);
    private static final Vec3 HOLD = new Vec3(0, 110, 12);

    private static List<Singularity.Target> one(UUID id, Vec3 pos) {
        return List.of(new Singularity.Target(id, pos));
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theSingularityIsCalledOffWhenNobodyIsInSight(GameTestHelper helper) {
        Singularity s = new Singularity();
        UUID id = UUID.randomUUID();
        boolean calledOff = false;
        for (int t = 0; t < 400 && !s.finished(); t++) {
            var out = s.tick(true, CORE, HOLD, one(id, new Vec3(0, 60, 20)), (a, b) -> false);
            calledOff |= out.callOff();
        }
        helper.assertTrue(s.finished() && calledOff && s.caught() == 0, "behind cover the attack is called off after a few seconds");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theSingularityLiftsAndDropsWhoIsInSight(GameTestHelper helper) {
        Singularity s = new Singularity();
        UUID id = UUID.randomUUID();
        Vec3 start = new Vec3(0, 60, 20);
        Vec3 last = start;
        boolean dropped = false;
        int ticks = 0;
        while (!s.finished() && ticks++ < 1000) {
            var out = s.tick(true, CORE, HOLD, one(id, last), (a, b) -> true);
            if (out.pull().containsKey(id)) {
                last = out.pull().get(id);
            }
            dropped |= out.dropped().contains(id);
        }
        helper.assertTrue(dropped, "the caught player is dropped at the end");
        helper.assertTrue(last.distanceTo(HOLD) < 1.0, "after being pulled up in front of the mouth: " + last);
        helper.assertTrue(ticks >= Singularity.LIFT_TICKS + Singularity.HOLD_TICKS, "slowly, over about ten seconds: " + ticks);
        helper.assertTrue(s.hasCaught(id), "and the machine remembers who was caught");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void coverFreesAPlayerMidLift(GameTestHelper helper) {
        Singularity s = new Singularity();
        UUID id = UUID.randomUUID();
        Vec3 pos = new Vec3(0, 60, 20);
        boolean[] cover = {false};
        boolean released = false;
        boolean dropped = false;
        for (int t = 0; t < 500 && !s.finished(); t++) {
            cover[0] = t > Singularity.SCAN_TICKS + 40;
            var out = s.tick(true, CORE, HOLD, one(id, pos), (a, b) -> !cover[0] || a.equals(CORE));
            released |= out.released().contains(id);
            dropped |= out.dropped().contains(id);
        }
        helper.assertTrue(released && !dropped, "a player who gets behind a pillar is let go, not dropped from the top");
        helper.assertTrue(s.finished(), "and the attack ends");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theSingularityGivesUpWhenTheDragonNeverArrives(GameTestHelper helper) {
        Singularity s = new Singularity();
        boolean calledOff = false;
        for (int t = 0; t < Singularity.APPROACH_TIMEOUT + 5; t++) {
            calledOff |= s.tick(false, CORE, HOLD, new ArrayList<>(), (a, b) -> true).callOff();
        }
        helper.assertTrue(s.finished() && calledOff, "no endless approach");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theLaserTurnsOnlyAsFastAsItMay(GameTestHelper helper) {
        Vec3 from = new Vec3(1, 0, 0);
        Vec3 to = new Vec3(0, 0, 1);
        Vec3 turned = AeonDragon.turnVector(from, to, AeonDragon.LASER_TURN);
        double angle = Math.toDegrees(Math.acos(from.dot(turned)));
        helper.assertTrue(Math.abs(angle - AeonDragon.LASER_TURN) < 0.01, "it turns by the limit: " + angle);
        helper.assertTrue(AeonDragon.turnVector(from, from, 5.0F).distanceTo(from) < 1.0E-6, "and stays when aimed");
        helper.assertTrue(Math.abs(AeonDragon.distanceToSegment(new Vec3(5, 3, 0), new Vec3(0, 0, 0), new Vec3(10, 0, 0)) - 3.0) < 1.0E-6,
                "the beam hurts what lies within its width of the line");
        helper.succeed();
    }

    // --- the binding in the real End ---
    // Tests run side by side, so every End test gets a stretch of the End of its own: 64 blocks east of the one before.

    private static final java.util.concurrent.atomic.AtomicInteger SLOTS = new java.util.concurrent.atomic.AtomicInteger();

    /** A test in the End. {@code origin} is the middle of the stretch of the End that belongs to it. */
    private interface EndTest {
        void run(ServerLevel end, AeonDragon aeon, Vec3 origin);
    }

    private static EnderDragon shadow(ServerLevel end, Vec3 origin) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(end);
        dragon.setDragonFight(end.getDragonFight());
        dragon.setFightOrigin(BlockPos.containing(origin));
        dragon.moveTo(origin.x, 128.0, origin.z, 0.0F, 0.0F);
        end.addFreshEntity(dragon);
        return dragon;
    }

    private static void setCrystals(EndDragonFight fight, int count) {
        try {
            var field = EndDragonFight.class.getDeclaredField("crystalsAlive");
            field.setAccessible(true);
            field.setInt(fight, count);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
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

    /** A bound shadow and Aeon Dragon in the End, hanging at {@code at} (relative to the stretch). Runs once the chunks have loaded. */
    private static void inTheEnd(GameTestHelper helper, Vec3 at, EndTest test) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        Vec3 origin = stretch();
        forceAround(end, origin, true);
        EnderDragon shadow = shadow(end, origin);
        helper.runAfterDelay(160, () -> {
            try {
                shadow.tickCount = 40;
                AeonBinding.tick(end, shadow);
                AeonDragon aeon = (AeonDragon) end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY));
                helper.assertTrue(aeon != null, "bound");
                aeon.setPos(origin.add(at.x, at.y - 64.0, at.z));
                aeon.setCooldowns(100000, 100000, 100000);
                test.run(end, aeon, new Vec3(origin.x, 0.0, origin.z));
                helper.succeed();
            } finally {
                forceAround(end, origin, false);
                shadow.discard();
                if (shadow.getPersistentData().hasUUID(AeonBinding.AEON_KEY) && end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY)) != null) {
                    end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY)).discard();
                }
            }
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theAeonDragonTakesOverTheFightOfTheEnderDragon(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null && end.getDragonFight() != null, "the End has a dragon fight");
        Vec3 origin = stretch();
        forceAround(end, origin, true);
        EnderDragon shadow = shadow(end, origin);
        helper.runAfterDelay(160, () -> {
            try {
                helper.assertTrue(end.hasChunk((int) Math.floor(origin.x) >> 4, 0), "the chunk of the fight is loaded");
                shadow.tickCount = 40;
                AeonBinding.tick(end, shadow);
                helper.assertTrue(AeonBinding.isBound(shadow), "the shadow is bound to an Aeon Dragon");
                AeonDragon aeon = (AeonDragon) end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY));
                helper.assertTrue(aeon != null && shadow.getUUID().equals(aeon.shadowId()), "and the Aeon Dragon knows its shadow");
                helper.assertTrue(shadow.isInvisible() && shadow.isSilent(), "the shadow is invisible and silent");
                helper.assertTrue(shadow.getMaxHealth() == (float) (double) LegendsConfig.AEON_HEALTH.get(), "its health is the Aeon's: " + shadow.getMaxHealth());
                helper.assertTrue(shadow.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.HOVERING, "it hovers");
                helper.assertTrue(Math.abs(shadow.getY() - (aeon.getY() + AeonGeometry.bodyOffset())) < 1.0E-6, "at the Aeon's body");
                // a hit on any part of the Aeon is a hit on the shadow
                ServerPlayer attacker = player(helper, "aeon_attacker");
                float before = shadow.getHealth();
                helper.assertTrue(aeon.part(AeonGeometry.HEAD).hurt(end.damageSources().playerAttack(attacker), 20.0F), "the head can be hit");
                float lost = before - shadow.getHealth();
                helper.assertTrue(lost > 19.0F, "and the shadow takes the damage: " + lost);
                // crystals wrap the dragon in time
                setCrystals(end.getDragonFight(), 3);
                shadow.invulnerableTime = 0;
                shadow.hurtTime = 0;
                float shielded = shadow.getHealth();
                aeon.part(AeonGeometry.HEAD).hurt(end.damageSources().playerAttack(attacker), 20.0F);
                float absorbed = shielded - shadow.getHealth();
                helper.assertTrue(absorbed > 0.0F && absorbed < 3.0F, "while a crystal stands it takes a tenth: " + absorbed);
                setCrystals(end.getDragonFight(), 0);
                // the shadow falls: the Aeon goes with it
                shadow.remove(Entity.RemovalReason.KILLED);
                helper.assertTrue(aeon.isRemoved(), "when the fight's dragon is killed, the Aeon Dragon is gone");
                helper.succeed();
            } finally {
                forceAround(end, origin, false);
                shadow.discard();
            }
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theLaserChargesFiresAndHurtsWhatStandsInIt(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, 0), (end, aeon, origin) -> {
            net.minecraft.world.entity.monster.Zombie zombie = new net.minecraft.world.entity.monster.Zombie(end);
            zombie.moveTo(origin.x, 100.0, origin.z + 60.0);
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            end.addFreshEntity(zombie);
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "laser_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(origin.x, 100.0, origin.z + 60.0);
            aeon.overridePlayers(() -> List.of(player));
            aeon.setYRot(0.0F);
            aeon.startLaser(zombie);
            helper.assertTrue(aeon.state() == AeonDragon.State.LASER_CHARGE, "it starts by charging");
            float health = zombie.getHealth();
            boolean fired = false;
            for (int t = 0; t < AeonDragon.LASER_CHARGE_TICKS + AeonDragon.LASER_FIRE_TICKS + 5; t++) {
                aeon.tickCount++;
                aeon.tick();
                fired |= aeon.state() == AeonDragon.State.LASER_FIRE;
            }
            helper.assertTrue(fired, "then fires");
            helper.assertTrue(zombie.getHealth() < health, "and the beam hurts what lies in it: " + zombie.getHealth() + " state=" + aeon.state() + " aeon=" + aeon.position() + " mouth=" + aeon.mouth() + " beamEnd=" + aeon.beamEnd() + " zombie=" + zombie.position() + " zombieInLevel=" + (end.getEntity(zombie.getUUID()) != null) + " shadow=" + aeon.shadow());
            helper.assertTrue(aeon.state() == AeonDragon.State.IDLE && aeon.laserCooldown() > 0, "afterwards it rests");
            zombie.discard();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theDragonHoversAwayFromThePlayerAndBlinks(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, 0), (end, aeon, origin) -> {
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "hover_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(origin.x + 10.0, 70.0, origin.z);
            aeon.overridePlayers(() -> List.of(player));
            for (int t = 0; t < 400; t++) {
                aeon.tickCount++;
                aeon.tick();
            }
            double flat = Math.hypot(aeon.getX() - player.getX(), aeon.getZ() - player.getZ());
            helper.assertTrue(flat > 40.0, "it moves away until it keeps its distance: " + flat);
            helper.assertTrue(aeon.getY() >= AeonBrain.MIN_HEIGHT - 1.0, "and stays high: " + aeon.getY());
            int blinks = aeon.blinks();
            Vec3 goal = new Vec3(origin.x + 40, 110, origin.z + 40);
            aeon.blink(goal);
            helper.assertTrue(aeon.blinks() == blinks + 1 && aeon.position().distanceTo(goal) < 1.0, "a blink jumps and is counted");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theDragonKeepsMovingWhenNobodyIsNear(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 120, 0), (end, aeon, origin) -> {
            aeon.overridePlayers(List::of);
            Vec3 start = aeon.position();
            double farthest = 0.0;
            Vec3 last = start;
            double travelled = 0.0;
            for (int t = 0; t < 600; t++) {
                aeon.tickCount++;
                aeon.tick();
                travelled += aeon.position().distanceTo(last);
                last = aeon.position();
                farthest = Math.max(farthest, aeon.position().distanceTo(start));
            }
            helper.assertTrue(travelled > 100.0, "it patrols instead of hanging still: " + travelled);
            helper.assertTrue(Math.hypot(aeon.getX() - origin.x, aeon.getZ() - origin.z) < AeonBrain.LEASH, "and stays over the island");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theDragonCirclesItsPreyAtADistance(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 120, 0), (end, aeon, origin) -> {
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "circled"));
            player.setGameMode(GameType.CREATIVE); // creative players are watched too
            player.moveTo(origin.x, 70.0, origin.z);
            aeon.overridePlayers(() -> List.of(player));
            double bearingBefore = 0.0;
            double turned = 0.0;
            for (int t = 0; t < 900; t++) {
                aeon.tickCount++;
                aeon.tick();
                double bearing = Math.atan2(aeon.getZ() - player.getZ(), aeon.getX() - player.getX());
                if (t > 300) {
                    turned += Math.abs(Math.atan2(Math.sin(bearing - bearingBefore), Math.cos(bearing - bearingBefore)));
                }
                bearingBefore = bearing;
            }
            helper.assertTrue(turned > 1.0, "it flies around the player, not just away from them: " + turned);
            helper.assertTrue(Math.hypot(aeon.getX() - player.getX(), aeon.getZ() - player.getZ()) > 30.0, "at a distance");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theSingularityDrawsUpWhoIsInSightAndEnds(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 120, 0), (end, aeon, origin) -> {
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "singularity_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(origin.x + 5.0, 90.0, origin.z + 5.0);
            aeon.overridePlayers(() -> List.of(player));
            aeon.startSingularity(new Vec3(origin.x, 64, origin.z));
            helper.assertTrue(aeon.state() == AeonDragon.State.SINGULARITY, "it starts");
            boolean pulledUp = false;
            for (int t = 0; t < 1000 && aeon.singularity() != null; t++) {
                aeon.tickCount++;
                aeon.tick();
                if (aeon.singularity() != null && aeon.singularity().hasCaught(player.getUUID()) && player.getDeltaMovement().y > 0.1) {
                    pulledUp = true;
                }
                player.setDeltaMovement(Vec3.ZERO);
            }
            helper.assertTrue(pulledUp, "a player in the open is drawn up");
            helper.assertTrue(aeon.singularity() == null && aeon.state() == AeonDragon.State.IDLE, "and the attack ends");
        });
    }

    /** Fires one laser at a zombie that walks sideways with the player (or stands still). Returns how many hits it took. */
    private static int laserHits(ServerLevel end, AeonDragon aeon, Vec3 origin, double sidewaysPerTick) {
        net.minecraft.world.entity.monster.Zombie zombie = new net.minecraft.world.entity.monster.Zombie(end);
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000.0);
        zombie.setHealth(1000.0F);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.moveTo(origin.x, 100.0, origin.z + 91.0);
        end.addFreshEntity(zombie);
        ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "laser_runner"));
        player.setGameMode(GameType.SURVIVAL);
        aeon.overridePlayers(() -> List.of(player));
        aeon.setYRot(0.0F);
        aeon.setPos(origin.x, 100, origin.z);
        player.moveTo(origin.x, 100.0, origin.z + 91.0);
        aeon.startLaser(player);
        float damage = 0.0F;
        for (int t = 0; t < AeonDragon.LASER_CHARGE_TICKS + AeonDragon.LASER_FIRE_TICKS; t++) {
            double x = origin.x + sidewaysPerTick * t;
            player.moveTo(x, 100.0, origin.z + 91.0);
            zombie.moveTo(x, 100.0, origin.z + 91.0);
            zombie.invulnerableTime = 0;
            float before = zombie.getHealth();
            aeon.tickCount++;
            aeon.tick();
            damage += before - zombie.getHealth();
        }
        zombie.discard();
        return Math.round(damage / LegendsConfig.AEON_LASER_DAMAGE.get().floatValue());
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void aRunningPlayerOutrunsTheLaserButAStandingOneDoesNot(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, 0), (end, aeon, origin) -> {
            int standing = laserHits(end, aeon, origin, 0.0);
            aeon.setCooldowns(0, 100000, 100000);
            int running = laserHits(end, aeon, origin, 0.28);
            helper.assertTrue(standing >= 3, "a player who stands still is burnt again and again: " + standing);
            helper.assertTrue(running <= 1, "a sprinter takes at most one hit: " + running);
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theLaserBurnsEndStoneButNotObsidian(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, -60), (end, aeon, origin) -> {
            int x0 = (int) origin.x;
            for (int x = x0 - 2; x <= x0 + 2; x++) {
                for (int y = 98; y <= 102; y++) {
                    end.setBlock(new BlockPos(x, y, 8), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), 2);
                    end.setBlock(new BlockPos(x, y, 9), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 2);
                }
            }
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "crater_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(origin.x, 100.0, 12.0);
            aeon.overridePlayers(() -> List.of(player));
            aeon.setYRot(0.0F);
            aeon.startLaser(player);
            for (int t = 0; t < AeonDragon.LASER_CHARGE_TICKS + AeonDragon.LASER_FIRE_TICKS; t++) {
                aeon.tickCount++;
                aeon.tick();
            }
            helper.assertTrue(end.getBlockState(new BlockPos(x0, 100, 8)).isAir(), "end stone burns away where the beam lands");
            helper.assertTrue(end.getBlockState(new BlockPos(x0, 100, 9)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "obsidian does not");
            helper.assertTrue(AeonDragon.burns(net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState())
                    && !AeonDragon.burns(net.minecraft.world.level.block.Blocks.BEDROCK.defaultBlockState())
                    && !AeonDragon.burns(net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME.defaultBlockState()), "the portal and bedrock are safe");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void aSecondAeonForTheSameShadowGivesWay(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, 0), (end, aeon, origin) -> {
            AeonDragon duplicate = dev.ohnelags.iaflegends.registry.LegendsEntities.AEON_DRAGON.get().create(end);
            duplicate.moveTo(origin.x, 100.0, origin.z);
            duplicate.bind(aeon.shadow());
            end.addFreshEntity(duplicate);
            duplicate.tick();
            helper.assertTrue(duplicate.isRemoved() && !aeon.isRemoved(), "the one the shadow is bound to stays, the other goes");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void switchedOffTheShadowIsAVanillaDragonAgain(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        Vec3 origin = stretch();
        forceAround(end, origin, true);
        EnderDragon shadow = shadow(end, origin);
        helper.runAfterDelay(160, () -> {
            try {
                shadow.tickCount = 40;
                AeonBinding.tick(end, shadow);
                helper.assertTrue(shadow.isInvisible() && shadow.isSilent(), "taken over");
                LegendsConfig.AEON_ENABLED.set(false);
                try {
                    AeonBinding.tick(end, shadow);
                } finally {
                    LegendsConfig.AEON_ENABLED.set(true);
                }
                helper.assertTrue(!shadow.isInvisible() && !shadow.isSilent() && shadow.getMaxHealth() <= 200.0F, "with the Aeon content off it shows, sounds and has its own health again");
                helper.assertTrue(!AeonBinding.isBound(shadow), "and is no longer bound");
                helper.succeed();
            } finally {
                forceAround(end, origin, false);
                shadow.discard();
            }
        });
    }
}
