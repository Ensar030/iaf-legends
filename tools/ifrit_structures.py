"""Builds the Ifrit's sanctum: a basalt island in the Nether with a lava moat, eight fire pillars and the altar of the ritual.

Usage: python -I tools/ifrit_structures.py <resources dir>
Writes data/iaf_legends/structure/ifrit_sanctum.nbt

The island stands on its own legs: a solid cone below the platform (it must not float over the lava sea) and explicit air
over the arena (so a placement that is buried in the Nether's rock still clears the arena).
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import nbt  # noqa: E402
from build_structures import Template, S  # noqa: E402

N, HEIGHT = 33, 26
PLATFORM = 8   # y of the walkable surface


def sanctum() -> Template:
    t = Template(N, HEIGHT, N)
    c = N // 2
    rnd = [0x1F3D5B79]

    def rand():
        rnd[0] = (rnd[0] * 1103515245 + 12345) & 0x7FFFFFFF
        return rnd[0] / 0x7FFFFFFF

    def dist(x, z):
        return math.hypot(x - c, z - c)

    stones = [S + "blackstone", S + "basalt", S + "polished_basalt", S + "cobbled_deepslate", S + "magma_block", S + "blackstone"]
    # the legs: a cone, wide at the platform and narrower towards the bottom
    for y in range(PLATFORM):
        radius = 8.0 + 7.0 * y / PLATFORM
        for x in range(N):
            for z in range(N):
                if dist(x, z) <= radius:
                    t.set(x, y, z, stones[int(rand() * len(stones)) % len(stones)])
    # the platform
    bricks = [S + "polished_blackstone_bricks", S + "cracked_polished_blackstone_bricks", S + "polished_blackstone", S + "gilded_blackstone"]
    for x in range(N):
        for z in range(N):
            d = dist(x, z)
            if d <= 15.0:
                t.set(x, PLATFORM, z, bricks[int(rand() * 3) % 3] if rand() > 0.04 else bricks[3])
            if d <= 15.0 and d > 13.6:
                t.set(x, PLATFORM + 1, z, S + "blackstone_wall" if rand() > 0.35 else S + "air")
    # the moat of lava, with four bridges
    for x in range(N):
        for z in range(N):
            d = dist(x, z)
            if 9.0 <= d <= 11.4 and min(abs(x - c), abs(z - c)) > 1:
                t.set(x, PLATFORM, z, S + "lava", {"level": "0"})
                t.set(x, PLATFORM - 1, z, S + "blackstone")
    # the dais and the altar
    for x in range(N):
        for z in range(N):
            d = dist(x, z)
            if d <= 3.6:
                t.set(x, PLATFORM, z, S + "chiseled_polished_blackstone")
            if d <= 2.2:
                t.set(x, PLATFORM + 1, z, S + "polished_blackstone_brick_slab", {"type": "bottom", "waterlogged": "false"})
    t.set(c, PLATFORM + 1, c, "iaf_legends:ifrit_altar")
    # eight pillars with fires on top
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        px, pz = int(round(c + math.cos(a) * 6.6)), int(round(c + math.sin(a) * 6.6))
        for y in range(PLATFORM + 1, PLATFORM + 6):
            t.set(px, y, pz, S + "polished_blackstone_bricks" if y < PLATFORM + 5 else S + "chiseled_polished_blackstone")
        t.set(px, PLATFORM + 6, pz, S + "netherrack")
        t.set(px, PLATFORM + 7, pz, S + "fire", {"age": "0", "north": "false", "south": "false", "east": "false", "west": "false", "up": "false"})
    # the spoils of those who tried before
    t.chest(c + 5, PLATFORM + 1, c - 5, "iaf_legends:chest/ifrit_sanctum", "south")
    t.chest(c - 5, PLATFORM + 1, c + 5, "iaf_legends:chest/ifrit_sanctum", "north")
    # the arena is open air up to the roof of the template, wherever the rock of the Nether was
    t.clear_unset(lambda x, y, z: y > PLATFORM and dist(x, z) <= 15.5)
    return t


def main(resources: Path):
    sanctum().save(resources / "data" / "iaf_legends" / "structure" / "ifrit_sanctum.nbt")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
