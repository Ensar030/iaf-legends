package dev.ohnelags.iaflegends.kraken.compat;

import dev.ohnelags.iaflegends.kraken.compat.ShipHooks.ShipTarget;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The part of the Kraken that talks to Sable. Only load through {@link ShipHooks}. */
final class SableShips {
    private SableShips() {
    }

    /** The point of the box that is nearest to {@code p} (p itself when it is inside). */
    static Vec3 nearestPoint(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, Vec3 p) {
        return new Vec3(Math.max(minX, Math.min(maxX, p.x)), Math.max(minY, Math.min(maxY, p.y)), Math.max(minZ, Math.min(maxZ, p.z)));
    }

    private static Vec3 nearest(BoundingBox3dc box, Vec3 p) {
        return nearestPoint(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(), p);
    }

    private static boolean occupied(ServerLevel level, SubLevel ship) {
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && Sable.HELPER.getTrackingOrVehicleSubLevel(player) == ship) {
                return true;
            }
        }
        return false;
    }

    private static @Nullable ServerSubLevel find(ServerLevel level, UUID id) {
        return SubLevelContainer.getContainer(level).getSubLevel(id) instanceof ServerSubLevel ship && !ship.isRemoved() ? ship : null;
    }

    static List<ShipTarget> occupiedShipsNear(ServerLevel level, Vec3 centre, double reach) {
        List<ShipTarget> found = new ArrayList<>();
        for (SubLevel sub : SubLevelContainer.getContainer(level).getAllSubLevels()) {
            if (sub instanceof ServerSubLevel ship && !ship.isRemoved()) {
                Vec3 point = nearest(ship.boundingBox(), centre);
                if (point.distanceTo(centre) <= reach && occupied(level, ship)) {
                    found.add(new ShipTarget(ship.getUniqueId(), point));
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(t -> t.point().distanceToSqr(centre)));
        return found;
    }

    static boolean occupiedShipNear(ServerLevel level, Vec3 pos, double radius) {
        for (SubLevel sub : SubLevelContainer.getContainer(level).getAllSubLevels()) {
            if (sub instanceof ServerSubLevel ship && !ship.isRemoved()) {
                Vec3 flat = nearest(ship.boundingBox(), new Vec3(pos.x, ship.boundingBox().center().y, pos.z));
                if (Math.hypot(flat.x - pos.x, flat.z - pos.z) <= radius && Math.abs(ship.boundingBox().center().y - pos.y) < 48
                        && occupied(level, ship)) {
                    return true;
                }
            }
        }
        return false;
    }

    static @Nullable ShipTarget track(ServerLevel level, UUID id, Vec3 centre, double reach) {
        ServerSubLevel ship = find(level, id);
        if (ship == null || !occupied(level, ship)) {
            return null;
        }
        Vec3 point = nearest(ship.boundingBox(), centre);
        return point.distanceTo(centre) <= reach ? new ShipTarget(id, point) : null;
    }

    static void pull(ServerLevel level, UUID id, Vec3 toward, double strength) {
        ServerSubLevel ship = find(level, id);
        if (ship == null || strength <= 0.0) {
            return;
        }
        double mass = ship.getMassTracker().getMass();
        Vec3 centre = new Vec3(ship.boundingBox().center().x, ship.boundingBox().center().y, ship.boundingBox().center().z);
        Vec3 sideways = toward.subtract(centre.x, toward.y, centre.z);
        Vec3 dir = new Vec3(0.0, -1.0, 0.0).add(sideways.lengthSqr() > 1.0E-6 ? sideways.normalize().scale(0.3) : Vec3.ZERO).normalize();
        Vector3d impulse = new Vector3d(dir.x, dir.y, dir.z).mul(mass * strength);
        RigidBodyHandle.of(ship).applyLinearImpulse(impulse);
    }

    static boolean tearHull(ServerLevel level, UUID id, Vec3 point) {
        ServerSubLevel ship = find(level, id);
        if (ship == null) {
            return false;
        }
        Vec3 local = ship.logicalPose().transformPositionInverse(point);
        BlockPos middle = BlockPos.containing(local);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, -3, -3), middle.offset(3, 3, 3))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
                continue;
            }
            double distance = Vec3.atCenterOf(pos).distanceToSqr(local);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.immutable();
            }
        }
        return best != null && level.destroyBlock(best, true);
    }
}
