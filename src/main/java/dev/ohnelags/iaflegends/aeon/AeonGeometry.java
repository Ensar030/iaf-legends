package dev.ohnelags.iaflegends.aeon;

import net.minecraft.world.phys.Vec3;

/**
 * Where the parts of the Aeon Dragon are, as a pure function of the body position, yaw and the game time, so the
 * server (hitboxes, laser origin) and the client (drawing) agree. Yaw 0 faces south (+Z) like every entity.
 */
public final class AeonGeometry {
    public static final int HEAD = 0;
    public static final int NECK = 1;
    public static final int BODY = 2;
    public static final int TAIL_1 = 3;
    public static final int TAIL_2 = 4;
    public static final int TAIL_3 = 5;
    public static final int WING_LEFT = 6;
    public static final int WING_RIGHT = 7;
    public static final int PARTS = 8;

    /** Blocks per model pixel of the lightning dragon at the size it is drawn in (render size 48 * SCALE = 15, about the size of the vanilla Ender Dragon). The part offsets below are in model pixels. */
    public static final double SCALE = 0.3125;
    /** Edge length of the cubic hitbox of each part. */
    public static final float[] SIZES = scaled(9.0F, 11.0F, 18.0F, 11.0F, 9.0F, 7.0F, 18.0F, 18.0F);

    private AeonGeometry() {
    }

    private static float[] scaled(float... sizes) {
        float[] out = new float[sizes.length];
        for (int i = 0; i < sizes.length; i++) {
            out[i] = (float) (sizes[i] * SCALE);
        }
        return out;
    }

    public static Vec3 forward(float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
    }

    public static Vec3 right(float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
    }

    /** The centre of a part. {@code body} is the centre of the body part (the entity's position plus half its height). */
    public static Vec3 partCentre(int slot, Vec3 body, float yawDegrees, long time) {
        Vec3 fwd = forward(yawDegrees);
        Vec3 side = right(yawDegrees);
        double sway = Math.sin(time * 0.05);
        return switch (slot) {
            case HEAD -> body.add(fwd.scale(31.0 * SCALE)).add(0.0, (4.0 + sway) * SCALE, 0.0);
            case NECK -> body.add(fwd.scale(19.0 * SCALE)).add(0.0, 2.0 * SCALE, 0.0);
            case TAIL_1 -> body.subtract(fwd.scale(16.0 * SCALE)).add(side.scale(sway * 1.5 * SCALE)).add(0.0, -SCALE, 0.0);
            case TAIL_2 -> body.subtract(fwd.scale(26.0 * SCALE)).add(side.scale(sway * 3.0 * SCALE)).add(0.0, -3.0 * SCALE, 0.0);
            case TAIL_3 -> body.subtract(fwd.scale(35.0 * SCALE)).add(side.scale(sway * 5.0 * SCALE)).add(0.0, -5.0 * SCALE, 0.0);
            case WING_LEFT -> body.add(side.scale(-24.0 * SCALE)).add(0.0, (4.0 + Math.sin(time * 0.07) * 1.5) * SCALE, 0.0);
            case WING_RIGHT -> body.add(side.scale(24.0 * SCALE)).add(0.0, (4.0 + Math.sin(time * 0.07 + 1.3) * 1.5) * SCALE, 0.0);
            default -> body;
        };
    }

    /** Where the laser leaves the head. */
    public static Vec3 mouth(Vec3 body, float yawDegrees, long time) {
        return partCentre(HEAD, body, yawDegrees, time).add(forward(yawDegrees).scale(5.0 * SCALE)).add(0.0, -SCALE, 0.0);
    }

    /** Half the height of the body part: the entity's position lies this far below the body centre. */
    public static double bodyOffset() {
        return SIZES[BODY] / 2.0;
    }
}
