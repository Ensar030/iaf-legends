package dev.ohnelags.iaflegends.kraken.compat;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The Kraken's view of Sable ships. Sable is an optional dependency: nothing outside {@link SableShips} may touch its
 * classes, and this class only reaches {@link SableShips} when Sable is loaded, so the Kraken works without it.
 */
public final class ShipHooks {
    /** A ship the Kraken can reach: its id and the point of its hull nearest to the Kraken. */
    public record ShipTarget(UUID id, Vec3 point) {
    }

    private static Boolean sable;

    private ShipHooks() {
    }

    public static boolean enabled() {
        if (sable == null) {
            sable = ModList.get() != null && ModList.get().isLoaded("sable");
        }
        return sable && LegendsConfig.get(LegendsConfig.KRAKEN_ATTACKS_SHIPS);
    }

    /** Ships that carry a player and whose hull is within {@code reach} of {@code centre}. */
    public static List<ShipTarget> occupiedShipsNear(ServerLevel level, Vec3 centre, double reach) {
        return enabled() ? SableShips.occupiedShipsNear(level, centre, reach) : List.of();
    }

    /** True if an occupied ship sails within {@code radius} blocks (horizontally) of {@code pos}. */
    public static boolean shipWakes(ServerLevel level, Vec3 pos, double radius) {
        return enabled() && SableShips.occupiedShipNear(level, pos, radius);
    }

    /** Follows one ship: its nearest hull point now, or null when it is gone, empty or out of reach. */
    public static @Nullable ShipTarget track(ServerLevel level, UUID id, Vec3 centre, double reach) {
        return enabled() ? SableShips.track(level, id, centre, reach) : null;
    }

    /** Drags the ship down and a little towards {@code toward}. */
    public static void pull(ServerLevel level, UUID id, Vec3 toward) {
        if (enabled()) {
            SableShips.pull(level, id, toward, LegendsConfig.get(LegendsConfig.KRAKEN_SHIP_PULL));
        }
    }

    /** Tears one block out of the hull near {@code point}. Returns whether a block broke. */
    public static boolean tearHull(ServerLevel level, UUID id, Vec3 point) {
        return enabled() && SableShips.tearHull(level, id, point);
    }
}
