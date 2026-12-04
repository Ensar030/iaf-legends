"""Builds the Clockwork Foundry: a walled yard and a copper-and-stone hall in the desert, with the sleeping Automaton Creator on a dais.

Usage: python -I tools/automaton_structures.py <resources dir>
Writes data/iaf_legends/structure/clockwork_foundry.nbt

The floor of the template is at y=1 (y=0 is solid foundation); the worldgen projects the template so that this floor is the surface.
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import nbt  # noqa: E402
from build_structures import Template, S  # noqa: E402

N, HEIGHT = 33, 24
FLOOR = 1
X0, X1, Z0, Z1 = 5, 27, 5, 21        # the hall
CX = 16
WALL_TOP, ROOF = 9, 10


def foundry() -> Template:
    t = Template(N, HEIGHT, N)
    rnd = [0x2B7E1516]

    def rand():
        rnd[0] = (rnd[0] * 1103515245 + 12345) & 0x7FFFFFFF
        return rnd[0] / 0x7FFFFFFF

    def pick(options):
        return options[int(rand() * len(options)) % len(options)]

    # foundation and yard
    plates = [S + "polished_andesite", S + "stone_bricks", S + "cracked_stone_bricks", S + "smooth_stone", S + "polished_andesite"]
    for x in range(2, 31):
        for z in range(2, 31):
            t.set(x, 0, z, S + "cobblestone")
            t.set(x, FLOOR, z, pick(plates))
    # the fence around the yard, open at the south gate
    for x in range(2, 31):
        for z in range(2, 31):
            edge = x in (2, 30) or z in (2, 30)
            if edge and not (z == 30 and abs(x - CX) <= 2):
                post = (x + z) % 4 == 0
                for y in range(FLOOR + 1, FLOOR + 4):
                    t.set(x, y, z, S + "stone_bricks" if post else S + "iron_bars",
                          None if post else {"north": "false", "south": "false", "east": "false", "west": "false", "waterlogged": "false"})
    # the hall: stone base, copper above
    skin = [S + "waxed_weathered_cut_copper", S + "waxed_oxidized_cut_copper", S + "waxed_weathered_cut_copper", S + "stone_bricks"]
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            on_wall = x in (X0, X1) or z in (Z0, Z1)
            for y in range(FLOOR + 1, WALL_TOP + 1):
                if on_wall:
                    pillar = (x - X0) % 6 == 0 or (z - Z0) % 8 == 0
                    t.set(x, y, z, S + "polished_andesite" if pillar else (S + "stone_bricks" if y <= FLOOR + 2 else pick(skin)))
                else:
                    t.set(x, y, z, S + "air")
            t.set(x, FLOOR, z, S + ("smooth_stone" if (x + z) % 2 else "polished_andesite"))
            t.set(x, ROOF, z, S + "waxed_weathered_cut_copper" if not on_wall else S + "waxed_cut_copper_slab",
                  None if not on_wall else {"type": "bottom", "waterlogged": "false"})
    # the gate in the south wall and windows in the side walls
    for x in range(CX - 2, CX + 3):
        for y in range(FLOOR + 1, FLOOR + 5):
            t.set(x, y, Z1, S + "air")
        t.set(x, FLOOR + 5, Z1, S + "iron_block")
    for z in (9, 10, 16, 17):
        for y in (6, 7):
            t.set(X0, y, z, S + "glass")
            t.set(X1, y, z, S + "glass")
    # the dais with the Creator's place
    for x in range(CX - 5, CX + 6):
        for z in range(13 - 5, 13 + 6):
            d = math.hypot(x - CX, z - 13)
            if d <= 5.4:
                t.set(x, FLOOR + 1, z, S + ("chiseled_stone_bricks" if d > 4.0 else "smooth_stone"))
            if d <= 4.2 and rand() < 0.2:
                t.set(x, FLOOR + 1, z, S + "iron_block")
    # the workshop along the north wall
    row = [S + "blast_furnace", S + "smithing_table", S + "anvil", S + "grindstone", S + "blast_furnace", S + "smithing_table",
           S + "cauldron", S + "anvil", S + "blast_furnace"]
    for i, block in enumerate(row):
        x = 7 + i * 2
        props = None
        if block.endswith("blast_furnace"):
            props = {"facing": "south", "lit": "false"}
        elif block.endswith("anvil"):
            props = {"facing": "east"}
        elif block.endswith("grindstone"):
            props = {"face": "floor", "facing": "south"}
        elif block.endswith("cauldron"):
            props = None
        t.set(x, FLOOR + 1, Z0 + 1, block, props)
    for x in range(X0 + 1, X1):                                  # rails of the assembly line
        if abs(x - CX) > 6:
            t.set(x, FLOOR + 1, 8, S + "rail", {"shape": "east_west", "waterlogged": "false"})
            t.set(x, FLOOR + 1, 18, S + "rail", {"shape": "east_west", "waterlogged": "false"})
    for x in (X0 + 2, X1 - 2):
        t.set(x, FLOOR + 1, 13, S + "piston", {"extended": "false", "facing": "up"})
    # lanterns from the roof
    for x in range(X0 + 3, X1, 5):
        for z in (Z0 + 3, Z1 - 3):
            t.set(x, WALL_TOP, z, S + "lantern", {"hanging": "true", "waterlogged": "false"})
    t.set(CX, WALL_TOP, 13, S + "lantern", {"hanging": "true", "waterlogged": "false"})
    # the four smokestacks
    for sx, sz in [(X0 - 1, Z0 - 1), (X1 + 1, Z0 - 1), (X0 - 1, Z1 + 1), (X1 + 1, Z1 + 1)]:
        for y in range(FLOOR + 1, 20):
            t.set(sx, y, sz, S + "bricks" if y % 5 else S + "waxed_oxidized_cut_copper")
        t.set(sx, 20, sz, S + "campfire", {"facing": "north", "lit": "true", "signal_fire": "false", "waterlogged": "false"})
    # the spoils
    t.chest(7, FLOOR + 1, Z1 - 1, "iaf_legends:chest/clockwork_foundry", "north")
    t.chest(X1 - 2, FLOOR + 1, Z1 - 1, "iaf_legends:chest/clockwork_foundry", "north")
    t.chest(X0 + 1, FLOOR + 1, 13, "iaf_legends:chest/clockwork_foundry", "east")
    # the sleeper and his machines
    off = nbt.Tag(nbt.BYTE, 1)
    t.entity(CX + 0.5, FLOOR + 2, 13.5, "iaf_legends:automaton_creator", 0.0, {"Dormant": off, "NoAI": off})
    for x, z, kind in [(13.5, 25.5, "barb_wheel"), (19.5, 25.5, "barb_wheel"), (9.5, 11.5, "bladeseeker"),
                       (23.5, 11.5, "bladeseeker"), (CX + 0.5, 18.5, "bladeseeker")]:
        t.entity(x, FLOOR + 1, z, "iaf_legends:" + kind, 0.0)
    # open air over the yard and the hall, wherever the dunes were
    t.clear_unset(lambda x, y, z: y > FLOOR and 1 <= x <= 31 and 1 <= z <= 31)
    return t


def main(resources: Path):
    foundry().save(resources / "data" / "iaf_legends" / "structure" / "clockwork_foundry.nbt")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
