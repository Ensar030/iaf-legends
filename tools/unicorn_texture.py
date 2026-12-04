"""Generates the three unicorn textures (grey, pink, yellow mane) for the box-UV layout of blockbench/unicorn.bbmodel.

Usage: python -I tools/unicorn_texture.py <output_dir>
Writes unicorn_grey.png, unicorn_pink.png, unicorn_yellow.png (128x128).
"""
import random
import struct
import sys
import zlib
from pathlib import Path

W = H = 128

# cube name -> (uv_offset, (w, h, d)) exactly as in the model
CUBES = {
    "torso": ((0, 0), (10, 10, 22)),
    "neck": ((64, 0), (4, 12, 7)),
    "mane": ((88, 0), (2, 15, 2)),
    "skull": ((64, 20), (6, 5, 7)),
    "muzzle": ((90, 20), (4, 4, 5)),
    "ear": ((96, 0), (2, 3, 1)),
    "horn_base": ((104, 0), (2, 3, 2)),
    "horn_mid": ((112, 0), (1, 4, 1)),
    "horn_tip": ((118, 0), (1, 2, 1)),
    "leg_fr": ((0, 32), (3, 11, 3)),
    "leg_fl": ((12, 32), (3, 11, 3)),
    "leg_br": ((24, 32), (3, 11, 3)),
    "leg_bl": ((36, 32), (3, 11, 3)),
    "hoof_fr": ((0, 46), (3, 2, 3)),
    "hoof_fl": ((12, 46), (3, 2, 3)),
    "hoof_br": ((24, 46), (3, 2, 3)),
    "hoof_bl": ((36, 46), (3, 2, 3)),
    "tail": ((48, 32), (3, 14, 3)),
}

MANES = {
    "grey": [(0x8E, 0x8E, 0x9C), (0x76, 0x76, 0x86), (0xB4, 0xB4, 0xC2)],
    "pink": [(0xF2, 0x8F, 0xC4), (0xD4, 0x6A, 0xA8), (0xFB, 0xBE, 0xDF)],
    "yellow": [(0xF4, 0xD3, 0x5E), (0xDB, 0xB0, 0x34), (0xFB, 0xE9, 0x9A)],
}

COAT = [(0xF6, 0xF4, 0xFA), (0xEA, 0xE7, 0xF2), (0xFF, 0xFF, 0xFF)]
COAT_SHADE = (0xD9, 0xD4, 0xE4)
HOOF = [(0xD9, 0xC2, 0x78), (0xC4, 0xA9, 0x5A)]
HORN = [(0xFB, 0xEC, 0xB0), (0xD9, 0xB8, 0x5C)]
MUZZLE = (0xE8, 0xD9, 0xE2)
NOSTRIL = (0xA8, 0x8C, 0x9E)
EYE = (0x2A, 0x6B, 0xD8)
EYE_SHINE = (0xDD, 0xF0, 0xFF)
EAR_INNER = (0xF0, 0xB8, 0xD0)


def faces(uv, size):
    """Box-UV face rectangles (x, y, w, h) like Blockbench lays them out."""
    (u, v), (w, h, d) = uv, size
    w, h, d = max(1, int(w)), max(1, int(h)), max(1, int(d))
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def main(out_dir: Path):
    out_dir.mkdir(parents=True, exist_ok=True)
    for variant, mane in MANES.items():
        rnd = random.Random(1337)  # same coat pattern for every variant
        px = [[(0, 0, 0, 0)] * W for _ in range(H)]

        def fill(rect, palette, weights=None, shade_bottom=False):
            x0, y0, w, h = rect
            for y in range(y0, y0 + h):
                for x in range(x0, x0 + w):
                    c = rnd.choices(palette, weights=weights)[0]
                    if shade_bottom and y >= y0 + h - max(1, h // 4):
                        c = COAT_SHADE
                    px[y][x] = (*c, 255)

        def put(x, y, c):
            px[y][x] = (*c, 255)

        for name, (uv, size) in CUBES.items():
            for face, rect in faces(uv, size).items():
                if name in ("mane", "tail"):
                    # hair: vertical streaks
                    x0, y0, w, h = rect
                    for x in range(x0, x0 + w):
                        col = rnd.choice(mane)
                        for y in range(y0, y0 + h):
                            c = col if rnd.random() > 0.15 else rnd.choice(mane)
                            put(x, y, c)
                elif name.startswith("hoof"):
                    fill(rect, HOOF, [3, 1])
                elif name.startswith("horn"):
                    x0, y0, w, h = rect
                    for y in range(y0, y0 + h):
                        for x in range(x0, x0 + w):
                            put(x, y, HORN[(y + x) % 3 == 0])
                elif name == "muzzle":
                    fill(rect, [MUZZLE])
                else:
                    fill(rect, COAT, [6, 3, 1], shade_bottom=name.startswith("leg") or face in ("east", "west") and name == "torso")

        # face details
        mf = faces(*CUBES["muzzle"])
        x0, y0, w, h = mf["north"]
        put(x0, y0 + 2, NOSTRIL)
        put(x0 + w - 1, y0 + 2, NOSTRIL)
        sf = faces(*CUBES["skull"])
        for side in ("east", "west"):
            x0, y0, w, h = sf[side]
            ex = x0 + 1 if side == "east" else x0 + w - 3
            put(ex, y0 + 1, EYE)
            put(ex + 1, y0 + 1, EYE)
            put(ex + (1 if side == "east" else 0), y0 + 1, EYE_SHINE)
            put(ex, y0 + 2, EYE)
            put(ex + 1, y0 + 2, EYE)
        ef = faces(*CUBES["ear"])
        x0, y0, w, h = ef["north"]
        for y in range(y0 + 1, y0 + h):
            put(x0 + (w // 2), y, EAR_INNER)

        write_png(out_dir / f"unicorn_{variant}.png", px)


def write_png(path: Path, px):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)) \
        + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(png)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
