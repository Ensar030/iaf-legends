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


def citadel() -> Template:
    t = Template(41, 20, 41)
    t.fill(0, 0, 0, 40, 0, 40, *BRICK)
    t.fill(1, 0, 1, 39, 0, 39, *TILE)
    # outer wall with crenellations
    for x in range(41):
        for z in range(41):
            if x in (0, 40) or z in (0, 40):
                t.fill(x, 1, z, x, 8, z, *(CRACKED if (x * 7 + z * 3) % 11 == 0 else BRICK))
                if (x + z) % 2 == 0:
                    t.set(x, 9, z, *BRICK)
    # gate in the south wall
    t.fill(17, 1, 40, 23, 6, 40, S + "air")
    t.fill(16, 1, 40, 16, 8, 40, *CHISELED)
    t.fill(24, 1, 40, 24, 8, 40, *CHISELED)
    # corner towers with a chest each
    for tx, tz in ((0, 0), (34, 0), (0, 34), (34, 34)):
        t.hollow(tx, 1, tz, tx + 6, 15, tz + 6, *BRICK)
        t.fill(tx + 1, 0, tz + 1, tx + 5, 0, tz + 5, *TILE)
        for i in range(7):
            for j in range(7):
                if (i in (0, 6) or j in (0, 6)) and (i + j) % 2 == 0:
                    t.set(tx + i, 16, tz + j, *BRICK)
        # doorway into the courtyard
        dx = tx + 6 if tx == 0 else tx
        dz = tz + 3
        t.fill(dx, 1, dz, dx, 3, dz, S + "air")
        t.chest(tx + 3, 1, tz + 3, "iaf_legends:chest/dread_citadel")
        t.set(tx + 1, 1, tz + 1, *TORCH)
    # the queen's dais
    t.fill(13, 1, 11, 27, 1, 27, *TILE)
    for x in range(13, 28):
        for z in range(11, 28):
            if x in (13, 27) or z in (11, 27):
                t.set(x, 1, z, *CHISELED)
    # pillars with dread torches
    for px, pz in ((13, 11), (27, 11), (13, 27), (27, 27)):
        t.fill(px, 2, pz, px, 7, pz, *CHISELED)
        t.set(px, 8, pz, *TORCH)
    # throne
    t.fill(19, 2, 11, 21, 6, 11, *CHISELED)
    t.set(20, 7, 11, I + "dread_stone_face", None)
    t.set(20, 2, 12, I + "dread_stone_stairs", {"facing": "north", "half": "bottom", "shape": "straight", "waterlogged": "false"})
    t.set(19, 2, 12, I + "dread_stone_slab", {"type": "bottom", "waterlogged": "false"})
    t.set(21, 2, 12, I + "dread_stone_slab", {"type": "bottom", "waterlogged": "false"})
    # the queen waits dormant in front of her throne, facing the gate (yaw 0 = south)
    t.entity(20.5, 2.0, 13.5, "iaf_legends:dread_queen", 0.0, {"Dormant": nbt.Tag(nbt.BYTE, 1)})
    # path from the gate
    t.fill(19, 0, 28, 21, 0, 40, *CHISELED)
    t.clear_unset(lambda x, y, z: y >= 1)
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


def main(resources: Path):
    out = resources / "data" / "iaf_legends" / "structure"
    citadel().save(out / "dread_citadel.nbt")
    lich_spire().save(out / "lich_spire.nbt")
    frozen_crypt().save(out / "frozen_crypt.nbt")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
