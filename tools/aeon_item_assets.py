"""Item and block textures of the Aeon content, plus the hand-written model files of the egg.

Usage: python -I tools/aeon_item_assets.py <src/main/resources dir>
"""
import json
import math
import random
import struct
import sys
import zlib
from pathlib import Path


def write_png(path: Path, px):
    h, w = len(px), len(px[0])
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def blank():
    return [[(0, 0, 0, 0)] * 16 for _ in range(16)]


def end_of_eternity():
    """A floating crystal with a tiny star inside, and a broken hourglass."""
    px = blank()
    glass, edge, star = (120, 70, 200, 255), (60, 30, 120, 255), (255, 230, 255, 255)
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x + 0.5 - 8), abs(y + 0.5 - 8)
            if dx / 5.5 + dy / 7.5 <= 1.0:
                px[y][x] = glass if dx + dy < 6.5 else edge
    for y in range(3, 13):
        for x in range(5, 11):
            if abs(x + 0.5 - 8) < (y - 2.5) * 0.45 or abs(x + 0.5 - 8) < (12.5 - y) * 0.45:
                px[y][x] = (30, 14, 60, 255)
    for x, y in [(8, 4), (7, 5), (8, 5), (9, 5), (8, 6)]:
        px[y][x] = star
    px[8][8] = (255, 255, 255, 255)
    for x, y in [(6, 9), (9, 9), (7, 10), (8, 10), (8, 11)]:
        px[y][x] = (220, 160, 255, 255)
    return px


def egg_block():
    rng = random.Random(8)
    px = [[(0, 0, 0, 255)] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            n = 0.8 + rng.random() * 0.4
            px[y][x] = (int(14 * n), int(8 * n), int(24 * n), 255)
    for _ in range(9):
        x, y = rng.randrange(16), rng.randrange(16)
        for _ in range(rng.randint(4, 10)):
            px[y % 16][x % 16] = (int(150 + rng.random() * 100), 60, 255, 255)
            x += rng.choice((-1, 0, 1))
            y += rng.choice((-1, 0, 1, 1))
    return px


def main(resources: Path):
    assets = resources / "assets" / "iaf_legends"
    write_png(assets / "textures" / "item" / "end_of_eternity.png", end_of_eternity())
    write_png(assets / "textures" / "block" / "aeon_egg.png", egg_block())
    (assets / "blockstates").mkdir(parents=True, exist_ok=True)
    (assets / "models" / "block").mkdir(parents=True, exist_ok=True)
    (assets / "blockstates" / "aeon_egg.json").write_text(json.dumps({"variants": {"": {"model": "iaf_legends:block/aeon_egg"}}}, indent=2) + "\n", encoding="utf-8")
    (assets / "models" / "block" / "aeon_egg.json").write_text(json.dumps({
        "parent": "minecraft:block/dragon_egg",
        "textures": {"particle": "iaf_legends:block/aeon_egg", "all": "iaf_legends:block/aeon_egg"}}, indent=2) + "\n", encoding="utf-8")
    data = resources / "data" / "iaf_legends" / "loot_table" / "blocks"
    data.mkdir(parents=True, exist_ok=True)
    (data / "aeon_egg.json").write_text(json.dumps({"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "iaf_legends:aeon_egg"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
