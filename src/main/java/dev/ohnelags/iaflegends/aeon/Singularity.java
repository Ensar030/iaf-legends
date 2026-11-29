package dev.ohnelags.iaflegends.aeon;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The gravitational singularity of the Aeon Dragon, as a plain state machine so it can be tested without a world.
 * <ol>
 *     <li>APPROACH: the dragon flies over the portal.</li>
 *     <li>SCAN: for {@link #SCAN_TICKS} ticks the pull takes hold of every player that has a clear line of sight to the
 *         sphere. Nobody caught: the attack is called off.</li>
 *     <li>LIFT: every caught player is dragged up in front of the dragon's mouth over {@link #LIFT_TICKS} ticks. The line
 *         of sight is checked every tick: whoever gets behind cover is let go. At the top the dragon holds them for
 *         {@link #HOLD_TICKS} ticks, then drops them.</li>
 * </ol>
 */
public final class Singularity {
    public enum Stage {APPROACH, SCAN, LIFT, DONE}

    public static final int SCAN_TICKS = 60;
    public static final int LIFT_TICKS = 200;
    public static final int HOLD_TICKS = 20;
    public static final int APPROACH_TIMEOUT = 600;

    /** A player the pull may take: the id and where they are. */
    public record Target(UUID id, Vec3 pos) {
    }

    /** Line of sight between two points: true when nothing solid is in between. */
    @FunctionalInterface
    public interface Sight {
        boolean clear(Vec3 from, Vec3 to);
    }

    /**
     * What the dragon has to do this tick.
     *
     * @param pull     for every caught player the position they are being dragged to right now
     * @param released players let go this tick (they fall, dropped from the top or freed by cover)
     * @param dropped  the part of {@code released} that was dropped from the top
     * @param callOff  true if the attack ended because nobody was caught
     */
    public record Output(Map<UUID, Vec3> pull, Set<UUID> released, Set<UUID> dropped, boolean callOff) {
    }

    private Stage stage = Stage.APPROACH;
    private int ticks;
    private final Map<UUID, Vec3> start = new HashMap<>();
    private final Map<UUID, Integer> lifted = new HashMap<>();
    private final Set<UUID> everCaught = new HashSet<>();

    public Stage stage() {
        return this.stage;
    }

    public boolean finished() {
        return this.stage == Stage.DONE;
    }

    public int caught() {
        return this.lifted.size();
    }

    public boolean hasCaught(UUID id) {
        return this.everCaught.contains(id);
    }

    /**
     * @param arrived whether the dragon hangs over the portal
     * @param core    the centre of the gravity sphere (below the dragon)
     * @param hold    the point in front of the mouth where caught players are held
     */
    public Output tick(boolean arrived, Vec3 core, Vec3 hold, List<Target> players, Sight sight) {
        Map<UUID, Vec3> pull = new HashMap<>();
        Set<UUID> released = new HashSet<>();
        Set<UUID> dropped = new HashSet<>();
        boolean callOff = false;
        this.ticks++;
        if (this.stage == Stage.APPROACH) {
            if (arrived) {
                this.stage = Stage.SCAN;
                this.ticks = 0;
            } else if (this.ticks > APPROACH_TIMEOUT) {
                this.stage = Stage.DONE;
                callOff = true;
            }
        }
        if (this.stage == Stage.SCAN || this.stage == Stage.LIFT) {
            for (Target player : players) {
                if (this.stage == Stage.SCAN && !this.lifted.containsKey(player.id()) && !this.everCaught.contains(player.id())
                        && sight.clear(core, player.pos())) {
                    this.lifted.put(player.id(), 0);
                    this.start.put(player.id(), player.pos());
                    this.everCaught.add(player.id());
                }
            }
            for (UUID id : new ArrayList<>(this.lifted.keySet())) {
                Target target = players.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
                if (target == null) {
                    this.forget(id);
                    released.add(id);
                    continue;
                }
                int age = this.lifted.get(id);
                if (age < LIFT_TICKS && !sight.clear(hold, target.pos())) {
                    this.forget(id); // behind cover: the pull lets go
                    released.add(id);
                    continue;
                }
                if (age >= LIFT_TICKS + HOLD_TICKS) {
                    this.forget(id);
                    released.add(id);
                    dropped.add(id);
                    continue;
                }
                double progress = Math.min(1.0, age / (double) LIFT_TICKS);
                pull.put(id, this.start.get(id).lerp(hold, progress));
                this.lifted.put(id, age + 1);
            }
            if (this.stage == Stage.SCAN && this.ticks >= SCAN_TICKS) {
                if (this.everCaught.isEmpty()) {
                    this.stage = Stage.DONE;
                    callOff = true;
                } else {
                    this.stage = Stage.LIFT;
                }
            }
            if (this.stage == Stage.LIFT && this.lifted.isEmpty()) {
                this.stage = Stage.DONE;
            }
        }
        return new Output(pull, released, dropped, callOff);
    }

    private void forget(UUID id) {
        this.lifted.remove(id);
        this.start.remove(id);
    }
}
