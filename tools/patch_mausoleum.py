"""Builds data/iaf_legends/structure/mausoleum/building.nbt: the Ice and Fire mausoleum with a Dread Portal frame
behind the altar of its back hall.

Usage: python -I tools/patch_mausoleum.py <iceandfire mausoleum/building.nbt> <output .nbt>

The frame is 5 wide and 6 tall (interior 3x4) along the X axis at z=25, standing on the hall floor (y=1).
The Dread Portal Keystone sits in the middle of the bottom row, empty (shards=0).
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import nbt  # noqa: E402

FRAME_Z = 25
CENTER_X = 10
BASE_Y = 1
KEYSTONE = "iaf_legends:dread_portal_keystone"
FRAME = "iceandfire:dread_stone_bricks_chiseled"


def palette_index(palette, name, props=None):
    for i, entry in enumerate(palette):
        if entry["Name"] == name and (props is None or {k: nbt.val(v) for k, v in entry.get("Properties", {}).items()} == props):
            return i
    entry = nbt.Compound(Name=name)
    if props:
        entry["Properties"] = nbt.Compound(**props)
    palette.append(entry)
    return len(palette) - 1


def main(src: Path, dst: Path):
    root = nbt.load(src)
    palette = root["palette"]
    blocks = root["blocks"]
    frame_state = next(i for i, e in enumerate(palette) if e["Name"] == FRAME)
    air = palette_index(palette, "minecraft:air")
    keystone = palette_index(palette, KEYSTONE, {"axis": "x", "shards": "0"})

    wanted = {}
    for dx in range(-2, 3):
        for dy in range(0, 6):
            x, y = CENTER_X + dx, BASE_Y + dy
            edge = abs(dx) == 2 or dy in (0, 5)
            if dx == 0 and dy == 0:
                wanted[(x, y, FRAME_Z)] = keystone
            else:
                wanted[(x, y, FRAME_Z)] = frame_state if edge else air

    replaced = 0
    for b in blocks:
        pos = tuple(nbt.val(v) for v in b["pos"])
        if pos in wanted:
            b["state"] = nbt.Tag(nbt.INT, wanted.pop(pos))
            b.pop("nbt", None)
            replaced += 1
    for (x, y, z), state in wanted.items():
        blocks.append(nbt.Compound(pos=nbt.TagList(nbt.INT, [nbt.Tag(nbt.INT, x), nbt.Tag(nbt.INT, y), nbt.Tag(nbt.INT, z)]),
                                   state=nbt.Tag(nbt.INT, state)))
    dst.parent.mkdir(parents=True, exist_ok=True)
    nbt.save(dst, root)
    print(f"replaced {replaced} blocks, added {len(wanted)}; keystone palette index {keystone}")


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
