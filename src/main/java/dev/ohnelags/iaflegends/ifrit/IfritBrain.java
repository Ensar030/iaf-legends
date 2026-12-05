package dev.ohnelags.iaflegends.ifrit;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The pure decisions of the Ifrit: where to hover and where the lava erupts. */
public final class IfritBrain {
    /** The distance the Ifrit keeps to the player it fights. */
    public static final double KEEP_AWAY = 11.0;
    /** Ticks between the first sign of an eruption and the eruption itself: time to run. */
    public static final int ERUPTION_DELAY = 30;
    public static final double ERUPTION_RADIUS = 2.6;
    public static final double MAX_SPEED = 0.4;

    private IfritBrain() {
    }

    /** The spot the Ifrit would like to hang at: {@link #KEEP_AWAY} from the target, on the side it is on, a little above. */
    public static Vec3 hoverPoint(Vec3 self, Vec3 target) {
        double dx = self.x - target.x;
        double dz = self.z - target.z;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-3) {
            dx = 1.0;
            dz = 0.0;
            length = 1.0;
        }
        return new Vec3(target.x + dx / length * KEEP_AWAY, target.y + 4.5, target.z + dz / length * KEEP_AWAY);
    }

    /** One step of smooth flight: accelerate towards {@code goal}, never faster than {@code maxSpeed} (blocks per tick). */
    public static Vec3 steer(Vec3 position, Vec3 goal, Vec3 velocity, double maxSpeed) {
        Vec3 to = goal.subtract(position);
        double distance = to.length();
        if (distance < 0.5) {
            return velocity.scale(0.6);
        }
        double speed = Math.min(maxSpeed, distance * 0.1);
        return velocity.lerp(to.scale(speed / distance), 0.12);
    }

    /** Where the lava breaks out: first right under the target, then {@code count - 1} more around it. */
    public static List<Vec3> eruptionSpots(Vec3 target, RandomSource random, int count) {
        List<Vec3> spots = new ArrayList<>();
        spots.add(target);
        for (int i = 1; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double radius = 2.5 + random.nextDouble() * 3.5;
            spots.add(new Vec3(target.x + Math.cos(angle) * radius, target.y, target.z + Math.sin(angle) * radius));
        }
        return spots;
    }

    /** The yaw (degrees, entity convention) that faces {@code to} from {@code from}. */
    public static float yawTowards(Vec3 from, Vec3 to) {
        return (float) (Math.atan2(to.z - from.z, to.x - from.x) * 180.0 / Math.PI) - 90.0F;
    }
}
