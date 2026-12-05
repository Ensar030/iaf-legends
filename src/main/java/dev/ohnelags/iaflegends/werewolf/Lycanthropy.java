package dev.ohnelags.iaflegends.werewolf;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;

/**
 * The curse of the werewolf, stored on the player.
 *
 * @param infected    bitten by a werewolf
 * @param transformed currently in wolf form
 * @param manual      the wolf form was chosen with a Wolf Amulet (it then does not end at dawn)
 * @param lastNight   the night (day count) in which the curse last forced the change, so one night changes you only once
 */
public record Lycanthropy(boolean infected, boolean transformed, boolean manual, long lastNight) {
    public static final Lycanthropy NONE = new Lycanthropy(false, false, false, -1L);

    public static final Codec<Lycanthropy> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("infected", false).forGetter(Lycanthropy::infected),
            Codec.BOOL.optionalFieldOf("transformed", false).forGetter(Lycanthropy::transformed),
            Codec.BOOL.optionalFieldOf("manual", false).forGetter(Lycanthropy::manual),
            Codec.LONG.optionalFieldOf("lastNight", -1L).forGetter(Lycanthropy::lastNight)
    ).apply(i, Lycanthropy::new));

    public static final StreamCodec<ByteBuf, Lycanthropy> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Lycanthropy::infected,
            ByteBufCodecs.BOOL, Lycanthropy::transformed,
            ByteBufCodecs.BOOL, Lycanthropy::manual,
            ByteBufCodecs.VAR_LONG, Lycanthropy::lastNight,
            Lycanthropy::new);

    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;

    // --- time (pure functions, so they can be tested without touching the world clock) ---

    public static boolean isNight(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    public static long nightIndex(long dayTime) {
        return Math.floorDiv(dayTime, 24000L);
    }

    /**
     * Dimensions with a fixed time (the Nether, the End, the Dreadlands) are always "night" with the same moon,
     * and some have no sky at all: the day and night cycle of the curse does not run there.
     */
    public static boolean cycleRunsIn(Level level) {
        return !level.dimensionType().hasFixedTime() && level.dimensionType().hasSkyLight();
    }

    // --- state changes (pure) ---

    public Lycanthropy infect() {
        return infected ? this : new Lycanthropy(true, false, false, lastNight);
    }

    /** One step of the curse's schedule. {@code cycleRuns} is false in dimensions without a day/night cycle. */
    public Lycanthropy step(long dayTime, boolean cycleRuns) {
        if (!infected) {
            return transformed || manual ? NONE : this;
        }
        if (!cycleRuns) {
            // the curse rests; a change the curse forced ends, one the player chose with the amulet stays
            return transformed && !manual ? new Lycanthropy(true, false, false, lastNight) : this;
        }
        if (isNight(dayTime)) {
            long index = nightIndex(dayTime);
            return index != lastNight ? new Lycanthropy(true, true, false, index) : this;
        }
        return transformed && !manual ? new Lycanthropy(true, false, false, lastNight) : this;
    }

    /** The amulet's hotkey: switches between forms. With an amulet anybody can, bitten or not: the amulet is the curse's key. */
    public Lycanthropy toggle(boolean hasAmulet) {
        if (!hasAmulet) {
            return this;
        }
        return transformed ? new Lycanthropy(true, false, false, lastNight) : new Lycanthropy(true, true, true, lastNight);
    }
}
