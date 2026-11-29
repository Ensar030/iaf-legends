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
        helper.assertTrue(head.z > body.z + 20 && tail.z < body.z - 20, "the head leads, the tail trails (yaw 0 faces south)");
        Vec3 turned = AeonGeometry.partCentre(AeonGeometry.HEAD, body, 90.0F, 0);
        helper.assertTrue(turned.x < body.x - 20, "yaw 90 faces west");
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

    private static EnderDragon shadow(ServerLevel end) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(end);
        dragon.setDragonFight(end.getDragonFight());
        dragon.setFightOrigin(BlockPos.ZERO);
        dragon.moveTo(0.0, 128.0, 0.0, 0.0F, 0.0F);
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

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void theAeonDragonTakesOverTheFightOfTheEnderDragon(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null && end.getDragonFight() != null, "the End has a dragon fight");
        end.setChunkForced(0, 0, true);
        EnderDragon shadow = shadow(end);
        helper.runAfterDelay(80, () -> {
            try {
                helper.assertTrue(end.hasChunk(0, 0), "the chunk of the fight is loaded");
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
                end.setChunkForced(0, 0, false);
                shadow.discard();
            }
        });
    }

    /** A bound shadow and Aeon Dragon in the End, hanging at {@code at}. Runs the test after the chunk has loaded. */
    private static void inTheEnd(GameTestHelper helper, Vec3 at, java.util.function.BiConsumer<ServerLevel, AeonDragon> test) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        end.setChunkForced(0, 0, true);
        EnderDragon shadow = shadow(end);
        helper.runAfterDelay(80, () -> {
            try {
                shadow.tickCount = 40;
                AeonBinding.tick(end, shadow);
                AeonDragon aeon = (AeonDragon) end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY));
                helper.assertTrue(aeon != null, "bound");
                aeon.setPos(at);
                aeon.setCooldowns(100000, 100000, 100000);
                test.accept(end, aeon);
                helper.succeed();
            } finally {
                end.setChunkForced(0, 0, false);
                shadow.discard();
                if (shadow.getPersistentData().hasUUID(AeonBinding.AEON_KEY) && end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY)) != null) {
                    end.getEntity(shadow.getPersistentData().getUUID(AeonBinding.AEON_KEY)).discard();
                }
            }
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void theLaserChargesFiresAndHurtsWhatStandsInIt(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, 0), (end, aeon) -> {
            net.minecraft.world.entity.monster.Zombie zombie = new net.minecraft.world.entity.monster.Zombie(end);
            zombie.moveTo(0.0, 100.0, 60.0);
            zombie.setNoAi(true);
            zombie.setNoGravity(true);
            end.addFreshEntity(zombie);
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "laser_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(0.0, 100.0, 60.0);
            aeon.overridePlayers(() -> List.of(player));
            aeon.setYRot(0.0F);
            aeon.startLaser(zombie);
            helper.assertTrue(aeon.state() == AeonDragon.State.LASER_CHARGE, "it starts by charging");
            float health = zombie.getHealth();
            boolean fired = false;
            for (int t = 0; t < AeonDragon.LASER_CHARGE_TICKS + AeonDragon.LASER_FIRE_TICKS + 5; t++) {
                aeon.tick();
                fired |= aeon.state() == AeonDragon.State.LASER_FIRE;
            }
            helper.assertTrue(fired, "then fires");
            helper.assertTrue(zombie.getHealth() < health, "and the beam hurts what lies in it: " + zombie.getHealth());
            helper.assertTrue(aeon.state() == AeonDragon.State.IDLE && aeon.laserCooldown() > 0, "afterwards it rests");
            zombie.discard();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void theDragonHoversAwayFromThePlayerAndBlinks(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 100, 0), (end, aeon) -> {
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "hover_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(10.0, 70.0, 0.0);
            aeon.overridePlayers(() -> List.of(player));
            for (int t = 0; t < 400; t++) {
                aeon.tick();
            }
            double flat = Math.hypot(aeon.getX() - player.getX(), aeon.getZ() - player.getZ());
            helper.assertTrue(flat > 40.0, "it moves away until it keeps its distance: " + flat);
            helper.assertTrue(aeon.getY() >= AeonBrain.MIN_HEIGHT - 1.0, "and stays high: " + aeon.getY());
            int blinks = aeon.blinks();
            aeon.blink(new Vec3(40, 110, 40));
            helper.assertTrue(aeon.blinks() == blinks + 1 && aeon.position().distanceTo(new Vec3(40, 110, 40)) < 1.0, "a blink jumps and is counted");
        });
    }

    @GameTest(template = "arena", timeoutTicks = 400)
    public static void theSingularityDrawsUpWhoIsInSightAndEnds(GameTestHelper helper) {
        inTheEnd(helper, new Vec3(0, 120, 0), (end, aeon) -> {
            ServerPlayer player = FakePlayerFactory.get(end, new GameProfile(UUID.randomUUID(), "singularity_target"));
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(5.0, 90.0, 5.0);
            aeon.overridePlayers(() -> List.of(player));
            aeon.startSingularity(new Vec3(0, 64, 0));
            helper.assertTrue(aeon.state() == AeonDragon.State.SINGULARITY, "it starts");
            boolean pulledUp = false;
            for (int t = 0; t < 1000 && aeon.singularity() != null; t++) {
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
}
