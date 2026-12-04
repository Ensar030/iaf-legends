"""Builds the Dreadlands structure templates (NBT) of Ice and Fire: Legends.

Usage: python -I tools/build_structures.py <resources dir>
Writes data/iaf_legends/structure/{dread_citadel,lich_spire,frozen_crypt}.nbt
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import nbt  # noqa: E402

DATA_VERSION = 3955  # 1.21.1
I, S = "iceandfire:", "minecraft:"
UNBREAKABLE = {"unbreakable": "true"}


class Template:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.blocks = {}
        self.block_nbt = {}
        self.entities = []
        self.palette = []
        self.palette_index = {}

    def state(self, name, props=None):
        key = (name, tuple(sorted((props or {}).items())))
        if key not in self.palette_index:
            entry = nbt.Compound(Name=name)
            if props:
                entry["Properties"] = nbt.Compound(**{k: str(v) for k, v in props.items()})
            self.palette_index[key] = len(self.palette)
            self.palette.append(entry)
        return self.palette_index[key]

    def set(self, x, y, z, name, props=None, block_nbt=None):
        sx, sy, sz = self.size
        if 0 <= x < sx and 0 <= y < sy and 0 <= z < sz:
            self.blocks[(x, y, z)] = self.state(name, props)
            if block_nbt is not None:
                self.block_nbt[(x, y, z)] = block_nbt
            else:
                self.block_nbt.pop((x, y, z), None)

    def fill(self, x0, y0, z0, x1, y1, z1, name, props=None):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, name, props)

    def hollow(self, x0, y0, z0, x1, y1, z1, name, props=None, inside="minecraft:air"):
        self.fill(x0, y0, z0, x1, y1, z1, name, props)
        self.fill(x0 + 1, y0, z0 + 1, x1 - 1, y1, z1 - 1, inside)

    def chest(self, x, y, z, loot, facing="south"):
        self.set(x, y, z, S + "chest", {"facing": facing, "type": "single", "waterlogged": "false"},
                 nbt.Compound(LootTable=loot, id="minecraft:chest"))

    def spawner(self, x, y, z, entity):
        data = nbt.Compound(entity=nbt.Compound(id=entity))
        self.set(x, y, z, S + "spawner", None, nbt.Compound(id="minecraft:mob_spawner", SpawnData=data,
                                                            Delay=nbt.Tag(nbt.SHORT, 20)))

    def entity(self, x, y, z, entity_id, yaw=0.0, extra=None):
        data = nbt.Compound(id=entity_id, PersistenceRequired=nbt.Tag(nbt.BYTE, 1),
                            Rotation=nbt.TagList(nbt.FLOAT, [nbt.Tag(nbt.FLOAT, yaw), nbt.Tag(nbt.FLOAT, 0.0)]))
        if extra:
            data.update(extra)
        self.entities.append(nbt.Compound(
            pos=nbt.TagList(nbt.DOUBLE, [nbt.Tag(nbt.DOUBLE, x), nbt.Tag(nbt.DOUBLE, y), nbt.Tag(nbt.DOUBLE, z)]),
            blockPos=nbt.TagList(nbt.INT, [nbt.Tag(nbt.INT, int(math.floor(x))), nbt.Tag(nbt.INT, int(math.floor(y))),
                                           nbt.Tag(nbt.INT, int(math.floor(z)))]),
            nbt=data))

    def clear_unset(self, predicate=lambda x, y, z: True):
        """Fills every unset position (matching the predicate) with air, so terrain is cleared there."""
        sx, sy, sz = self.size
        for x in range(sx):
            for y in range(sy):
                for z in range(sz):
                    if (x, y, z) not in self.blocks and predicate(x, y, z):
                        self.set(x, y, z, S + "air")

    def save(self, path: Path):
        blocks = nbt.TagList(nbt.COMPOUND)
        for (x, y, z), state in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
            entry = nbt.Compound(pos=nbt.TagList(nbt.INT, [nbt.Tag(nbt.INT, x), nbt.Tag(nbt.INT, y), nbt.Tag(nbt.INT, z)]),
                                 state=nbt.Tag(nbt.INT, state))
            if (x, y, z) in self.block_nbt:
                entry["nbt"] = self.block_nbt[(x, y, z)]
            blocks.append(entry)
        root = nbt.Compound(
            DataVersion=nbt.Tag(nbt.INT, DATA_VERSION),
            size=nbt.TagList(nbt.INT, [nbt.Tag(nbt.INT, v) for v in self.size]),
            palette=nbt.TagList(nbt.COMPOUND, self.palette),
            blocks=blocks,
            entities=nbt.TagList(nbt.COMPOUND, self.entities),
        )
        path.parent.mkdir(parents=True, exist_ok=True)
        nbt.save(path, root)
        print(f"{path.name}: {len(self.blocks)} blocks, {len(self.palette)} states, {len(self.entities)} entities")


BRICK = (I + "dread_stone_bricks", UNBREAKABLE)
CHISELED = (I + "dread_stone_bricks_chiseled", UNBREAKABLE)
TILE = (I + "dread_stone_tile", None)
CRACKED = (I + "dread_stone_bricks_cracked", UNBREAKABLE)
TORCH = (I + "dread_torch", None)


MOSSY = (I + "dread_stone_bricks_mossy", UNBREAKABLE)
FACE = (I + "dread_stone_face", None)
PLANKS = (I + "dreadwood_planks", None)
LOG = (I + "dreadwood_log", {"axis": "y"})
SLAB = (I + "dread_stone_slab", {"type": "bottom", "waterlogged": "false"})
CITADEL_LOOT = "iaf_legends:chest/dread_citadel"
BARRACKS_LOOT = "iaf_legends:chest/lich_spire"


def stairs(facing, half="bottom"):
    return I + "dread_stone_stairs", {"facing": facing, "half": half, "shape": "straight", "waterlogged": "false"}


def wall_block(x, y, z):
    """Weathered masonry: mostly bricks, some cracked and mossy ones."""
    h = (x * 73856093 ^ y * 19349663 ^ z * 83492791) % 23
    return CRACKED if h < 3 else MOSSY if h < 4 else BRICK


class Castle(Template):
    """Helpers for the Dread Queen's castle."""

    def masonry(self, x0, y0, z0, x1, y1, z1):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, *wall_block(x, y, z))

    def crenellate(self, x0, y, z0, x1, z1, edge_only=True):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                if (edge or not edge_only) and (x + z) % 2 == 0:
                    self.set(x, y, z, *BRICK)

    def ladder(self, x, z, y0, y1, facing):
        for y in range(y0, y1 + 1):
            self.set(x, y, z, S + "ladder", {"facing": facing, "waterlogged": "false"})

    def banner(self, x, y, z, facing, color="black", pattern_color="light_blue"):
        patterns = nbt.TagList(nbt.COMPOUND, [nbt.Compound(color=pattern_color, pattern="iceandfire:dread")])
        self.set(x, y, z, S + f"{color}_wall_banner", {"facing": facing}, nbt.Compound(id="minecraft:banner", patterns=patterns))

    def round_tower(self, cx, cz, r, top, floors, doors, loot=None):
        """Hollow round tower: walls up to `top`, wooden floors, a ladder, a crenellated roof."""
        inner = []
        for x in range(cx - r, cx + r + 1):
            for z in range(cz - r, cz + r + 1):
                d = math.hypot(x - cx, z - cz)
                if d > r + 0.3:
                    continue
                self.set(x, 0, z, *BRICK)
                if d > r - 1.2:
                    self.masonry(x, 1, z, x, top, z)
                    if (x + z) % 2 == 0:
                        self.set(x, top + 1, z, *BRICK)
                else:
                    inner.append((x, z))
                    for y in range(1, top):
                        self.set(x, y, z, S + "air")
                    self.set(x, top, z, *TILE)
                    for fy in floors:
                        self.set(x, fy, z, *PLANKS)
        lx, lz = cx, cz - r + 2
        for fy in list(floors) + [top]:
            self.set(lx, fy, lz, S + "air")
        self.ladder(lx, lz, 1, top, "south")
        # arrow slits
        for y in range(4, top - 1, 6):
            for dx, dz in ((r - 0.5, 0), (-r + 0.5, 0), (0, r - 0.5)):
                self.set(int(round(cx + dx)), y, int(round(cz + dz)), S + "air")
        for (dx, dz, y) in doors:
            for h in (0, 1):
                self.set(cx + dx, y + h, cz + dz, S + "air")
        self.set(cx, top + 1, cz, *TORCH)
        if loot:
            self.chest(cx + 1, 1, cz + 1, loot)
        return inner

    def square_tower(self, x0, z0, size, top, floors, doors, loot=None):
        x1, z1 = x0 + size - 1, z0 + size - 1
        self.fill(x0, 0, z0, x1, 0, z1, *BRICK)
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1):
                    self.masonry(x, 1, z, x, top, z)
                else:
                    for y in range(1, top):
                        self.set(x, y, z, S + "air")
                    self.set(x, top, z, *TILE)
                    for fy in floors:
                        self.set(x, fy, z, *PLANKS)
        for x in (x0, x1):
            self.fill(x, 1, z0, x, top, z0, *CHISELED)
            self.fill(x, 1, z1, x, top, z1, *CHISELED)
        self.crenellate(x0, top + 1, z0, x1, z1)
        lx, lz = x0 + 1, z0 + 1
        for fy in list(floors) + [top]:
            self.set(lx, fy, lz, S + "air")
        self.ladder(lx, lz, 1, top, "south")
        for (x, z, y) in doors:
            for h in (0, 1):
                self.set(x, y + h, z, S + "air")
        self.set(x0 + size // 2, top + 1, z0 + size // 2, *TORCH)
        if loot:
            self.chest(x1 - 1, 1, z1 - 1, loot)


def citadel() -> Template:
    """
    The Dread Queen's castle (97 x 48 x 97, gate to the south = +Z).
    Outer curtain wall with eight towers and a gatehouse; an outer bailey with barracks, stables and a graveyard;
    an inner wall with four towers; inside, the open throne plaza (room for Black Frost to fly) before a tall keep.
    """
    N = 97
    t = Castle(N, 48, N)
    rnd = __import__("random").Random(1919)

    # ground: foundation everywhere, frozen courtyard paving
    t.fill(0, 0, 0, N - 1, 0, N - 1, *BRICK)
    for x in range(3, N - 3):
        for z in range(3, N - 3):
            r = rnd.random()
            t.set(x, 0, z, *(TILE if r < 0.55 else (S + "packed_ice", None) if r < 0.65 else (S + "snow_block", None) if r < 0.85 else BRICK))

    # --- outer curtain wall: 3 thick, walkway at y 14, crenellations ---
    for x in range(N):
        for z in range(N):
            if x < 3 or x > N - 4 or z < 3 or z > N - 4:
                t.masonry(x, 1, z, x, 14, z)
                if (x in (0, N - 1) or z in (0, N - 1)) and (x + z) % 2 == 0:
                    t.set(x, 15, z, *BRICK)
    # banners on the inside of the curtain wall
    for i in range(14, N - 14, 12):
        t.banner(i, 10, 3, "south")
        if not 40 <= i <= 56:
            t.banner(i, 10, N - 4, "north")
        t.banner(3, 10, i, "east")
        t.banner(N - 4, 10, i, "west")

    # --- towers on the curtain wall ---
    for cx, cz in ((6, 6), (N - 7, 6), (6, N - 7), (N - 7, N - 7)):
        inward_x = 1 if cx < N // 2 else -1
        inward_z = 1 if cz < N // 2 else -1
        t.round_tower(cx, cz, 7, 26, (8, 14, 20),
                      doors=[(6 * inward_x, 0, 1), (0, 6 * inward_z, 1), (6 * inward_x, 0, 15), (0, 6 * inward_z, 15),
                             (-6 * inward_x, 0, 15), (0, -6 * inward_z, 15)],
                      loot=CITADEL_LOOT)
    for cx, cz, door in ((5, 48, (5, 0, 1)), (N - 6, 48, (-5, 0, 1)), (48, 5, (0, 5, 1))):
        t.round_tower(cx, cz, 6, 22, (8, 14), doors=[door, (0, 5, 15), (0, -5, 15), (5, 0, 15), (-5, 0, 15)])

    # --- gatehouse (south) ---
    gz = N - 9
    t.square_tower(38, gz, 8, 24, (8, 15), doors=[(45, gz + 3, 1)], loot=None)
    t.square_tower(51, gz, 8, 24, (8, 15), doors=[(51, gz + 3, 1)], loot=None)
    t.masonry(46, 9, gz, 50, 15, N - 1)
    t.crenellate(46, 16, gz, 50, N - 1)
    for x in range(46, 51):
        for z in range(gz, N):
            for y in range(1, 9):
                t.set(x, y, z, S + "air")
            t.set(x, 0, z, *CHISELED)
    # raised portcullis and arch
    for x in range(46, 51):
        t.set(x, 8, N - 2, S + "iron_bars", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
        t.set(x, 7, N - 2, S + "iron_bars", {"east": "true", "west": "true", "north": "false", "south": "false", "waterlogged": "false"})
    t.set(46, 8, gz, *stairs("east", "top"))
    t.set(50, 8, gz, *stairs("west", "top"))
    for x in (45, 51):
        t.set(x, 4, gz - 1, *TORCH)

    # --- outer bailey: barracks (west) ---
    bx0, bz0, bx1, bz1 = 9, 34, 21, 70
    t.masonry(bx0, 1, bz0, bx1, 7, bz1)
    for x in range(bx0 + 1, bx1):
        for z in range(bz0 + 1, bz1):
            for y in range(1, 7):
                t.set(x, y, z, S + "air")
            t.set(x, 0, z, *PLANKS)
    for x in range(bx0 - 1, bx1 + 2):
        for z in range(bz0 - 1, bz1 + 2):
            t.set(x, 8, z, *SLAB)
    for z in (44, 52, 60):
        t.fill(bx1, 1, z, bx1, 2, z, S + "air")  # doors to the bailey
        t.set(bx1, 4, z, S + "air")
    for z in range(bz0 + 2, bz1 - 1, 4):
        t.fill(bx0 + 1, 1, z, bx0 + 2, 1, z, *PLANKS)  # bunks
    t.spawner(15, 1, 42, "iceandfire:dread_knight")
    t.spawner(15, 1, 62, "iceandfire:dread_thrall")
    t.chest(bx0 + 1, 1, bz0 + 1, BARRACKS_LOOT, "east")
    t.chest(bx0 + 1, 1, bz1 - 1, BARRACKS_LOOT, "east")
    for z in (38, 50, 66):
        t.set(bx1 - 1, 3, z, *TORCH)

    # --- outer bailey: stables (east) with dread horses ---
    sx0, sz0, sx1, sz1 = 76, 30, 87, 52
    t.fill(sx0, 0, sz0, sx1, 0, sz1, S + "coarse_dirt")
    t.masonry(sx1, 1, sz0, sx1, 5, sz1)
    t.masonry(sx0, 1, sz0, sx1, 5, sz0)
    t.masonry(sx0, 1, sz1, sx1, 5, sz1)
    for x in range(sx0 - 1, sx1 + 1):
        for z in range(sz0, sz1 + 1):
            t.set(x, 6, z, *SLAB)
    for z in range(sz0 + 1, sz1):
        if z % 6 == 0:
            t.fill(sx0, 1, z, sx1 - 1, 1, z, S + "spruce_fence", None)
            t.set(sx0, 2, z, *LOG)
    for i, z in enumerate((33, 39, 45, 50)):
        t.entity(82.5, 1.0, z + 0.5, "iceandfire:dread_horse", 90.0)
    t.set(sx0 + 1, 1, sz0 + 1, S + "hay_block", {"axis": "y"})
    t.set(sx0 + 1, 1, sz1 - 1, S + "hay_block", {"axis": "y"})

    # --- outer bailey: graveyard (south-east) ---
    for x in range(70, 88):
        for z in range(60, 84):
            t.set(x, 0, z, S + "coarse_dirt" if rnd.random() < 0.7 else S + "podzol")
    for x in range(72, 87, 3):
        for z in range(62, 83, 4):
            t.set(x, 1, z, *(FACE if rnd.random() < 0.5 else CHISELED))
            t.set(x, 0, z + 1, S + "soul_soil")
    t.spawner(79, 1, 72, "iceandfire:dread_ghoul")
    t.fill(70, 1, 59, 88, 1, 59, *SLAB)

    # --- ice garden (south-west): frozen pond and ice spires ---
    for x in range(10, 30):
        for z in range(76, 88):
            if math.hypot(x - 20, (z - 82) * 1.6) < 9:
                t.set(x, 0, z, S + "blue_ice" if rnd.random() < 0.3 else S + "packed_ice")
    for x, z, h in ((14, 80, 6), (24, 84, 8), (19, 78, 4)):
        t.fill(x, 1, z, x, h, z, S + "packed_ice")
        t.set(x, h + 1, z, S + "blue_ice")

    # --- inner wall (2 thick, walkway at y 18) with four square towers ---
    ix0, iz0, ix1, iz1 = 24, 8, 72, 64
    for x in range(ix0, ix1 + 1):
        for z in range(iz0, iz1 + 1):
            if x < ix0 + 2 or x > ix1 - 2 or z < iz0 + 2 or z > iz1 - 2:
                t.masonry(x, 1, z, x, 18, z)
                if (x in (ix0, ix1) or z in (iz0, iz1)) and (x + z) % 2 == 0:
                    t.set(x, 19, z, *BRICK)
    for tx, tz in ((ix0 - 2, iz0 - 2), (ix1 - 4, iz0 - 2), (ix0 - 2, iz1 - 4), (ix1 - 4, iz1 - 4)):
        t.square_tower(tx, tz, 7, 24, (10, 18), doors=[(tx + 3, tz + 6 if tz < 30 else tz, 1)], loot=CITADEL_LOOT)
    # inner gate (south)
    for x in range(45, 52):
        for z in range(iz1 - 1, iz1 + 1):
            for y in range(1, 10):
                t.set(x, y, z, S + "air")
    t.fill(44, 1, iz1 + 1, 44, 12, iz1 + 1, *CHISELED)
    t.fill(52, 1, iz1 + 1, 52, 12, iz1 + 1, *CHISELED)
    t.set(44, 13, iz1 + 1, *TORCH)
    t.set(52, 13, iz1 + 1, *TORCH)
    for i in range(30, 68, 8):
        if not 44 <= i <= 52:
            t.banner(i, 12, iz1 - 2, "north")
        t.banner(ix0 + 2, 12, i - 16, "east")
        t.banner(ix1 - 2, 12, i - 16, "west")

    # --- throne plaza (open sky: Black Frost needs room) ---
    px0, pz0, px1, pz1 = 28, 26, 68, 60
    for x in range(px0, px1 + 1):
        for z in range(pz0, pz1 + 1):
            edge = x in (px0, px1) or z in (pz0, pz1)
            t.set(x, 0, z, *(CHISELED if edge or (x - 48) % 8 == 0 and (z - pz0) % 8 == 0 else TILE))
    # road from the gate to the throne
    for z in range(pz1, N - 9):
        for x in range(46, 51):
            t.set(x, 0, z, *(CHISELED if x in (46, 50) else TILE))
    # rows of pillars with dread torches
    for z in range(30, 59, 7):
        for x in (33, 63):
            t.masonry(x, 1, z, x, 9, z)
            t.set(x, 10, z, *CHISELED)
            t.set(x, 11, z, *TORCH)
    # the dais with stairs
    for y in range(1, 4):
        for x in range(38 - y, 59 + y):
            for z in range(22, 34 + 3 - y):
                t.set(x, y, z, *TILE)
        for x in range(38 - y, 59 + y):
            t.set(x, y, 34 + 3 - y, *stairs("south"))
    for x in range(36, 61):
        for z in range(22, 34):
            if x in (36, 60) and z % 3 == 0:
                t.set(x, 4, z, *TORCH)
    # throne: tall backrest crowned with dread faces, flanked by ice pillars
    t.masonry(46, 4, 24, 50, 9, 24)
    t.fill(47, 10, 24, 49, 12, 24, *CHISELED)
    t.set(48, 13, 24, *FACE)
    t.set(46, 10, 24, *FACE)
    t.set(50, 10, 24, *FACE)
    t.set(48, 4, 25, *stairs("north"))
    t.set(47, 4, 25, *SLAB)
    t.set(49, 4, 25, *SLAB)
    for x in (43, 53):
        t.fill(x, 4, 25, x, 15, 25, S + "packed_ice")
        t.set(x, 16, 25, S + "blue_ice")
        t.set(x, 17, 25, *TORCH)
    # the queen waits dormant before her throne, facing the gate (yaw 0 = south)
    t.entity(48.5, 4.0, 27.5, "iaf_legends:dread_queen", 0.0, {"Dormant": nbt.Tag(nbt.BYTE, 1)})

    # --- the keep behind the throne ---
    kx0, kz0, kx1, kz1 = 34, 10, 62, 22
    for x in range(kx0, kx1 + 1):
        for z in range(kz0, kz1 + 1):
            wall = x in (kx0, kx1) or z in (kz0, kz1)
            if wall:
                t.masonry(x, 1, z, x, 34, z)
            else:
                for y in range(1, 34):
                    t.set(x, y, z, S + "air")
                for fy in (9, 17, 25, 33):
                    t.set(x, fy, z, *(PLANKS if fy < 33 else TILE))
            t.set(x, 0, z, *TILE if not wall else BRICK)
    for x in range(kx0, kx1 + 1, 4):
        t.fill(x, 1, kz1, x, 34, kz1, *CHISELED)
    t.crenellate(kx0, 35, kz0, kx1, kz1)
    # corner turrets on the keep
    for cx, cz in ((kx0, kz0), (kx1, kz0), (kx0, kz1), (kx1, kz1)):
        for x in range(cx - 1, cx + 2):
            for z in range(cz - 1, cz + 2):
                t.masonry(x, 30, z, x, 38, z)
        t.crenellate(cx - 1, 39, cz - 1, cx + 1, cz + 1)
        t.set(cx, 39, cz, *TORCH)
    # keep doors from the dais (behind the throne, left and right) and windows
    for x in (40, 56):
        t.fill(x, 4, kz1, x, 6, kz1, S + "air")
    for fy in (9, 17, 25):
        for x in range(kx0 + 3, kx1 - 2, 4):
            t.set(x, fy + 3, kz0, S + "air")
            t.set(x, fy + 4, kz0, S + "air")
    # stairwell: ladders in the west of the keep
    for fy in (9, 17, 25, 33):
        t.set(kx0 + 1, fy, kz0 + 1, S + "air")
    t.ladder(kx0 + 1, kz0 + 1, 1, 33, "south")
    # ground hall: long table, banners; upper floors: treasure
    t.fill(42, 1, 15, 54, 1, 17, *PLANKS)
    for x in (42, 48, 54):
        t.set(x, 2, 16, *TORCH)
    t.banner(kx0 + 1, 6, 16, "east")
    t.banner(kx1 - 1, 6, 16, "west")
    t.chest(36, 10, 12, CITADEL_LOOT, "south")
    t.chest(60, 10, 12, CITADEL_LOOT, "south")
    t.chest(36, 18, 20, CITADEL_LOOT, "north")
    t.chest(60, 18, 20, CITADEL_LOOT, "north")
    for x in (44, 48, 52):
        t.chest(x, 26, 12, CITADEL_LOOT, "south")
    t.spawner(48, 18, 16, "iceandfire:dread_knight")
    for fy in (10, 18, 26, 34):
        t.set(kx0 + 2, fy, kz1 - 1, *TORCH)
        t.set(kx1 - 1, fy, kz1 - 1, *TORCH)

    # snow drifts all over the courtyards
    for _ in range(1400):
        x, z = rnd.randrange(3, N - 3), rnd.randrange(3, N - 3)
        if (x, 1, z) not in t.blocks and t.blocks.get((x, 0, z)) is not None:
            t.set(x, 1, z, S + "snow", {"layers": str(rnd.choice((1, 1, 2, 3)))})

    # clear the inside of the bounding box (removes terrain inside the walls)
    t.clear_unset(lambda x, y, z: 1 <= y <= 36)
    return t


def lich_spire() -> Template:
    t = Template(11, 31, 11)
    cx = cz = 5
    for x in range(11):
        for z in range(11):
            d = math.hypot(x - cx, z - cz)
            if d <= 5.4:
                t.set(x, 0, z, *BRICK)
                wall = d > 4.3
                for y in range(1, 28):
                    if wall:
                        window = y % 8 in (3, 4) and (x == cx or z == cz) and not (z == 0 and y < 8)
                        t.set(x, y, z, *(TILE if window else BRICK)) if not window else t.set(x, y, z, S + "air")
                if wall and (x + z) % 2 == 0:
                    t.set(x, 28, z, *BRICK)
    # floors of dreadwood with a gap for the ladder
    for fy in (8, 16, 24):
        for x in range(11):
            for z in range(11):
                if math.hypot(x - cx, z - cz) <= 4.3 and not (x == 5 and z == 9):
                    t.set(x, fy, z, I + "dreadwood_planks")
    # ladder along the south wall
    for y in range(1, 28):
        t.set(5, y, 9, S + "ladder", {"facing": "north", "waterlogged": "false"})
    # doorway
    t.fill(5, 1, 0, 5, 2, 1, S + "air")
    # floors: spawners, chests, the lich on top
    t.spawner(3, 1, 5, "iceandfire:dread_thrall")
    t.chest(7, 1, 3, "iaf_legends:chest/lich_spire", "west")
    t.spawner(5, 9, 4, "iceandfire:dread_ghoul")
    t.chest(3, 9, 6, "iaf_legends:chest/lich_spire", "east")
    t.spawner(6, 17, 5, "iceandfire:dread_beast")
    t.chest(3, 17, 4, "iaf_legends:chest/lich_spire", "east")
    t.chest(5, 25, 3, "iaf_legends:chest/lich_spire", "south")
    t.set(3, 25, 3, *TORCH)
    t.set(7, 25, 3, *TORCH)
    t.entity(5.5, 25.0, 5.5, "iceandfire:dread_lich", 180.0)
    t.clear_unset(lambda x, y, z: y >= 1 and math.hypot(x - cx, z - cz) <= 5.4)
    return t


def frozen_crypt() -> Template:
    t = Template(15, 20, 15)
    # underground chamber y0..6
    t.fill(0, 0, 0, 14, 6, 14, *BRICK)
    t.fill(1, 1, 1, 13, 5, 13, S + "air")
    t.fill(1, 0, 1, 13, 0, 13, *TILE)
    # the vault behind a wall of Dreadwood locks (a Gravemaster's Key opens it)
    t.fill(1, 1, 5, 13, 5, 5, *BRICK)
    t.fill(6, 1, 5, 8, 3, 5, I + "dreadwood_planks_lock", {"player_placed": "false"})
    for x, facing in ((3, "south"), (7, "south"), (11, "south")):
        t.chest(x, 1, 2, "iaf_legends:chest/frozen_crypt_vault", facing)
    t.set(1, 1, 1, *TORCH)
    t.set(13, 1, 1, *TORCH)
    # sarcophagi and their restless guards in the hall
    for sx in (3, 11):
        for sz in (8, 11):
            t.fill(sx - 1, 1, sz, sx + 1, 1, sz, *CHISELED)
    t.chest(1, 1, 7, "iaf_legends:chest/frozen_crypt", "east")
    for x, z in ((5.5, 9.5), (9.5, 9.5), (7.5, 7.5)):
        t.entity(x, 1.0, z, "iceandfire:dread_thrall", 180.0)
    t.set(13, 1, 13, *TORCH)
    # shaft up to the surface (the template is placed 14 blocks below the surface)
    t.fill(6, 6, 11, 8, 14, 14, *BRICK)
    t.fill(7, 6, 12, 7, 14, 13, S + "air")
    for y in range(1, 17):
        t.set(7, y, 13, S + "ladder", {"facing": "north", "waterlogged": "false"})
    # entrance shrine on the surface
    t.fill(5, 14, 10, 9, 14, 14, *BRICK)
    t.hollow(5, 15, 10, 9, 18, 14, *BRICK)
    t.fill(6, 19, 11, 8, 19, 13, I + "dread_stone_slab", {"type": "bottom", "waterlogged": "false"})
    t.fill(7, 15, 10, 7, 16, 10, S + "air")
    t.set(7, 14, 12, S + "air")
    t.set(7, 14, 13, S + "ladder", {"facing": "north", "waterlogged": "false"})
    t.set(6, 15, 11, *TORCH)
    return t


def kraken_lair() -> Template:
    """A sunken den on the deep sea floor. Placed in the water: no air entries anywhere, so the sea is left as it is."""
    n = 27
    t = Template(n, 12, n)
    c = n // 2
    wet = {"waterlogged": "true"}
    rnd = [0x9E3779B9]

    def rand():
        rnd[0] = (rnd[0] * 1103515245 + 12345) & 0x7FFFFFFF
        return rnd[0] / 0x7FFFFFFF

    def dist(x, z):
        return math.hypot(x - c, z - c)

    deepslate = [S + "deepslate_tiles", S + "cobbled_deepslate", S + "deepslate_bricks", S + "cracked_deepslate_bricks"]
    prismarine = [S + "prismarine_bricks", S + "prismarine", S + "dark_prismarine"]
    for x in range(n):
        for z in range(n):
            d = dist(x, z)
            if d <= 12.5:
                t.set(x, 0, z, S + "deepslate")
                t.set(x, 1, z, deepslate[int(rand() * 4) % 4])
            if d <= 3.4:
                t.set(x, 1, z, S + "dark_prismarine")
            elif d <= 4.6:
                t.set(x, 2, z, S + "bone_block", {"axis": "y"})
    # the outer wall, broken by four gates
    for x in range(n):
        for z in range(n):
            d = dist(x, z)
            if 10.0 <= d <= 11.8 and min(abs(x - c), abs(z - c)) > 2:
                height = 2 + int(rand() * 4)
                for y in range(2, 2 + height):
                    t.set(x, y, z, prismarine[int(rand() * 3) % 3])
    # eight pillars with sea lanterns on top
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        px, pz = int(round(c + math.cos(a) * 7.5)), int(round(c + math.sin(a) * 7.5))
        for y in range(2, 8):
            t.set(px, y, pz, S + "prismarine_bricks")
        t.set(px, 8, pz, S + "sea_lantern")
        # glowing floor
        fx, fz = int(round(c + math.cos(a) * 5.8)), int(round(c + math.sin(a) * 5.8))
        t.set(fx, 1, fz, S + "sea_lantern")
    # ribs of long-dead leviathans
    for k in range(5):
        a = k * 2 * math.pi / 5 + 0.4
        for r in range(5, 10):
            x, z = int(round(c + math.cos(a) * r)), int(round(c + math.sin(a) * r))
            t.set(x, 2 + (r - 5) // 2, z, S + "bone_block", {"axis": "y"})
    # the hoard: a small alcove on the east side, opened from inside the den
    t.fill(c + 8, 2, c - 1, c + 8, 4, c + 1, S + "prismarine_bricks")   # back wall
    t.fill(c + 6, 2, c - 2, c + 8, 4, c - 2, S + "prismarine_bricks")   # side walls
    t.fill(c + 6, 2, c + 2, c + 8, 4, c + 2, S + "prismarine_bricks")
    t.fill(c + 6, 5, c - 2, c + 8, 5, c + 2, S + "prismarine_bricks")   # roof
    t.set(c + 7, 2, c, S + "chest", {"facing": "west", "type": "single", "waterlogged": "true"},
          nbt.Compound(LootTable="iaf_legends:chest/kraken_lair", id="minecraft:chest"))
    t.set(c + 7, 4, c, S + "sea_lantern")
    # whatever the sea floor does inside the den, above the floor there is only water (never air)
    for x in range(n):
        for z in range(n):
            if dist(x, z) <= 12.5:
                for y in range(2, 11):
                    if (x, y, z) not in t.blocks:
                        t.set(x, y, z, S + "water", {"level": "0"})
    t.entity(c + 0.5, 2.0, c + 0.5, "iaf_legends:kraken", 0.0, {"Sleeping": nbt.Tag(nbt.BYTE, 1)})
    return t


def vampire_castle() -> Template:
    """A gothic keep of the Vampire Lord: curtain wall, four towers, a throne hall in the middle. Stands on land."""
    t = Template(35, 30, 35)
    B, D = (S + "deepslate_bricks", None), (S + "blackstone_bricks", None)
    t.fill(0, 0, 0, 34, 1, 34, S + "deepslate_bricks")
    t.hollow(2, 2, 2, 32, 9, 32, *B)
    t.fill(3, 2, 3, 31, 2, 31, S + "polished_blackstone")
    for x in range(2, 33, 2):
        for z in (2, 32):
            t.set(x, 10, z, S + "deepslate_brick_wall", {"up": "true", "waterlogged": "false"})
    for z in range(2, 33, 2):
        for x in (2, 32):
            t.set(x, 10, z, S + "deepslate_brick_wall", {"up": "true", "waterlogged": "false"})
    t.fill(15, 3, 32, 19, 5, 32, S + "air")  # gate (the floor, y 2, stays as the threshold)
    t.fill(15, 6, 32, 19, 6, 32, S + "dark_oak_planks")
    # corner towers
    for tx, tz in ((0, 0), (30, 0), (0, 30), (30, 30)):
        t.hollow(tx, 2, tz, tx + 4, 17, tz + 4, *D)
        for k in range(3):
            t.fill(tx + k, 18 + k, tz + k, tx + 4 - k, 18 + k, tz + 4 - k, S + "dark_oak_planks")
        t.set(tx + 2, 21, tz + 2, S + "dark_oak_fence")
        # doorway to the courtyard
        door_x = tx + 4 if tx == 0 else tx
        t.fill(door_x, 2, tz + 2, door_x, 3, tz + 2, S + "air")
        t.fill(tx + 1, 8, tz + 1, tx + 3, 8, tz + 3, S + "dark_oak_planks")
        t.set(tx + 2, 2, tz + 2, S + "red_carpet")
    # the keep
    t.hollow(9, 2, 9, 25, 15, 25, *D)
    t.fill(10, 2, 10, 24, 2, 24, S + "polished_blackstone")
    t.fill(9, 16, 9, 25, 16, 25, S + "deepslate_tiles")
    for x in range(9, 26, 2):
        for z in (9, 25):
            t.set(x, 17, z, S + "blackstone_wall", {"up": "true", "waterlogged": "false"})
    for z in range(9, 26, 2):
        for x in (9, 25):
            t.set(x, 17, z, S + "blackstone_wall", {"up": "true", "waterlogged": "false"})
    t.fill(16, 3, 25, 18, 6, 25, S + "air")  # keep door
    t.hollow(15, 16, 15, 19, 25, 19, *D)
    for k in range(3):
        t.fill(15 + k, 26 + k, 15 + k, 19 - k, 26 + k, 19 - k, S + "dark_oak_planks")
    t.set(17, 29, 17, S + "dark_oak_fence")
    # windows of red glass
    for y in (7, 8, 9):
        for x in (12, 16, 18, 22):
            t.set(x, y, 9, S + "red_stained_glass_pane", {"north": "false", "south": "false", "east": "false", "west": "false", "waterlogged": "false"})
        for z in (12, 22):
            t.set(9, y, z, S + "red_stained_glass_pane", {"north": "false", "south": "false", "east": "false", "west": "false", "waterlogged": "false"})
            t.set(25, y, z, S + "red_stained_glass_pane", {"north": "false", "south": "false", "east": "false", "west": "false", "waterlogged": "false"})
    # throne hall
    t.fill(16, 3, 12, 18, 3, 24, S + "red_carpet")  # on the floor (y 2), not sunk into it
    t.fill(15, 2, 10, 19, 2, 11, S + "polished_blackstone")
    t.fill(15, 3, 10, 19, 3, 11, S + "polished_blackstone_slab", {"type": "bottom", "waterlogged": "false"})
    t.set(17, 4, 10, S + "blackstone_stairs", {"facing": "south", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    t.fill(17, 4, 9, 17, 8, 9, S + "polished_blackstone")
    for x in (12, 22):
        for z in (13, 17, 21):
            t.fill(x, 2, z, x, 14, z, S + "dark_oak_log", {"axis": "y"})
            t.set(x + (1 if x == 12 else -1), 4, z, S + "red_candle", {"candles": "3", "lit": "true", "waterlogged": "false"})
    for x, z in ((14, 12), (20, 12), (14, 22), (20, 22)):
        t.set(x, 14, z, S + "soul_lantern", {"hanging": "true", "waterlogged": "false"})
    t.chest(11, 3, 11, "iaf_legends:chest/vampire_castle", "east")
    t.chest(23, 3, 11, "iaf_legends:chest/vampire_castle", "west")
    t.chest(1, 2, 2, "iaf_legends:chest/vampire_castle", "east")
    t.chest(33, 2, 32, "iaf_legends:chest/vampire_castle", "west")
    # the court
    t.entity(17.5, 3.5, 11.5, "iaf_legends:vampire_lord", 0.0)
    for x, z in ((13.5, 18.5), (21.5, 18.5), (17.5, 16.5), (17.5, 22.5)):
        t.entity(x, 3.0, z, "iaf_legends:castle_vampire", 0.0)
    for x, z in ((14.5, 15.5), (20.5, 15.5)):
        t.entity(x, 9.0, z, "iaf_legends:cave_vampire", 0.0)
    return t


def main(resources: Path):
    out = resources / "data" / "iaf_legends" / "structure"
    citadel().save(out / "dread_citadel.nbt")
    lich_spire().save(out / "lich_spire.nbt")
    frozen_crypt().save(out / "frozen_crypt.nbt")
    kraken_lair().save(out / "kraken_lair.nbt")
    vampire_castle().save(out / "vampire_castle.nbt")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
