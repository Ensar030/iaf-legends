package dev.ohnelags.iaflegends.aeon;

/**
 * The wing beat of the Aeon Dragon. The lightning dragon model of Ice and Fire picks one of six wing poses from
 * {@code flightCycle / 10} and blends towards the next with {@code partialTick * 2}; Ice and Fire itself never advances
 * {@code flightCycle} (so a dragon drawn from a proxy has frozen wings). The Aeon Dragon is a vanilla Ender Dragon, whose
 * {@code flapTime} runs the faster the slower it flies: the beat is taken from there.
 */
public final class WingCycle {
    /** Six poses of ten steps. */
    public static final int LENGTH = 60;
    /** The model's blending adds this much per partial tick. */
    public static final float BLEND_PER_TICK = 2.0F;
    /** Steps of the cycle per unit of vanilla {@code flapTime} (one unit is one whole beat of the vanilla wings). */
    public static final float STEPS_PER_FLAP = 60.0F;

    private WingCycle() {
    }

    /** The phase in steps (0 up to {@link #LENGTH}) at {@code partial} between the last and this tick. */
    public static float phase(float oldFlapTime, float flapTime, float partial) {
        float flap = oldFlapTime + (flapTime - oldFlapTime) * partial;
        float steps = flap * STEPS_PER_FLAP;
        return steps - LENGTH * (float) Math.floor(steps / LENGTH);
    }

    /** The value to put into {@code flightCycle} so that the model, which adds {@code partial * 2} itself, ends up at {@code phase}. */
    public static int flightCycle(float phase, float partial) {
        int cycle = (int) Math.floor(phase - BLEND_PER_TICK * partial);
        return Math.floorMod(cycle, LENGTH);
    }
}
