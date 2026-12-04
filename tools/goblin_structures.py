"""Builds the goblin structures: one forest camp and one cave warren per tribe (the tribe decides colours and goblins).

Usage: python -I tools/goblin_structures.py <resources dir>
Writes data/iaf_legends/structure/goblin_camp_{0,1,2}.nbt and goblin_warren_{3,4,5}.nbt
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import nbt  # noqa: E402
from build_structures import Template, S  # noqa: E402

FOREST_WOOL = {0: "green", 1: "brown", 2: "red"}
CAVE_WOOL = {3: "gray", 4: "purple", 5: "cyan"}
INT = nbt.INT


def goblin(t, x, y, z, tribe, role, cave, yaw=0.0):
    t.entity(x, y, z, "iaf_legends:cave_goblin" if cave else "iaf_legends:forest_goblin", yaw,
             {"Tribe": nbt.Tag(INT, tribe), "Role": nbt.Tag(INT, role)})


def mounted(t, x, y, z, tribe, mount, cave, yaw=0.0):
    """A mount with a goblin on it. Template entities lose their passengers, so the goblin climbs on by itself (SeekMount)."""
    t.entity(x, y, z, mount, yaw)
    t.entity(x, y, z, "iaf_legends:cave_goblin" if cave else "iaf_legends:forest_goblin", yaw,
             {"Tribe": nbt.Tag(INT, tribe), "Role": nbt.Tag(INT, 0), "SeekMount": nbt.Tag(nbt.BYTE, 1)})


def banner(t, x, y, z, wool, rotation=0):
    patterns = nbt.TagList(nbt.COMPOUND, [nbt.Compound(color="black", pattern="iaf_legends:goblin")])
    t.set(x, y, z, S + wool + "_banner", {"rotation": str(rotation)}, nbt.Compound(id="minecraft:banner", patterns=patterns))


def forest_camp(tribe: int) -> Template:
    n = 31
    t = Template(n, 28, n)
    c = n // 2
    wool = FOREST_WOOL[tribe]
    rnd = [tribe * 7919 + 13]

    def rand():
        rnd[0] = (rnd[0] * 1103515245 + 12345) & 0x7FFFFFFF
        return rnd[0] / 0x7FFFFFFF

    def dist(x, z):
        return math.hypot(x - c, z - c)

    for x in range(n):
        for z in range(n):
            if dist(x, z) <= 15.4:
                t.set(x, 0, z, S + "dirt")
                # not dirt, coarse dirt, podzol or grass: those would let the world generation grow trees inside the camp afterwards
                t.set(x, 1, z, S + ("gravel" if rand() < 0.4 else "dirt_path" if rand() < 0.6 else "packed_mud"))
    # palisade with a south gate
    post = {}
    for x in range(n):
        for z in range(n):
            if 13.6 <= dist(x, z) <= 14.6 and not (abs(x - c) <= 1 and z > c):
                top = 6 + int(rand() * 2)
                for y in range(2, top):
                    t.set(x, y, z, S + "spruce_log", {"axis": "y"})
                post[(x, z)] = top
    for k in range(8):
        a = k * math.pi / 4
        x, z = int(round(c + math.cos(a) * 14)), int(round(c + math.sin(a) * 14))
        if (x, z) in post:  # only on top of a post, never in the air
            t.set(x, post[(x, z)], z, S + "torch")
    # four huts
    for hx, hz in ((6, 6), (20, 6), (6, 20), (20, 20)):
        t.hollow(hx, 2, hz, hx + 4, 5, hz + 4, S + "spruce_planks")
        t.fill(hx - 1, 6, hz - 1, hx + 5, 6, hz + 5, S + "spruce_slab", {"type": "bottom", "waterlogged": "false"})
        t.fill(hx, 7, hz, hx + 4, 7, hz + 4, S + "spruce_slab", {"type": "bottom", "waterlogged": "false"})
        door_x = hx + 2
        door_z = hz + 4 if hz < c else hz
        t.fill(door_x, 2, door_z, door_x, 3, door_z, S + "air")
        t.set(hx + 1, 2, hz + 1, S + "hay_block", {"axis": "y"})
        t.set(hx + 3, 2, hz + 1, S + "hay_block", {"axis": "y"})
    # the chief's tent: coloured wool, open to the south
    t.hollow(11, 2, 8, 19, 5, 14, S + wool + "_wool")
    for k in range(4):
        t.fill(11 + k, 6 + k, 8 + k, 19 - k, 6 + k, 14 - k, S + wool + "_wool")
    t.fill(14, 2, 14, 16, 4, 14, S + "air")
    t.fill(12, 2, 9, 18, 2, 13, S + "red_carpet")
    t.chest(12, 2, 9, "iaf_legends:chest/goblin_camp", "south")
    t.chest(18, 2, 9, "iaf_legends:chest/goblin_camp", "south")
    # totem pole, banner and fire
    for y in range(2, 9):
        t.set(c, y, 21, S + "spruce_log", {"axis": "y"})
    t.set(c, 9, 21, S + "carved_pumpkin", {"facing": "south"})
    banner(t, c + 2, 2, 21, wool, 0)
    banner(t, c - 2, 2, 21, wool, 0)
    t.set(c, 2, 18, S + "campfire", {"facing": "south", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    t.chest(c + 4, 2, 17, "iaf_legends:chest/goblin_camp", "west")
    # the tribe
    t.entity(c + 0.5, 2.1, 11.5, "iaf_legends:goblin_chief", 0.0, {"Tribe": nbt.Tag(INT, tribe)})
    roles = (0, 0, 1, 2, 0, 1)
    for i, (x, z) in enumerate(((8.5, 9.5), (22.5, 9.5), (8.5, 23.5), (22.5, 23.5), (15.5, 16.5), (12.5, 19.5))):
        goblin(t, x, 2.0, z, tribe, roles[i], False)
    mounted(t, 10.5, 2.0, 17.5, tribe, "minecraft:wolf", False)
    mounted(t, 20.5, 2.0, 17.5, tribe, "minecraft:wolf", False)
    t.entity(25.5, 2.0, 15.5, "iceandfire:troll", 90.0)
    # clear trees and undergrowth inside the walls
    t.clear_unset(lambda x, y, z: (y >= 2 and dist(x, z) <= 13.5) or (y >= 2 and dist(x, z) <= 15.6 and y >= 8) or (y >= 2 and dist(x, z) <= 15.4))
    return t


def cave_warren(tribe: int) -> Template:
    n = 29
    height = 44
    t = Template(n, height, n)
    c = n // 2
    wool = CAVE_WOOL[tribe]
    rnd = [tribe * 104729 + 7]

    def rand():
        rnd[0] = (rnd[0] * 1103515245 + 12345) & 0x7FFFFFFF
        return rnd[0] / 0x7FFFFFFF

    def dist(x, z):
        return math.hypot(x - c, z - c)

    shell = [S + "stone", S + "cobblestone", S + "mossy_cobblestone", S + "andesite"]
    for x in range(n):
        for z in range(n):
            d = dist(x, z)
            if d <= 14.0:
                for y in range(0, 13):
                    inside = d <= 12.6 and 1 <= y <= 10
                    if inside:
                        continue
                    if y == 12 and d > 12.0:
                        pass
                    t.set(x, y, z, shell[int(rand() * 4) % 4])
                if d <= 12.6:
                    t.set(x, 0, z, S + "cobblestone")
                    for y in range(1, 11):
                        t.set(x, y, z, S + "air")
    # pillars, lanterns, webs, hay
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        x, z = int(round(c + math.cos(a) * 8)), int(round(c + math.sin(a) * 8))
        t.fill(x, 1, z, x, 10, z, S + "stone_bricks")
        t.set(x, 5, z + 1 if z <= c else z - 1, S + "lantern", {"hanging": "false", "waterlogged": "false"})
    for x, z in ((3, 14), (25, 14), (14, 3)):
        t.set(x, 10, z, S + "cobweb")
    for x, z in ((8, 20), (10, 22), (18, 22), (20, 20)):
        t.set(x, 1, z, S + "hay_block", {"axis": "y"})
    # the throne of the King, on a dais at the north end, with the tribe's banners
    t.fill(11, 1, 4, 17, 1, 7, S + "stone_bricks")
    t.fill(12, 2, 5, 16, 2, 7, S + "gold_block")
    t.set(c, 3, 5, S + "stone_brick_stairs", {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    t.fill(c, 3, 4, c, 6, 4, S + "stone_bricks")
    t.fill(10, 1, 9, 18, 1, 20, S + wool + "_carpet")
    banner(t, 10, 4, 4, wool, 8)
    banner(t, 18, 4, 4, wool, 8)
    t.chest(12, 1, 4, "iaf_legends:chest/goblin_warren", "south")
    t.chest(16, 1, 4, "iaf_legends:chest/goblin_warren", "south")
    t.chest(4, 1, 14, "iaf_legends:chest/goblin_warren", "east")
    t.chest(24, 1, 14, "iaf_legends:chest/goblin_warren", "west")
    # the shaft to the surface (the template is placed so that its top floor lies at the surface)
    t.fill(c - 2, 1, c - 2, c + 2, 1, c - 2, S + "stone_bricks")
    t.fill(c, 1, c - 2, c, 10, c - 2, S + "stone_bricks")   # a pillar to hang the first ladders on
    for y in range(1, 11):
        t.set(c, y, c - 1, S + "ladder", {"facing": "south", "waterlogged": "false"})
    for y in range(11, 38):
        t.fill(c - 2, y, c - 2, c + 2, y, c + 2, S + "stone_bricks")
        t.fill(c - 1, y, c - 1, c + 1, y, c + 1, S + "air")
        t.set(c, y, c - 1, S + "ladder", {"facing": "south", "waterlogged": "false"})
    # the entrance hut on the surface
    t.fill(c - 3, 37, c - 3, c + 3, 37, c + 3, S + "cobblestone")
    t.hollow(c - 3, 38, c - 3, c + 3, 41, c + 3, S + "spruce_planks")
    t.fill(c - 3, 42, c - 3, c + 3, 42, c + 3, S + "spruce_slab", {"type": "bottom", "waterlogged": "false"})
    t.fill(c - 1, 38, c + 3, c + 1, 39, c + 3, S + "air")
    t.fill(c - 1, 37, c - 1, c + 1, 37, c + 1, S + "air")
    t.set(c, 37, c - 1, S + "ladder", {"facing": "south", "waterlogged": "false"})
    t.set(c, 38, c - 2, S + "stone_bricks")
    t.set(c, 38, c - 1, S + "ladder", {"facing": "south", "waterlogged": "false"})
    banner(t, c + 2, 38, c + 2, wool, 0)
    # the tribe
    t.entity(c + 0.5, 3.0, 6.5, "iaf_legends:goblin_king", 0.0, {"Tribe": nbt.Tag(INT, tribe)})
    roles = (0, 0, 1, 2, 0, 1, 0)
    for i, (x, z) in enumerate(((9.5, 12.5), (19.5, 12.5), (7.5, 17.5), (21.5, 17.5), (14.5, 12.5), (12.5, 21.5), (16.5, 21.5))):
        goblin(t, x, 1.0, z, tribe, roles[i], True)
    mounted(t, 9.5, 1.0, 20.5, tribe, "minecraft:spider", True)
    mounted(t, 19.5, 1.0, 20.5, tribe, "minecraft:spider", True)
    return t


def main(resources: Path):
    out = resources / "data" / "iaf_legends" / "structure"
    for tribe in (0, 1, 2):
        forest_camp(tribe).save(out / f"goblin_camp_{tribe}.nbt")
    for tribe in (3, 4, 5):
        cave_warren(tribe).save(out / f"goblin_warren_{tribe}.nbt")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
