package dev.ohnelags.iaflegends.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config. Each content category has its own section with an enable switch, so packs can turn categories off.
 */
public final class LegendsConfig {
    public static final ModConfigSpec SPEC;

    // Dread Queen & Dreadlands
    public static final ModConfigSpec.BooleanValue DREAD_ENABLED;
    public static final ModConfigSpec.DoubleValue DREAD_QUEEN_HEALTH;
    public static final ModConfigSpec.DoubleValue DREAD_QUEEN_AWAKEN_RANGE;
    public static final ModConfigSpec.DoubleValue BLACK_FROST_HEALTH;
    public static final ModConfigSpec.IntValue BLACK_FROST_STAGE;
    public static final ModConfigSpec.IntValue BLACK_FROST_TAME_SHOTS;
    public static final ModConfigSpec.DoubleValue PORTAL_SHARD_FIRST_CHANCE;
    public static final ModConfigSpec.DoubleValue PORTAL_SHARD_SECOND_CHANCE;
    public static final ModConfigSpec.DoubleValue LICH_STAFF_CHANCE;
    public static final ModConfigSpec.BooleanValue BLIZZARD_FREEZING;

    // other categories (their content follows in later milestones)
    public static final ModConfigSpec.BooleanValue WEREWOLF_ENABLED;
    public static final ModConfigSpec.DoubleValue INFECTION_CHANCE;
    public static final ModConfigSpec.DoubleValue NON_SILVER_DAMAGE_FACTOR;
    public static final ModConfigSpec.DoubleValue CLAW_DAMAGE;
    public static final ModConfigSpec.BooleanValue BERSERK;
    public static final ModConfigSpec.BooleanValue VAMPIRE_ENABLED;
    public static final ModConfigSpec.DoubleValue VAMPIRE_LORD_HEALTH;
    public static final ModConfigSpec.DoubleValue VAMPIRE_LIFESTEAL;
    public static final ModConfigSpec.BooleanValue VAMPIRE_BURN_IN_SUN;
    public static final ModConfigSpec.DoubleValue SILVER_VAMPIRE_FACTOR;
    public static final ModConfigSpec.BooleanValue GOBLIN_ENABLED;
    public static final ModConfigSpec.BooleanValue GOBLIN_TRIBAL_WAR;
    public static final ModConfigSpec.BooleanValue GOBLIN_BOMBS_BREAK_BLOCKS;
    public static final ModConfigSpec.DoubleValue GOBLIN_LEADER_HEALTH;
    public static final ModConfigSpec.BooleanValue KRAKEN_ENABLED;
    public static final ModConfigSpec.DoubleValue KRAKEN_HEALTH;
    public static final ModConfigSpec.DoubleValue KRAKEN_WAKE_RADIUS;
    public static final ModConfigSpec.DoubleValue KRAKEN_LURE_RANGE;
    public static final ModConfigSpec.BooleanValue KRAKEN_DESTROYS_BOATS;
    public static final ModConfigSpec.BooleanValue KRAKEN_ATTACKS_SHIPS;
    public static final ModConfigSpec.DoubleValue KRAKEN_SHIP_PULL;
    public static final ModConfigSpec.BooleanValue AEON_ENABLED;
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
    public static final ModConfigSpec.BooleanValue IFRIT_ENABLED;
    public static final ModConfigSpec.DoubleValue IFRIT_HEALTH;
    public static final ModConfigSpec.BooleanValue IFRIT_GRIEFING;
    public static final ModConfigSpec.IntValue IFRIT_PYRO_COOLDOWN;
    public static final ModConfigSpec.DoubleValue IFRIT_PYRO_RANGE;
    public static final ModConfigSpec.BooleanValue AUTOMATON_ENABLED;
    public static final ModConfigSpec.DoubleValue AUTOMATON_CREATOR_HEALTH;
    public static final ModConfigSpec.BooleanValue UNICORN_ENABLED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Dread Queen, Black Frost and the Dreadlands").push("dread");
        DREAD_ENABLED = b.comment("Enable the Dread content (portal shards, Dreadlands, Dread Queen).").define("enabled", true);
        DREAD_QUEEN_HEALTH = b.comment("Max health of the Dread Queen.").defineInRange("dreadQueenHealth", 750.0, 1.0, 100000.0);
        DREAD_QUEEN_AWAKEN_RANGE = b.comment("Distance in blocks at which a player awakens the Dread Queen. She then summons Black Frost.")
                .defineInRange("dreadQueenAwakenRange", 32.0, 4.0, 128.0);
        BLACK_FROST_HEALTH = b.comment("Max health of Black Frost.").defineInRange("blackFrostHealth", 500.0, 1.0, 100000.0);
        BLACK_FROST_STAGE = b.comment("Size of Black Frost as a dragon stage. Ice and Fire dragons end at stage 5;",
                        "6 and 7 continue their growth curve (stage 6 is about 1.4x, stage 7 about 1.9x the size of a stage 5 dragon).")
                .defineInRange("blackFrostStage", 6, 5, 7);
        BLACK_FROST_TAME_SHOTS = b.comment("A player wearing the Crown of the Dread Queen tames Black Frost with this many fully charged",
                        "shots of the Staff of the Dreaded Queen (the shots must follow each other within 30 seconds).")
                .defineInRange("blackFrostTameShots", 3, 1, 20);
        PORTAL_SHARD_FIRST_CHANCE = b.comment("Chance that a mausoleum hides a first Dread Portal Shard in one of its chests.",
                        "9 shards awaken a Dread Portal; a mausoleum never holds more than 2.")
                .defineInRange("portalShardFirstChance", 0.75, 0.0, 1.0);
        PORTAL_SHARD_SECOND_CHANCE = b.comment("Chance that a mausoleum which hides a first shard also hides a second one.")
                .defineInRange("portalShardSecondChance", 0.05, 0.0, 1.0);
        LICH_STAFF_CHANCE = b.comment("Chance that a Lich killed by a player drops its staff.").defineInRange("lichStaffChance", 0.05, 0.0, 1.0);
        BLIZZARD_FREEZING = b.comment("The snowstorm of the Dreadlands slowly freezes players standing under the open sky,",
                        "unless they wear something freeze-proof (leather, Frostbone, the crown) or stand near a fire.")
                .define("blizzardFreezing", true);
        b.pop();

