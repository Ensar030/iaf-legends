package dev.ohnelags.iaflegends.goblin;

import net.minecraft.world.item.DyeColor;

/**
 * The goblin tribes. Forest tribes live in camps of spruce and moss, cave tribes in warrens under the hills.
 * Every goblin belongs to exactly one; goblins of different tribes are at war.
 */
public enum GoblinTribe {
    MOSSCLAW(false, DyeColor.GREEN, "6B8F3A"),
    THORNSPEAR(false, DyeColor.BROWN, "8A5A2B"),
    REDCAP(false, DyeColor.RED, "B03030"),
    DEEPDELVER(true, DyeColor.GRAY, "6A7480"),
    GLOOMTOOTH(true, DyeColor.PURPLE, "7A4FA0"),
    IRONJAW(true, DyeColor.CYAN, "3F8FA0");

    public final boolean cave;
    public final DyeColor banner;
    /** The colour of the tribe's clothes, as a hex RGB string (used by the texture tool). */
    public final String cloth;

    GoblinTribe(boolean cave, DyeColor banner, String cloth) {
        this.cave = cave;
        this.banner = banner;
        this.cloth = cloth;
    }

    /** Resolves a stored id; -1 (unassigned) and anything out of range give null. */
    public static GoblinTribe byId(int id) {
        GoblinTribe[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }

    /** A tribe of the given kind, picked by {@code roll} (any non-negative number). */
    public static GoblinTribe pick(boolean cave, int roll) {
        int per = 3;
        return values()[(cave ? per : 0) + Math.floorMod(roll, per)];
    }

    /** True if goblins of these two tribes fight. Unassigned goblins (-1) fight nobody. */
    public static boolean atWar(int a, int b) {
        return a >= 0 && b >= 0 && a != b;
    }
}
