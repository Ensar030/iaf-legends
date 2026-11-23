"""Generates the Dread Queen textures for the box-UV layout of blockbench/dread_queen.bbmodel.

Usage: python -I tools/queen_texture.py <output_dir>
Writes dread_queen.png, dread_queen_injured.png (phase 2) and dread_queen_glowmask.png (GeckoLib auto-glow layer).
Colours follow the Ice and Fire wiki description of the Dread Queen.
"""
import random
import struct
import sys
import zlib
from pathlib import Path

W = H = 128
T = (0, 0, 0, 0)

# name -> (uv_offset, (w, h, d))
CUBES = {
    "face": ((0, 0), (8, 8, 8)),
    "helmet": ((32, 0), (8, 8, 8)),
    "crown_center": ((64, 0), (2, 4, 1)),
    "crown_side": ((72, 0), (1, 3, 1)),
    "torso": ((0, 16), (8, 13, 5)),
    "pendant": ((26, 16), (2, 2, 1)),
    "skirt": ((32, 16), (9, 7, 6)),
    "arm_r": ((64, 16), (4, 13, 4)),
    "arm_l": ((80, 16), (4, 13, 4)),
    "pad": ((96, 16), (5, 3, 5)),
    "leg_r": ((0, 40), (4, 14, 4)),
    "leg_l": ((16, 40), (4, 14, 4)),
    "sword_blade": ((32, 40), (1, 2, 14)),
    "sword_grip": ((64, 40), (1, 3, 1)),
    "sword_guard": ((68, 40), (3, 1, 1)),
    "staff_shaft": ((80, 40), (1, 24, 1)),
    "staff_head": ((84, 40), (3, 4, 3)),
}

SKIN = [(0x8C, 0x90, 0x99), (0x7A, 0x7F, 0x88), (0x96, 0x9A, 0xA3)]
EYE = (0x7F, 0xE3, 0xFF)
HELM = [(0xC9, 0xDD, 0xF0), (0xA9, 0xC2, 0xDC), (0xDD, 0xEA, 0xF8)]
HELM_TRIM = (0x24, 0x3A, 0x66)
CROWN = [(0xE6, 0xF4, 0xFF), (0x9C, 0xCB, 0xEB)]
TUNIC = [(0x1E, 0x2A, 0x44), (0x18, 0x22, 0x3A), (0x24, 0x33, 0x52)]
BLACK = [(0x14, 0x16, 0x1C), (0x1C, 0x1F, 0x27)]
STEEL = (0x4A, 0x5A, 0x72)
PAD = [(0xE8, 0xEC, 0xF2), (0xC8, 0xD0, 0xDA)]
PENDANT = (0x3C, 0x8D, 0xE0)
BLADE = [(0xA8, 0xE4, 0xFF), (0xE0, 0xF7, 0xFF)]
GRIP = (0x3A, 0x2E, 0x26)
GUARD = (0x6F, 0x86, 0xA8)
SHAFT = [(0x2C, 0x2F, 0x3A), (0x23, 0x26, 0x30)]
CRYSTAL = [(0x8F, 0xDC, 0xFF), (0xD8, 0xF6, 0xFF)]


def faces(uv, size):
    (u, v), (w, h, d) = uv, size
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h),
    }


