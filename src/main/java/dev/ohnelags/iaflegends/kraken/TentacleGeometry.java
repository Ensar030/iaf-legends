package dev.ohnelags.iaflegends.kraken;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where the Kraken's tentacles are. One pure function of the body's position and yaw, the game time and a little
 * synced state, so the server (hitboxes, grabbing) and the client (drawing, picking) put every tentacle in the same place.
 * The idle sway is driven by the game time, never by the entity's own tick count: that starts at zero when a client
 * first sees the Kraken, so the two sides would disagree.
 */
public final class TentacleGeometry {
    public static final int TENTACLES = 8;
    /** How far from the body centre a tentacle can grab. */
    public static final double MAX_REACH = 13.0;

    private TentacleGeometry() {
    }

    private static double angle(int index, float yawDegrees) {
        return index * (Math.PI * 2.0 / TENTACLES) + Math.toRadians(yawDegrees);
    }

    /** Where the tentacle grows out of the body's underside. */
    public static Vec3 anchor(int index, Vec3 center, float yawDegrees) {
        double a = angle(index, yawDegrees);
        return center.add(Math.cos(a) * 1.1, -0.9, Math.sin(a) * 1.1);
    }

    /** The stump of a severed tentacle. */
    public static Vec3 stump(int index, Vec3 center, float yawDegrees) {
        double a = angle(index, yawDegrees);
        return anchor(index, center, yawDegrees).add(Math.cos(a) * 0.7, -0.5, Math.sin(a) * 0.7);
    }

    /** The tip of a tentacle at rest: writhing slowly around the body, coiled tight while the Kraken sleeps. */
    public static Vec3 idleTip(int index, Vec3 center, float yawDegrees, long gameTime, boolean sleeping) {
        double a = angle(index, yawDegrees) + Math.sin(gameTime * 0.045 + index * 1.3) * 0.22;
        double radius = sleeping ? 2.4 : 4.8 + Math.sin(gameTime * 0.06 + index * 0.9) * 0.6;
        double y = center.y + (sleeping ? -1.5 : -1.5 + Math.sin(gameTime * 0.07 + index * 2.1) * 0.4);
        return new Vec3(center.x + Math.cos(a) * radius, y, center.z + Math.sin(a) * radius);
    }

    /**
     * The tip of a tentacle.
     *
     * @param reach  0 = at rest, 1 = fully stretched out to {@code target}
     * @param target the centre of what the tentacle reaches for, or null
     */
    public static Vec3 tip(int index, Vec3 center, float yawDegrees, long gameTime, boolean sleeping, boolean severed,
                           float reach, @Nullable Vec3 target) {
        if (severed) {
            return stump(index, center, yawDegrees);
        }
        Vec3 idle = idleTip(index, center, yawDegrees, gameTime, sleeping);
        if (target == null || reach <= 0.0F) {
            return idle;
        }
        double eased = 1.0 - (1.0 - reach) * (1.0 - reach);
        return idle.lerp(target, eased);
    }

    /** The beak, in front of the head and a little below the centre. */
    public static Vec3 beak(Vec3 center, float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        // yaw 0 faces south (+Z), like every Minecraft entity
        return center.add(-Math.sin(yaw) * 1.9, -0.7, Math.cos(yaw) * 1.9);
    }
}
