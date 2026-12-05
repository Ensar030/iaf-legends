package dev.ohnelags.iaflegends.client;

import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Turns the head bone of a GeckoLib model to where the mob looks. GeckoLib hands over the head yaw as the plain
 * difference of head and body yaw, which is not wrapped: after a hit (knockback, a turn towards the attacker) it can
 * be 340 degrees instead of -20 and the head whirls round. So the angle is wrapped, and kept to what a neck can do.
 */
public final class HeadLook {
    private static final float MAX_YAW = 45.0F;
    private static final float MAX_PITCH = 30.0F;

    private HeadLook() {
    }

    public static void apply(GeoBone head, EntityModelData data) {
        if (head == null || data == null) {
            return;
        }
        float yaw = Mth.clamp(Mth.wrapDegrees(data.netHeadYaw()), -MAX_YAW, MAX_YAW);
        float pitch = Mth.clamp(Mth.wrapDegrees(data.headPitch()), -MAX_PITCH, MAX_PITCH);
        // from the bone's rest pose, every frame: adding to the current value piles up, because GeckoLib does not reset a
        // bone that has no keyframes, and the head then spins further with every frame
        var rest = head.getInitialSnapshot();
        head.setRotX(rest.getRotX() + pitch * Mth.DEG_TO_RAD);
        head.setRotY(rest.getRotY() + yaw * Mth.DEG_TO_RAD);
    }
}
