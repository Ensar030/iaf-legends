"""Pixel-art item, block and armour textures of the werewolf content (M4).

Usage: python -I tools/werewolf_item_textures.py <assets/iaf_legends/textures dir>
"""
import random
import struct
import sys
import zlib
from pathlib import Path


def png(path: Path, px):
    w, h = len(px[0]), len(px)
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def hexc(s):
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)


def art(rows, palette):
    """Up to 16 strings of 16 chars; '.' is transparent. Centred vertically to 16x16."""
    top = (16 - len(rows)) // 2
    rows = ["." * 16] * top + list(rows) + ["." * 16] * (16 - len(rows) - top)
    return [[hexc(palette[c]) if c != "." else (0, 0, 0, 0) for c in row.ljust(16, ".")[:16]] for row in rows]


FUR = {"d": "34373F", "g": "62666F", "l": "8E93A0", "w": "D8DCE4", "k": "14161C", "y": "F0C030", "s": "9AA3B4",
       "S": "C8D0DE", "m": "7D88A0", "M": "A9B4CA", "n": "454C60", "f": "E4E8F0", "p": "B8A8E0", "P": "E6DCFA",
       "q": "8A74C4", "G": "3F7A3A", "h": "56A04C"}

ITEMS = {
    "werewolf_pelt": [
        "....dd....dd....",
        "...dggd..dggd...",
        "..dgllgddgllgd..",
        "..dglllggllllgd.",
        ".dgllgllgglllgld",
        ".dglgggllgggllgd",
        ".dgllggllgggglgd",
        "..dgglllllggglgd",
        "..dgglgllglggld.",
        "...dgglgglggld..",
        "....dggllggd....",
        ".....dgdddgd....",
    ],
    "werewolf_fang": [
        "......wwww......",
        ".....wwwwww.....",
        ".....wwSSww.....",
        "......wSSw......",
        "......wSSw......",
        ".......wSw......",
        ".......wSw......",
        "........ww......",
        "........w.......",
    ],
    "wolf_amulet": [
        "......kkkk......",
        ".....k....k.....",
        ".....k....k.....",
        "......k..k......",
        ".......kk.......",
        "......ssss......",
        ".....sSSSSs.....",
        "....sSdSSdSs....",
        "....sSyySySs....",
        "....sSSddSSs....",
        ".....sSSSSs.....",
        "......ssss......",
    ],
    "moonhide_helmet": [
        "................",
        "....nnnnnnnn....",
        "...nmMMffMMmn...",
        "..nmMffMMffMmn..",
        "..nmMMMMMMMMmn..",
        "..nmMn....nMmn..",
        "..nmn......nmn..",
        "..nn........nn..",
    ],
    "moonhide_chestplate": [
        "................",
        "..nnn......nnn..",
        "..nMmnnnnnnmMn..",
        "..nMmMffffMmMn..",
        "..nmmMMffMMmmn..",
        "...nmMMMMMMmn...",
        "...nmMfMMfMmn...",
        "...nmMMMMMMmn...",
        "...nmMMffMMmn...",
        "...nmmMMMMmmn...",
        "...nnnnnnnnnn...",
    ],
    "moonhide_leggings": [
        "................",
        "....nnnnnnnn....",
        "....nmMMMMmn....",
        "....nmMffMmn....",
        "....nmnnnnmn....",
        "....nmn..nmn....",
        "....nMn..nMn....",
        "....nmn..nmn....",
        "....nnn..nnn....",
    ],
    "moonhide_boots": [
        "................",
        "................",
        "................",
        "................",
        "...nnn....nnn...",
        "...nmn....nmn...",
        "...nMn....nMn...",
        "..nnmn...nnmn...",
        "..nmfMn..nmfMn..",
        "..nnnnn..nnnnn..",
    ],
}

WOLFSBANE = [
    "................",
    "................",
    ".....pP.........",
    "....pPPp...pP...",
    "....PppP..pPPp..",
    ".....pq.....Pp..",
    ".....G.....hG...",
    "...pP.G...hG.pP.",
    "..pPPpG..hGpPPp.",
    "...Pq.GGhG.Pq...",
    ".......GhG......",
    "......GGhG......",
    ".......GG.......",
    ".......GG.......",
    "......GGGG......",
    "................",
]


def armour_layers(out: Path):
    rnd = random.Random(21)
    for layer in (1, 2):
        px = [[hexc(rnd.choice(["7D88A0", "8A93A8", "A9B4CA", "6F7A92"])) for _ in range(64)] for _ in range(32)]
        for y in range(32):
            for x in range(64):
                if (x * 5 + y * 3) % 13 == 0:
                    px[y][x] = hexc("E4E8F0")
                elif (x + y * 4) % 19 == 0:
                    px[y][x] = hexc("454C60")
        png(out / "models" / "armor" / f"moonhide_layer_{layer}.png", px)


def main(out: Path):
    for name, rows in ITEMS.items():
        png(out / "item" / f"{name}.png", art(rows, FUR))
    png(out / "block" / "wolfsbane.png", art(WOLFSBANE, FUR))
    armour_layers(out)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
