package dev.ohnelags.iaflegends.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config: how the Dreadlands look. */
public final class LegendsClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue FOG_START;
    public static final ModConfigSpec.DoubleValue FOG_END;
    public static final ModConfigSpec.BooleanValue BLIZZARD;
    public static final ModConfigSpec.IntValue BLIZZARD_PARTICLES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("The Dreadlands: fog and snowstorm").push("dreadlands");
        FOG_START = b.comment("Distance in blocks where the fog in the Dreadlands begins.").defineInRange("fogStart", 24.0, 0.0, 256.0);
        FOG_END = b.comment("Distance in blocks where the fog in the Dreadlands becomes opaque.").defineInRange("fogEnd", 110.0, 8.0, 512.0);
        BLIZZARD = b.comment("Show the everlasting snowstorm in the Dreadlands (snowfall, wind-driven snow, gusts).").define("blizzard", true);
        BLIZZARD_PARTICLES = b.comment("Wind-driven snowflakes spawned around you per tick during the storm.")
                .defineInRange("blizzardParticles", 40, 0, 200);
        b.pop();
        SPEC = b.build();
    }

    private LegendsClientConfig() {
    }
}