def paint(variant):
    rnd = random.Random(2024)
    px = [[T] * W for _ in range(H)]
    glow = [[T] * W for _ in range(H)]

    def put(x, y, c, g=False):
        px[y][x] = (*c, 255)
        if g:
            glow[y][x] = (*c, 255)

    def fill(rect, palette, g=False):
        x0, y0, w, h = rect
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                put(x, y, rnd.choice(palette), g)

    for name, (uv, size) in CUBES.items():
        f = faces(uv, size)
        if name == "face":
            for r in f.values():
                fill(r, SKIN)
            x0, y0, w, h = f["north"]
            for ex in (x0 + 1, x0 + 2, x0 + 5, x0 + 6):
                put(ex, y0 + 4, EYE, True)
            for x in range(x0 + 2, x0 + 6):
                put(x, y0 + 6, (0x5A, 0x5E, 0x66))
        elif name == "helmet":
            for side, r in f.items():
                fill(r, HELM)
            # open visor: the face shows through the front
            x0, y0, w, h = f["north"]
            for y in range(y0 + 3, y0 + h):
                for x in range(x0 + 1, x0 + w - 1):
                    px[y][x] = T
            for x in range(x0, x0 + w):
                put(x, y0 + 2, HELM_TRIM)
            x0, y0, w, h = f["down"]
            for y in range(y0, y0 + h):
                for x in range(x0, x0 + w):
                    px[y][x] = T
        elif name.startswith("crown"):
            for r in f.values():
                fill(r, CROWN)
        elif name in ("torso", "skirt"):
            for side, r in f.items():
                fill(r, TUNIC)
                x0, y0, w, h = r
                if name == "torso" and side in ("north", "south"):
                    # black armour plate with steel edges
                    for y in range(y0 + 1, y0 + h - 4):
                        for x in range(x0 + 1, x0 + w - 1):
                            put(x, y, rnd.choice(BLACK))
                    for x in range(x0 + 1, x0 + w - 1):
                        put(x, y0 + h - 4, STEEL)
                if name == "skirt" and side in ("north", "south", "east", "west"):
                    for x in range(x0, x0 + w):
                        put(x, y0 + h - 1, STEEL)
        elif name == "pendant":
            for r in f.values():
                fill(r, [PENDANT], True)
        elif name in ("arm_r", "arm_l"):
            for side, r in f.items():
                x0, y0, w, h = r
                fill(r, TUNIC)
                if side not in ("up", "down"):
                    for y in range(y0 + h - 5, y0 + h):
                        for x in range(x0, x0 + w):
                            put(x, y, rnd.choice(BLACK))
                    for x in range(x0, x0 + w):
                        put(x, y0 + h - 5, STEEL)
                elif side == "down":
                    fill(r, BLACK)
        elif name == "pad":
            for r in f.values():
                fill(r, PAD)
        elif name in ("leg_r", "leg_l"):
            for side, r in f.items():
                x0, y0, w, h = r
                fill(r, TUNIC)
                if side not in ("up", "down"):
                    for y in range(y0 + h - 6, y0 + h):
                        for x in range(x0, x0 + w):
                            put(x, y, rnd.choice(BLACK))
                    for x in range(x0, x0 + w):
                        put(x, y0 + h - 6, STEEL)
                elif side == "down":
                    fill(r, BLACK)
        elif name == "sword_blade":
            for r in f.values():
                fill(r, BLADE, True)
        elif name == "sword_grip":
            for r in f.values():
                fill(r, [GRIP])
        elif name == "sword_guard":
            for r in f.values():
                fill(r, [GUARD])
        elif name == "staff_shaft":
            for r in f.values():
                fill(r, SHAFT)
        elif name == "staff_head":
            for r in f.values():
                fill(r, CRYSTAL, True)

    if variant == "injured":
        crack = random.Random(7)
        for y in range(H):
            for x in range(W):
                p = px[y][x]
                if p[3] and glow[y][x][3] == 0:
                    # frost-bitten, cracked: greyer and darker, with dark fissures
                    r, g, b, a = p
                    grey = (r + g + b) // 3
                    p = ((r + grey) // 2 - 8, (g + grey) // 2 - 8, (b + grey) // 2 - 4, a)
                    if crack.random() < 0.06:
                        p = (0x0A, 0x0C, 0x12, a)
                    px[y][x] = tuple(max(0, c) for c in p[:3]) + (a,)
    return px, glow


def png(path, px):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def main(out: Path):
    out.mkdir(parents=True, exist_ok=True)
    px, glow = paint("normal")
    png(out / "dread_queen.png", px)
    png(out / "dread_queen_glowmask.png", glow)
    px, _ = paint("injured")
    png(out / "dread_queen_injured.png", px)
    png(out / "dread_queen_injured_glowmask.png", glow)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
