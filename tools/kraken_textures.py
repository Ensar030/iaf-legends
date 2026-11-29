"""Pixel-art textures of the Kraken content: items and the banner / shield pattern.

Usage: python -I tools/kraken_textures.py <assets/iaf_legends/textures dir>
"""
import math
import struct
import sys
import zlib
from pathlib import Path


def write_png(path: Path, canvas, w, h):
    rows = []
    for y in range(h):
        row = b"".join(struct.pack("BBBB", *canvas.get((x, y), (0, 0, 0, 0))) for x in range(w))
        rows.append(b"\x00" + row)
    raw = b"".join(rows)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def hexc(s, a=255):
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def disc(c, cx, cy, r, color, w=16, h=16):
    for y in range(h):
        for x in range(w):
            if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                c[(x, y)] = color


def ellipse(c, cx, cy, rx, ry, color, w, h):
    for y in range(h):
        for x in range(w):
            if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1.0:
                c[(x, y)] = color


def rows(c, art, palette, ox=0, oy=0):
    for y, line in enumerate(art):
        for x, ch in enumerate(line):
            if ch != ".":
                c[(ox + x, oy + y)] = palette[ch]


# --- items ---

def kraken_beak():
    c = {}
    pal = {"D": hexc("2A1538"), "P": hexc("5C3377"), "L": hexc("9A6BBA"), "S": hexc("432457")}
    rows(c, [
        "................",
        "...DDDDDD.......",
        "..DPPPPPPD......",
        ".DPLLPPPPPD.....",
        ".DPLPPPPPPPD....",
        ".DPPPPPPPPPD....",
        "..DPPPPPPPSD....",
        "..DSPPPPPSD.....",
        "...DSPPPSD......",
        "...DSPPSD.......",
        "....DSPSD.......",
        "....DSSD........",
        ".....DD.........",
        ".....D..........",
        "................",
        "................",
    ], pal)
    return c


def kraken_tentacle():
    c = {}
    body, shade, light, sucker = hexc("7A3E8F"), hexc("4E2563"), hexc("A86FC0"), hexc("EBC8F2")
    pts = []
    for i in range(41):
        t = i / 40.0
        pts.append((2.0 + 12.0 * t, 13.0 - 11.0 * t + 2.2 * math.sin(t * 3 * math.pi), 2.3 - 1.4 * t))
    for x, y, r in pts:
        disc(c, x, y, r + 0.35, shade)
    for x, y, r in pts:
        disc(c, x, y, r, body)
    for x, y, r in pts:
        disc(c, x - 0.5, y - 0.6, max(r - 1.0, 0.4), light)
    for i in range(3, 38, 6):
        x, y, r = pts[i]
        c[(int(x + 0.3), int(y + r * 0.5))] = sucker
    return c


def abyssal_ink():
    c = {}
    ellipse(c, 8, 9.5, 5.2, 5.4, hexc("0E1633"), 16, 16)
    ellipse(c, 7.4, 8.8, 4.0, 4.2, hexc("1B2A55"), 16, 16)
    ellipse(c, 6.4, 7.4, 1.8, 1.6, hexc("3A5FA8"), 16, 16)
    for x, y in [(11, 8), (10, 12), (5, 12), (9, 5)]:
        c[(x, y)] = hexc("5CE6D0")
    disc(c, 8, 3.6, 1.6, hexc("0E1633"))
    c[(7, 3)] = hexc("1B2A55")
    return c


def abyssal_lure():
    c = {}
    for y in range(0, 5):
        c[(8, y)] = hexc("8A8F9E")
    disc(c, 8, 5.2, 1.2, hexc("8A8F9E"))
    disc(c, 8, 10, 4.6, hexc("1F7F73"))
    disc(c, 8, 10, 3.8, hexc("34BFA8"))
    disc(c, 7, 9, 2.0, hexc("8FFFE0"))
    c[(6, 8)] = hexc("FFFFFF")
    for x, y in [(2, 6), (13, 5), (14, 11), (2, 12), (8, 15)]:
        c[(x, y)] = hexc("5CE6D0", 200)
    return c


def kraken_grasp():
    c = {}
    handle, dark = hexc("5A3A22"), hexc("33200F")
    for i in range(8):
        c[(2 + i, 14 - i)] = handle
        c[(2 + i, 15 - i)] = dark
    ring, light, hook = hexc("7A3E8F"), hexc("A86FC0"), hexc("E7DFF2")
    path = [(9, 6), (10, 5), (11, 4), (12, 3), (12, 2), (11, 1), (10, 1), (9, 2)]
    for x, y in path:
        c[(x, y)] = ring
    for x, y in path[1:5]:
        c[(x, y - 0)] = light
    c[(9, 3)] = hook
    c[(8, 3)] = hook
    c[(9, 4)] = hook
    return c


def kraken_banner_pattern():
    c = {}
    paper, edge = hexc("E8E4D8"), hexc("B8B2A0")
    for y in range(1, 15):
        for x in range(3, 13):
            c[(x, y)] = edge if x in (3, 12) or y in (1, 14) else paper
    ink = hexc("3B1F4F")
    ellipse(c, 8, 5.5, 3.0, 2.4, ink, 16, 16)
    c[(7, 5)] = paper
    c[(9, 5)] = paper
    for x in (5, 7, 9, 11):
        for y in range(8, 13):
            c[(x + (1 if y % 2 else 0) - 1, y)] = ink
    return c


# --- banner and shield patterns (white where the dye shows) ---

def sigil(ox, oy, w, h, canvas_w=64, canvas_h=64):
    c = {}
    white = (255, 255, 255, 255)
    cx = ox + w / 2.0
    head_cy = oy + h * 0.30
    ellipse(c, cx, head_cy, w * 0.32, h * 0.17, white, canvas_w, canvas_h)
    for sign in (-1, 1):
        ex = int(cx + sign * w * 0.13 - (1 if sign < 0 else 0))
        ey = int(head_cy - h * 0.02)
        for dx in range(2 if w > 15 else 1):
            for dy in range(2 if w > 15 else 1):
                c.pop((ex + dx, ey + dy), None)
    thick = 2 if w > 15 else 1
    count = 6
    for k in range(count):
        base_x = cx + (k - (count - 1) / 2.0) * (w * 0.62 / (count - 1))
        for step in range(int(h * 0.50)):
            t = step / (h * 0.50)
            y = head_cy + h * 0.12 + step
            x = base_x + math.sin(t * 5.0 + k * 1.3) * (w * 0.09)
            for dx in range(thick):
                if ox <= int(x) + dx < ox + w and y < oy + h:
                    c[(int(x) + dx, int(y))] = white
    return c


def main(out: Path):
    for name, fn in [("kraken_beak", kraken_beak), ("kraken_tentacle", kraken_tentacle), ("abyssal_ink", abyssal_ink),
                     ("abyssal_lure", abyssal_lure), ("kraken_grasp", kraken_grasp), ("kraken_banner_pattern", kraken_banner_pattern)]:
        write_png(out / "item" / f"{name}.png", fn(), 16, 16)
    write_png(out / "entity" / "banner" / "kraken.png", sigil(1, 1, 20, 40), 64, 64)
    write_png(out / "entity" / "shield" / "kraken.png", sigil(1, 1, 12, 22), 64, 64)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
