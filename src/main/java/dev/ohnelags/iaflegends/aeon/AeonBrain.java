package dev.ohnelags.iaflegends.aeon;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The pure decisions of the Aeon Dragon: where to hover, whom to flee, where to blink to. */
public final class AeonBrain {
    /** The distance the dragon tries to keep to the player it fights. */
    public static final double KEEP_AWAY = 55.0;
    /** The dragon never strays further than this from the middle of the island. */
    public static final double LEASH = 90.0;
    public static final double MIN_HEIGHT = 100.0;
    public static final double MAX_HEIGHT = 150.0;
    public static final double BLINK_DISTANCE = 45.0;
    /** How far ahead (radians) of its current bearing the dragon aims while it circles. */
    public static final double ORBIT_LEAD = 0.12;

    private AeonBrain() {
    }

    /** The spot the dragon would like to hang at: {@link #KEEP_AWAY} from the target, on the side it is on, high up. */
    public static Vec3 hoverPoint(Vec3 self, Vec3 target, Vec3 centre) {
        double dx = self.x - target.x;
        double dz = self.z - target.z;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-3) {
            dx = 1.0;
            dz = 0.0;
            length = 1.0;
        }
        double x = target.x + dx / length * KEEP_AWAY;
        double z = target.z + dz / length * KEEP_AWAY;
        double fromCentre = Math.sqrt((x - centre.x) * (x - centre.x) + (z - centre.z) * (z - centre.z));
        if (fromCentre > LEASH) {
            x = centre.x + (x - centre.x) / fromCentre * LEASH;
            z = centre.z + (z - centre.z) / fromCentre * LEASH;
        }
        double y = Mth.clamp(target.y + 38.0, MIN_HEIGHT, MAX_HEIGHT);
        return new Vec3(x, y, z);
    }

    /** Turns {@code spot} a little around {@code around}: aimed at that point, the dragon circles whom it keeps its distance from. */
    public static Vec3 orbit(Vec3 spot, Vec3 around) {
        double angle = ORBIT_LEAD;
        double dx = spot.x - around.x;
        double dz = spot.z - around.z;
        return new Vec3(around.x + dx * Math.cos(angle) - dz * Math.sin(angle), spot.y, around.z + dx * Math.sin(angle) + dz * Math.cos(angle));
    }

    /** Where the dragon drifts when nobody is in the End: slow rounds over the island. */
    public static Vec3 patrol(Vec3 centre, long time) {
        double angle = time * 0.006;
        return new Vec3(centre.x + Math.cos(angle) * 45.0, 120.0 + Math.sin(time * 0.011) * 8.0, centre.z + Math.sin(angle) * 45.0);
    }

    /** True if the entity moves through the air: elytra or a flying mount. */
    public static boolean isAerialThreat(Entity entity) {
        if (entity instanceof Player player && player.isFallFlying()) {
            return true;
        }
        Entity vehicle = entity.getVehicle();
        if (vehicle instanceof DragonBaseEntity dragon) {
            return dragon.isFlying() || dragon.isHovering();
        }
        return vehicle != null && vehicle.isNoGravity() && !vehicle.onGround();
    }

    /** Where the dragon jumps to when {@code threat} comes too close: away from it, and a little higher. */
    public static Vec3 blinkPoint(Vec3 self, Vec3 threat, Vec3 centre) {
        Vec3 away = new Vec3(self.x - threat.x, 0.0, self.z - threat.z);
        if (away.lengthSqr() < 1.0E-6) {
            away = new Vec3(1.0, 0.0, 0.0);
        }
        Vec3 goal = self.add(away.normalize().scale(BLINK_DISTANCE));
        double fromCentre = Math.sqrt((goal.x - centre.x) * (goal.x - centre.x) + (goal.z - centre.z) * (goal.z - centre.z));
        if (fromCentre > LEASH) {
            goal = new Vec3(centre.x + (goal.x - centre.x) / fromCentre * LEASH, goal.y, centre.z + (goal.z - centre.z) / fromCentre * LEASH);
        }
        return new Vec3(goal.x, Mth.clamp(self.y + 6.0, MIN_HEIGHT, MAX_HEIGHT), goal.z);
    }

    /** One step of smooth flight: accelerate towards {@code goal}, never faster than {@code maxSpeed} (blocks per tick). */
    public static Vec3 steer(Vec3 position, Vec3 goal, Vec3 velocity, double maxSpeed) {
        Vec3 to = goal.subtract(position);
        double distance = to.length();
        if (distance < 0.5) {
            return velocity.scale(0.5);
        }
        double speed = Math.min(maxSpeed, distance * 0.08);
        Vec3 wanted = to.scale(speed / distance);
        return velocity.lerp(wanted, 0.08);
    }

    /** The yaw (degrees, entity convention) that faces {@code to} from {@code from}. */
    public static float yawTowards(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * 180.0 / Math.PI) - 90.0F;
    }
}
