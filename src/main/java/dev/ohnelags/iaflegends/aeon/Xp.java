package dev.ohnelags.iaflegends.aeon;

import net.minecraft.world.entity.player.Player;

/**
 * Experience in points instead of levels: a level of a high player holds far more points than one of a low player, so a
 * price in levels is cheap for the rich. The configured prices are still given in "levels", but they are paid in the
 * points those levels take from zero, the same for everybody.
 */
public final class Xp {
    private Xp() {
    }

    /** Points needed to reach {@code level} from zero. */
    public static int pointsForLevels(int level) {
        if (level <= 0) {
            return 0;
        }
        if (level <= 16) {
            return level * level + 6 * level;
        }
        if (level <= 31) {
            return (int) (2.5 * level * level - 40.5 * level + 360);
        }
        return (int) (4.5 * level * level - 162.5 * level + 2220);
    }

    /** Points the player owns right now. */
    public static int points(Player player) {
        return pointsForLevels(player.experienceLevel) + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }

    public static void pay(Player player, int points) {
        player.giveExperiencePoints(-points);
    }
}
