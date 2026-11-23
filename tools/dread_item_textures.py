"""Pixel-art item, block and armour textures of the Dread content (M3).

Usage: python -I tools/dread_item_textures.py <assets/iaf_legends/textures dir>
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
    """Up to 16 strings of 16 chars; '.' is transparent, other chars index the palette. Centred vertically to 16x16."""
    top = (16 - len(rows)) // 2
    rows = ["." * 16] * top + list(rows) + ["." * 16] * (16 - len(rows) - top)
    return [[hexc(palette[c]) if c != "." else (0, 0, 0, 0) for c in row.ljust(16, ".")[:16]] for row in rows]


ICE = {"a": "E0F7FF", "b": "A8E4FF", "c": "5FA8D3", "d": "24466E", "k": "14161C", "s": "4A5A72", "w": "E8ECF2",
       "g": "C8D0DA", "r": "8C1C2C", "R": "C0303E", "o": "6C4F2E", "y": "F3E3A0"}

ITEMS = {
    "dread_queen_crown": [
        "................",
        "................",
        "................",
        "....a...a...a...",
        "...aba.aba.aba..",
        "...abaaabaaaba..",
        "...abbbbbbbbba..",
        "...cbbbcbcbbbc..",
        "...cccccdcccccc.",
        "...dddddddddddd.",
        "................",
    ],
    "dread_queen_heart": [
        "................",
        "................",
        "....dd....dd....",
        "...dbbd..dbbd...",
        "..dbaabddbbbbd..",
        "..dbaabbbbbbbd..",
        "..dbbbbbbbbbcd..",
        "...dbbbbbbbcd...",
        "....dbbbbbcd....",
        ".....dbbbcd.....",
        "......dbcd......",
        ".......dd.......",
    ],
    "black_frost_scales": [
        "................",
        "................",
        "...kk......kk...",
        "..kssk....kssk..",
        ".kscbsk..kscbsk.",
        ".kscbsk..kscbsk.",
        "..kssk....kssk..",
        "...kk..kk..kk...",
        "......kssk......",
        ".....kscbsk.....",
        ".....kscbsk.....",
        "......kssk......",
        ".......kk.......",
    ],
    "black_frost_blood": [
        "................",
        "......kkkk......",
        "......kgwk......",
        ".......kk.......",
        "......kggk......",
        ".....kgddgk.....",
        "....kgdccdgk....",
        "....kdcbbcdk....",
        "....kdcbacdk....",
        "....kdccccdk....",
        ".....kddddk.....",
        "......kkkk......",
    ],
    "dreadsteel_ingot": [
        "................",
        "................",
        "................",
        "................",
        "......kkkkkk....",
        ".....kbaaabck...",
        "....kbaabbcsk...",
        "...kbaabbccsk...",
        "..kccbbccssk....",
        "..ksssssssk.....",
        "...kkkkkkk......",
    ],
    "dreadsteel_sword": [
        ".............kk.",
        "............kak.",
        "...........kabk.",
        "..........kabk..",
        ".........kabk...",
        "........kabk....",
        ".......kabk.....",
        "......kabk......",
        "..ks.kabk.......",
        "...kscbk........",
        "....kck.........",
        "...ksokk........",
        "..ko.kk.........",
        ".ko.............",
        "kk..............",
    ],
    "eye_of_the_dread": [
        "................",
        "................",
        "................",
        ".....kkkkkk.....",
        "....kccccccck...",
        "...kcbbaabbck...",
        "...kcbadkabck...",
        "...kcbakkabck...",
        "...kcbbaabbck...",
        "....kccccccck...",
        ".....kkkkkk.....",
    ],
    "frostbone_helmet": [
        "................",
        "................",
        "................",
        "....wwwwwwww....",
        "...wgggbbgggw...",
        "...wgbbaabbgw...",
        "...wgk....kgw...",
        "...wgk....kgw...",
        "...wwk....kww...",
    ],
    "frostbone_chestplate": [
        "................",
        "..www......www..",
        "..wgww....wwgw..",
        "..wggwwwwwwggw..",
        "...wggbbbbggw...",
        "...wgbbaabbgw...",
        "...wggbbbbggw...",
        "...wgggggggggw..",
        "...wggwwwwggw...",
        "...wggggggggw...",
        "...wwwwwwwwww...",
    ],
    "frostbone_leggings": [
        "................",
        "....wwwwwwww....",
        "....wggbbggw....",
        "....wgbwwbgw....",
        "....wgw..wgw....",
        "....wgw..wgw....",
        "....wbw..wbw....",
        "....wgw..wgw....",
        "....www..www....",
    ],
    "frostbone_boots": [
        "................",
        "................",
        "................",
        "................",
        "...www....www...",
        "...wgw....wgw...",
        "...wbw....wbw...",
        "..wwgw...wwgw...",
        "..wgbw...wgbw...",
        "..wwww...wwww...",
    ],
}


def stone(rnd, base=("2B3442", "333D4D", "262E3A")):
    return [[hexc(rnd.choice(base)) for _ in range(16)] for _ in range(16)]


def altar_textures(out: Path):
    rnd = random.Random(11)
    top = stone(rnd)
    for i in range(16):
        top[0][i] = top[15][i] = top[i][0] = top[i][15] = hexc("18 1D 26".replace(" ", ""))
    # glowing rune circle
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 4.2 < d < 5.4:
                top[y][x] = hexc("7FE3FF")
            elif d < 1.6:
                top[y][x] = hexc("C8F6FF")
    png(out / "block" / "dread_altar_top.png", top)
    side = stone(rnd)
    for x in range(16):
        side[0][x] = side[1][x] = hexc("4A586C")
        side[14][x] = side[15][x] = hexc("18 1D 26".replace(" ", ""))
    for y in range(4, 12):
        side[y][7] = side[y][8] = hexc("5FA8D3")
    png(out / "block" / "dread_altar_side.png", side)
    png(out / "block" / "dread_altar_bottom.png", stone(rnd))


def armour_layers(out: Path):
    rnd = random.Random(5)
    t = (0, 0, 0, 0)
    # crown: only an icy band with spikes around the head (helmet + hat overlay regions)
    crown = [[t] * 64 for _ in range(32)]
    for x in range(0, 32):
        for y in (8, 9):
            crown[y][x] = hexc(rnd.choice(["A8E4FF", "E0F7FF", "5FA8D3"]))
    for x in range(32, 64):
        if x % 3 == 0:
            crown[8][x] = hexc("E0F7FF")
            crown[9][x] = hexc("A8E4FF")
    png(out / "models" / "armor" / "dread_crown_layer_1.png", crown)
    png(out / "models" / "armor" / "dread_crown_layer_2.png", [[t] * 64 for _ in range(32)])
    # frostbone: bone white plates with icy veins
    for layer in (1, 2):
        px = [[hexc(rnd.choice(["E8ECF2", "C8D0DA", "DCE2EA"])) for _ in range(64)] for _ in range(32)]
        for y in range(32):
            for x in range(64):
                if (x * 3 + y * 5) % 17 == 0:
                    px[y][x] = hexc("5FA8D3")
                elif (x + y * 2) % 23 == 0:
                    px[y][x] = hexc("A8E4FF")
        if layer == 1:
            # open visor in the helmet front
            for y in range(11, 15):
                for x in range(9, 15):
                    px[y][x] = t
        png(out / "models" / "armor" / f"frostbone_layer_{layer}.png", px)


def main(out: Path):
    for name, rows in ITEMS.items():
        png(out / "item" / f"{name}.png", art(rows, ICE))
    altar_textures(out)
    armour_layers(out)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