        b.comment("Werewolves, lycanthropy and the Wolf Amulet").push("werewolf");
        WEREWOLF_ENABLED = b.comment("Enable werewolves and lycanthropy.").define("enabled", true);
        INFECTION_CHANCE = b.comment("Chance that a werewolf bite infects a player. On a full moon night it always does.")
                .defineInRange("infectionChance", 0.35, 0.0, 1.0);
        NON_SILVER_DAMAGE_FACTOR = b.comment("Damage a werewolf takes from everything that is not silver (1 = normal damage).")
                .defineInRange("nonSilverDamageFactor", 0.25, 0.0, 1.0);
        CLAW_DAMAGE = b.comment("Damage of the claws of a transformed player.").defineInRange("clawDamage", 6.0, 0.0, 100.0);
        BERSERK = b.comment("A transformed player without a Wolf Amulet claws everything around and cannot use items.")
                .define("berserk", true);
        b.pop();
        b.comment("Vampires, the Vampire Lord and the Vampire Castle").push("vampire");
        VAMPIRE_ENABLED = b.comment("Enable vampires.").define("enabled", true);
        VAMPIRE_LORD_HEALTH = b.comment("Max health of the Vampire Lord.").defineInRange("lordHealth", 300.0, 1.0, 100000.0);
        VAMPIRE_LIFESTEAL = b.comment("Share of the damage of a bite that a vampire heals itself.").defineInRange("lifesteal", 0.6, 0.0, 5.0);
        VAMPIRE_BURN_IN_SUN = b.comment("Cave and castle vampires burn in daylight under the open sky.").define("burnInSun", true);
        SILVER_VAMPIRE_FACTOR = b.comment("Damage multiplier of silver weapons against vampires.").defineInRange("silverFactor", 1.5, 1.0, 10.0);
        b.pop();
        b.comment("Goblin tribes, camps and warrens").push("goblin");
        GOBLIN_ENABLED = b.comment("Enable goblins.").define("enabled", true);
        GOBLIN_TRIBAL_WAR = b.comment("Goblins of different tribes attack each other on sight.").define("tribalWar", true);
        GOBLIN_BOMBS_BREAK_BLOCKS = b.comment("Goblin bombs (thrown by goblins and by players) destroy blocks.").define("bombsBreakBlocks", false);
        GOBLIN_LEADER_HEALTH = b.comment("Max health of the Goblin Chief and the Goblin King.").defineInRange("leaderHealth", 120.0, 1.0, 100000.0);
        b.pop();
        b.comment("The Kraken").push("kraken");
        KRAKEN_ENABLED = b.comment("Enable the Kraken. When off, sleeping Krakens never wake (the Abyssal Lure does nothing).").define("enabled", true);
        KRAKEN_HEALTH = b.comment("Max health of the Kraken. Each tentacle also has its own health pool of 40.")
                .defineInRange("health", 400.0, 1.0, 100000.0);
        KRAKEN_WAKE_RADIUS = b.comment("Horizontal distance in blocks at which a boat with a player, or a swimmer, wakes a sleeping Kraken.")
                .defineInRange("wakeRadius", 24.0, 4.0, 128.0);
        KRAKEN_LURE_RANGE = b.comment("Range of the Abyssal Lure in blocks.").defineInRange("lureRange", 64.0, 8.0, 256.0);
        KRAKEN_DESTROYS_BOATS = b.comment("The Kraken wraps boats in its tentacles and crushes them.").define("destroysBoats", true);
        KRAKEN_ATTACKS_SHIPS = b.comment("Needs Sable. The Kraken wraps ships that carry a player, drags them down and tears blocks out of their hull.")
                .define("attacksShips", true);
        KRAKEN_SHIP_PULL = b.comment("How hard one tentacle drags a ship down, as a velocity change per tick in blocks per second.")
                .defineInRange("shipPull", 0.6, 0.0, 20.0);
        b.pop();
        b.comment("The Aeon Dragon, the End of Eternity and the tamed Aeon").push("aeon");
        AEON_ENABLED = b.comment("Replace the Ender Dragon with the Aeon Dragon. When off, the vanilla dragon fights as usual.").define("enabled", true);
        AEON_HEALTH = b.comment("Max health of the Aeon Dragon (1024 is the most Minecraft allows).").defineInRange("health", 1000.0, 1.0, 1024.0);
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
        b.comment("The Ifrit, its sanctum in the Nether and the Primordial Ring").push("ifrit");
        IFRIT_ENABLED = b.comment("The altar of the sanctum can call the Ifrit. When off, it does nothing.").define("enabled", true);
        IFRIT_HEALTH = b.comment("Max health of the Ifrit.").defineInRange("health", 600.0, 1.0, 1024.0);
        IFRIT_GRIEFING = b.comment("The lava eruptions of the Ifrit and the flames of the Primordial Ring set blocks on fire. Its fireballs follow the mobGriefing game rule.")
                .define("griefing", true);
        IFRIT_PYRO_COOLDOWN = b.comment("Cooldown in ticks of the Pyrokinesis of the Primordial Ring.").defineInRange("pyrokinesisCooldownTicks", 40, 0, 100000);
        IFRIT_PYRO_RANGE = b.comment("Reach in blocks of the Pyrokinesis.").defineInRange("pyrokinesisRange", 24.0, 4.0, 128.0);
        b.pop();
        b.comment("The Automaton Creator, his machines and the Clockwork Foundry").push("automaton");
        AUTOMATON_ENABLED = b.comment("The Automaton Creator wakes when someone comes near. When off, he sleeps on until he is hit.").define("enabled", true);
        AUTOMATON_CREATOR_HEALTH = b.comment("Max health of the Automaton Creator.").defineInRange("creatorHealth", 500.0, 1.0, 1024.0);
        b.pop();
        UNICORN_ENABLED = toggle(b, "unicorn", "Unicorns");

        SPEC = b.build();
    }

    private static ModConfigSpec.BooleanValue toggle(ModConfigSpec.Builder b, String name, String comment) {
        b.comment(comment).push(name);
        ModConfigSpec.BooleanValue value = b.define("enabled", true);
        b.pop();
        return value;
    }

    /** Reads a config value, or the default before the config file is loaded (e.g. during registration). */
    public static double get(ModConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean get(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private LegendsConfig() {
    }
}
