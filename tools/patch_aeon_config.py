"""One-off patch: the aeon config section."""
p = "src/main/java/dev/ohnelags/iaflegends/config/LegendsConfig.java"
s = open(p, encoding="utf-8").read()
fields = """    public static final ModConfigSpec.BooleanValue AEON_ENABLED;
    public static final ModConfigSpec.DoubleValue AEON_HEALTH;
    public static final ModConfigSpec.BooleanValue AEON_GRIEFING;
    public static final ModConfigSpec.DoubleValue AEON_CRYSTAL_HEAL;
    public static final ModConfigSpec.DoubleValue AEON_LASER_DAMAGE;
    public static final ModConfigSpec.IntValue AEON_SINGULARITY_MIN;
    public static final ModConfigSpec.IntValue AEON_SINGULARITY_MAX;
    public static final ModConfigSpec.BooleanValue AEON_LOOT_EVERY_KILL;
    public static final ModConfigSpec.IntValue AEON_REWIND_COST;
    public static final ModConfigSpec.IntValue AEON_TIME_COST_PER_HOUR;
    public static final ModConfigSpec.IntValue AEON_WEATHER_COST;
    public static final ModConfigSpec.IntValue AEON_LEAP_COOLDOWN;
    public static final ModConfigSpec.IntValue AEON_LEAP_MAX_TICKS;
    public static final ModConfigSpec.DoubleValue AEON_EGG_RADIUS;
    public static final ModConfigSpec.IntValue AEON_ADULT_AGE;
"""
anchor = "    public static final ModConfigSpec.BooleanValue IFRIT_ENABLED;"
assert s.count(anchor) == 1
s = s.replace(anchor, fields + anchor)
section = '''        b.comment("The Aeon Dragon, the End of Eternity and the tamed Aeon").push("aeon");
        AEON_ENABLED = b.comment("Replace the Ender Dragon with the Aeon Dragon. When off, the vanilla dragon fights as usual.").define("enabled", true);
        AEON_HEALTH = b.comment("Max health of the Aeon Dragon.").defineInRange("health", 1200.0, 1.0, 1000000.0);
        AEON_GRIEFING = b.comment("The laser of the Aeon Dragon burns craters into the end stone.").define("griefing", true);
        AEON_CRYSTAL_HEAL = b.comment("Health per second the Aeon Dragon regains while an End Crystal still stands (on top of vanilla).")
                .defineInRange("crystalHealPerSecond", 6.0, 0.0, 1000.0);
        AEON_LASER_DAMAGE = b.comment("Damage of the violet laser, per hit.").defineInRange("laserDamage", 14.0, 0.0, 1000.0);
        AEON_SINGULARITY_MIN = b.comment("Shortest time in ticks between two gravitational singularities.").defineInRange("singularityMinTicks", 2400, 200, 1000000);
        AEON_SINGULARITY_MAX = b.comment("Longest time in ticks between two gravitational singularities.").defineInRange("singularityMaxTicks", 6000, 200, 1000000);
        AEON_LOOT_EVERY_KILL = b.comment("The End of Eternity and an Aeon Egg drop at every kill. When off, only at the first.").define("lootEveryKill", true);
        AEON_REWIND_COST = b.comment("Experience levels the End of Eternity takes to rescue its holder from death (offhand).")
                .defineInRange("rewindCostLevels", 40, 0, 1000);
        AEON_TIME_COST_PER_HOUR = b.comment("Experience levels per 1000 ticks (one hour) of time turned with the End of Eternity (at least 1 per change).")
                .defineInRange("timeCostLevelsPerHour", 1, 0, 1000);
        AEON_WEATHER_COST = b.comment("Experience levels a weather change costs.").defineInRange("weatherCostLevels", 2, 0, 1000);
        AEON_LEAP_COOLDOWN = b.comment("Cooldown in ticks of the dimension leap of the tamed Aeon Dragon (default 12 minutes).")
                .defineInRange("leapCooldownTicks", 14400, 0, 10000000);
        AEON_LEAP_MAX_TICKS = b.comment("Longest time in ticks the free camera of the dimension leap may last.").defineInRange("leapMaxTicks", 1800, 100, 100000);
        AEON_EGG_RADIUS = b.comment("A lightning bolt this close to an Aeon Egg hatches it.").defineInRange("eggLightningRadius", 6.0, 1.0, 64.0);
        AEON_ADULT_AGE = b.comment("Age in days at which the tamed Aeon Dragon reaches stage 6 (Ice and Fire dragons stop at stage 5, age 125).")
                .defineInRange("stageSixAge", 150, 126, 1000);
        b.pop();
'''
anchor2 = '        IFRIT_ENABLED = toggle(b, "ifrit"'
assert s.count(anchor2) == 1
s = s.replace(anchor2, section + anchor2)
open(p, "w", encoding="utf-8").write(s)
