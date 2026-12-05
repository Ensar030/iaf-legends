package dev.ohnelags.iaflegends.aeon;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What the client knows about the lasers it can see: the last message per dragon. Client thread only, no game classes. */
public final class BeamView {
    /** A beam that has not been refreshed for this many ticks is gone (the server sends one every tick while it runs). */
    public static final int STALE_TICKS = 4;

    public record View(int state, Vec3 from, Vec3 to, long tick) {
    }

    private static final Map<Integer, View> BEAMS = new HashMap<>();

    private BeamView() {
    }

    public static void accept(AeonNetwork.BeamState message, long gameTime) {
        if (message.state() == AeonLaser.OFF) {
            BEAMS.remove(message.entityId());
        } else {
            BEAMS.put(message.entityId(), new View(message.state(), message.from(), message.to(), gameTime));
        }
    }

    /** The beam of this dragon as of {@code gameTime}, or null when it is off. */
    public static @Nullable View of(int entityId, long gameTime) {
        View view = BEAMS.get(entityId);
        if (view == null) {
            return null;
        }
        if (gameTime - view.tick() > STALE_TICKS) {
            BEAMS.remove(entityId);
            return null;
        }
        return view;
    }

    public static void clear() {
        BEAMS.clear();
    }
}
