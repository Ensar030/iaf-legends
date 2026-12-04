"""Assets of the vampire content: GeckoLib models, animations, entity textures, item/block textures, banner, armour.

Usage: python -I tools/vampire_assets.py <src/main/resources/assets/iaf_legends dir>
"""
import json
import math
import random
import struct
import sys
import zlib
from pathlib import Path

W = H = 128


def hexc(s, a=255):
    return [int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a]


def shade(c, f):
    return [max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), c[3]]


def write_png(path: Path, pixels):
    h, w = len(pixels), len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in pixels)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def blank(w, h):
    return [[[0, 0, 0, 0] for _ in range(w)] for _ in range(h)]


# --- models ---
# name -> (bone, (w, h, d), origin, role)
CAVE = {
    "torso": ("body", (6, 8, 4), (-3, 6, -2), "cloak"),
    "robe": ("body", (7, 7, 5), (-3.5, 1, -2.5), "cloak2"),
    "head": ("head", (6, 6, 6), (-3, 14, -3), "head"),
    "hood": ("head", (6.6, 2.6, 6.6), (-3.3, 18.2, -3.3), "cloak"),
    "ear_l": ("head", (1, 4, 2), (3, 15, -1), "skin"),
    "ear_r": ("head", (1, 4, 2), (-4, 15, -1), "skin"),
    "wing_l": ("wing_l", (12, 14, 0.6), (2, 5, 1.5), "wingm"),
    "wing_r": ("wing_r", (12, 14, 0.6), (-14, 5, 1.5), "wingm"),
    "leg_l": ("leg_l", (2, 4, 2), (0.5, 0, -1), "cloak2"),
    "leg_r": ("leg_r", (2, 4, 2), (-2.5, 0, -1), "cloak2"),
}
CAVE_BONES = [("root", None, [0, 0, 0]), ("body", "root", [0, 10, 0]), ("head", "body", [0, 14, 0]),
              ("wing_l", "body", [3, 13, 1.5]), ("wing_r", "body", [-3, 13, 1.5]),
              ("leg_l", "body", [1.5, 6, 0]), ("leg_r", "body", [-1.5, 6, 0])]

CASTLE = {
    "torso": ("body", (8, 12, 4), (-4, 12, -2), "cloth"),
    "waistcoat": ("body", (4, 10, 0.5), (-2, 13, -2.5), "lining"),
    "coat_skirt": ("body", (9, 7, 5), (-4.5, 8, -2.5), "cloth"),
    "collar": ("body", (10, 4, 6), (-5, 22, -3), "collar"),
    "head": ("head", (8, 8, 8), (-4, 24, -4), "head"),
    "hair": ("head", (8.4, 4.4, 8.4), (-4.2, 27.8, -4.2), "hair"),
    "ear_l": ("head", (1, 3, 2), (4, 26, -1), "head"),
    "ear_r": ("head", (1, 3, 2), (-5, 26, -1), "head"),
    "arm_l": ("arm_l", (4, 9, 4), (4, 13, -2), "cloth2"),
    "hand_l": ("arm_l", (3.6, 3, 3.6), (4.2, 10, -1.8), "hand"),
    "arm_r": ("arm_r", (4, 9, 4), (-8, 13, -2), "cloth2"),
    "hand_r": ("arm_r", (3.6, 3, 3.6), (-7.8, 10, -1.8), "hand"),
    "leg_l": ("leg_l", (4, 9, 4), (0, 3, -2), "cloth"),
    "boot_l": ("leg_l", (4.4, 3, 4.6), (-0.2, 0, -2.3), "boot"),
    "leg_r": ("leg_r", (4, 9, 4), (-4, 3, -2), "cloth"),
    "boot_r": ("leg_r", (4.4, 3, 4.6), (-4.2, 0, -2.3), "boot"),
    "cape": ("cape", (8, 14, 1), (-4, 8, 2.5), "cape"),
    "wing_l": ("wing_l", (18, 20, 0.6), (2, 8, 0.5), "wingm"),
    "wing_r": ("wing_r", (18, 20, 0.6), (-20, 8, 0.5), "wingm"),
}
CASTLE_BONES = [("root", None, [0, 0, 0]), ("body", "root", [0, 12, 0]), ("head", "body", [0, 24, 0]),
                ("arm_l", "body", [5, 22, 0]), ("arm_r", "body", [-5, 22, 0]),
                ("leg_l", "root", [2, 12, 0]), ("leg_r", "root", [-2, 12, 0]), ("cape", "body", [0, 24, 2.5]),
                ("wing_l", "body", [3, 21, 2.5]), ("wing_r", "body", [-3, 21, 2.5])]


def pack(cubes):
    """Shelf-packs the box-UV layouts of all cubes into the texture; returns name -> (u, v)."""
    x = y = shelf = 0
    out = {}
    for name, (_, (w, h, d), _, _) in cubes.items():
        cw, ch = int(math.ceil(2 * d + 2 * w)), int(math.ceil(d + h))
        if x + cw > W:
            x, y, shelf = 0, y + shelf, 0
        out[name] = (x, y)
        x += cw
        shelf = max(shelf, ch)
    return out


def geometry(identifier, bones, cubes, uvs):
    result = []
    for name, parent, pivot in bones:
        bone = {"name": name, "pivot": pivot}
        if parent:
            bone["parent"] = parent
        owned = [{"origin": list(origin), "size": list(size), "uv": list(uvs[cube])}
                 for cube, (b, size, origin, _) in cubes.items() if b == name]
        if owned:
            bone["cubes"] = owned
        result.append(bone)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": identifier, "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 6, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1, 0]},
        "bones": result}]}


def keys(*frames):
    return {str(t): list(v) for t, v in frames}


def anim(length, loop, bones):
    out = {"animation_length": length, "bones": bones}
    if loop:
        out["loop"] = True
    return out


def swing(bone, length, amount):
    return {"rotation": keys((0.0, (amount, 0, 0)), (length / 2, (-amount, 0, 0)), (length, (amount, 0, 0)))}


def cave_animations():
    flap = lambda s, a: {"rotation": keys((0.0, (0, 0, -a * s)), (0.4, (0, 0, a * s)), (0.8, (0, 0, -a * s)))}
    return {"format_version": "1.8.0", "animations": {
        "animation.cave_vampire.fly": anim(0.8, True, {
            "wing_l": flap(1, 40), "wing_r": flap(-1, 40),
            "body": {"position": keys((0.0, (0, 0, 0)), (0.4, (0, 1, 0)), (0.8, (0, 0, 0)))}}),
        "animation.cave_vampire.idle": anim(1.6, True, {
            "wing_l": {"rotation": keys((0.0, (0, 0, -8)), (0.8, (0, 0, 8)), (1.6, (0, 0, -8)))},
            "wing_r": {"rotation": keys((0.0, (0, 0, 8)), (0.8, (0, 0, -8)), (1.6, (0, 0, 8)))}}),
        "animation.cave_vampire.bite": anim(0.4, False, {
            "head": {"rotation": keys((0.0, (0, 0, 0)), (0.15, (35, 0, 0)), (0.4, (0, 0, 0)))}}),
    }}


def castle_animations():
    return {"format_version": "1.8.0", "animations": {
        "animation.castle_vampire.idle": anim(4.0, True, {
            "cape": {"rotation": keys((0.0, (4, 0, 0)), (2.0, (9, 0, 0)), (4.0, (4, 0, 0)))},
            "wing_l": {"rotation": keys((0.0, (0, 12, 0)), (2.0, (0, 20, 0)), (4.0, (0, 12, 0)))},
            "wing_r": {"rotation": keys((0.0, (0, -12, 0)), (2.0, (0, -20, 0)), (4.0, (0, -12, 0)))},
            "arm_l": {"rotation": keys((0.0, (0, 0, -3)), (2.0, (2, 0, -5)), (4.0, (0, 0, -3)))},
            "arm_r": {"rotation": keys((0.0, (0, 0, 3)), (2.0, (2, 0, 5)), (4.0, (0, 0, 3)))}}),
        "animation.castle_vampire.walk": anim(1.0, True, {
            "leg_l": swing("leg_l", 1.0, 32), "leg_r": swing("leg_r", 1.0, -32),
            "arm_l": swing("arm_l", 1.0, -28), "arm_r": swing("arm_r", 1.0, 28),
            "wing_l": {"rotation": keys((0.0, (0, 18, 0)), (0.5, (0, 34, 0)), (1.0, (0, 18, 0)))},
            "wing_r": {"rotation": keys((0.0, (0, -18, 0)), (0.5, (0, -34, 0)), (1.0, (0, -18, 0)))},
            "cape": {"rotation": keys((0.0, (12, 0, 0)), (0.5, (22, 0, 0)), (1.0, (12, 0, 0)))}}),
        "animation.castle_vampire.attack": anim(0.5, False, {
            "arm_r": {"rotation": keys((0.0, (0, 0, 0)), (0.15, (-100, 0, 0)), (0.5, (0, 0, 0)))},
            "head": {"rotation": keys((0.0, (0, 0, 0)), (0.15, (18, 0, 0)), (0.5, (0, 0, 0)))}}),
        "animation.castle_vampire.cast": anim(0.9, False, {
            "arm_l": {"rotation": keys((0.0, (0, 0, 0)), (0.2, (-140, 0, -10)), (0.7, (-140, 0, -10)), (0.9, (0, 0, 0)))},
            "arm_r": {"rotation": keys((0.0, (0, 0, 0)), (0.2, (-140, 0, 10)), (0.7, (-140, 0, 10)), (0.9, (0, 0, 0)))}}),
    }}


# --- entity textures ---
PALETTES = {
    "cave_vampire": dict(skin="8E8A94", wing="4A4250", head="9A98A2", eye="FF2A2A", fang="F4F4F4", cloak="5E4A38", cloak2="4A3A2C", wingm="5A463A"),
    "castle_vampire": dict(cloth="17131D", cloth2="241E2C", cape="7A1020", hair="1A1218", head="D8D2DC", eye="E01A2A", fang="F4F4F4",
                           lining="8E1226", collar="17131D", hand="D8D2DC", boot="0E0B12", wingm="BDB8C6"),
    "vampire_lord": dict(cloth="3A0B14", cloth2="5A1222", cape="2A0A10", hair="E0E0E8", head="C8BFD0", eye="FFD34A", fang="F4F4F4",
                         lining="B01830", collar="2A0A10", hand="C8BFD0", boot="1A0508", wingm="6A1A28"),
}


def faces(u, v, w, h, d):
    w, h, d = int(math.ceil(w)), int(math.ceil(h)), int(math.ceil(d))
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "west": (u + d + w, v + d, d, h), "south": (u + d + w + d, v + d, w, h)}


def fill(tex, rect, color, rng, gradient=True):
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            f = (0.9 + rng.random() * 0.2) * (1.08 - 0.16 * y / max(1, h - 1) if gradient else 1.0)
            tex[y0 + y][x0 + x] = shade(color, f)


FACE = ["HHHHHHHH",
        "HHHHHHHH",
        "HSSSSSSH",
        "SBBSSBBS",
        "SRrSSrRS",
        "SSSnnSSS",
        "SMWMMWMS",
        "SSSMMSSS"]


def face_art(tex, glow, rect, palette):
    x0, y0, fw, fh = rect
    skin, hair = hexc(palette["head"]), hexc(palette["hair"])
    colors = {"H": hair, "S": skin, "B": shade(hair, 1.1), "R": hexc(palette["eye"]), "r": hexc("2A0408"),
              "n": shade(skin, 0.82), "M": hexc("3A0A12"), "W": hexc("F4F4F4")}
    for y, row in enumerate(FACE):
        for x, ch in enumerate(row):
            tex[y0 + y][x0 + x] = colors[ch]
            if ch == "R":
                glow[y0 + y][x0 + x] = hexc(palette["eye"])


def wing_art(tex, rect, face, color, rng, name="wing_l"):
    """A bat wing: pale membrane with dark struts fanning out from the shoulder."""
    x0, y0, fw, fh = rect
    if face not in ("north", "south"):  # the thin edges of the membrane stay invisible
        for y in range(fh):
            for x in range(fw):
                tex[y0 + y][x0 + x] = [0, 0, 0, 0]
        return
    for y in range(fh):
        for x in range(fw):
            tex[y0 + y][x0 + x] = shade(color, 0.86 + 0.2 * rng.random())
    if fw > 6:
        for k in range(4):
            for t in range(fw):
                yy = int(t * (k * 0.45 + 0.1)) if k < 3 else fh - 1 - int(t * 0.1)
                if 0 <= yy < fh:
                    tex[y0 + yy][x0 + t] = shade(color, 0.42)
        for y in range(fh):
            tex[y0 + y][x0 + fw - 1] = shade(color, 0.5)
        if face in ("north", "south"):  # cut the bat-wing silhouette: tall at the shoulder, scalloped and short at the tip
            left = name.endswith("_l")
            for y in range(fh):
                for x in range(fw):
                    u = x / (fw - 1)
                    outer = (1 - u) if (face == "north") == left else u
                    reach = 1.0 - 0.78 * outer - 0.13 * abs(math.sin(outer * 3 * math.pi))
                    if y / (fh - 1) > reach:
                        tex[y0 + y][x0 + x] = [0, 0, 0, 0]


def entity_texture(cubes, uvs, palette, seed):
    rng = random.Random(seed)
    tex, glow = blank(W, H), blank(W, H)
    for name, (_, (w, h, d), _, role) in cubes.items():
        color = hexc(palette[role]) if role in palette else hexc(palette.get("skin", "888888"))
        for face, rect in faces(*uvs[name], w, h, d).items():
            fill(tex, rect, color, rng)
            if role == "head" and face == "north" and rect[2] == 8 and rect[3] == 8:
                face_art(tex, glow, rect, palette)
                continue
            if role == "wingm":
                wing_art(tex, rect, face, color, rng, name)
                continue
            if role == "collar" and face == "up":
                fill(tex, rect, hexc(palette["lining"]), rng)
            if role == "head" and face == "north":
                x0, y0, fw, fh = rect
                ey = y0 + max(1, fh // 2 - 1)
                for ex in (x0 + fw // 4, x0 + fw - fw // 4 - 1):
                    tex[ey][ex] = hexc(palette["eye"])
                    glow[ey][ex] = hexc(palette["eye"])
                    if fw >= 8:
                        tex[ey][ex + 1 if ex < x0 + fw // 2 else ex - 1] = hexc(palette["eye"])
                        glow[ey][ex + 1 if ex < x0 + fw // 2 else ex - 1] = hexc(palette["eye"])
                my = y0 + fh - 2
                for mx in range(x0 + fw // 4, x0 + fw - fw // 4):
                    tex[my][mx] = hexc("3A0A12")
                for fx in (x0 + fw // 3, x0 + fw - fw // 3 - 1):
                    tex[my + 1][fx] = hexc(palette["fang"])
    return tex, glow


# --- items ---

def rows_to_px(rows, palette, w=16, h=16):
    px = blank(w, h)
    top = (h - len(rows)) // 2
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch != ".":
                px[top + y][x] = palette[ch]
    return px


def fang():
    return rows_to_px([
        "................", "...WWWWWWWW.....", "..WWWWWWWWWW....", "..WLWWWWWWWS....", "...WWWWWWWS.....", "...WWWWWWS......",
        "....WWWWS.......", "....WWWWS.......", ".....WWS........", ".....WWS........", "......WS........", "......W.........",
        "................"], {"W": hexc("F4F0E4"), "L": hexc("FFFFFF"), "S": hexc("C9C0A8")})


def vial():
    return rows_to_px([
        "................", ".....KKKK.......", ".....KGGK.......", "......GG........", ".....GGGG.......", "....GRRRRG......",
        "...GRRrRRRG.....", "...GRRRRRRG.....", "...GRRRRRRG.....", "...GRRRRRRG.....", "....GRRRRG......", ".....GGGG.......",
        "................"], {"K": hexc("6B4A2B"), "G": hexc("BFD7E6"), "R": hexc("A01426"), "r": hexc("D8404F")})


def cloak():
    return rows_to_px([
        "................", "..CC........CC..", "..CCCC....CCCC..", "..CCCCCRRCCCCC..", "..CCCCRRRRCCCC..", "..CCCRRRRRRCCC..",
        "..CCCRRRRRRCCC..", "..CCCRRRRRRCCC..", "..CCCRRRRRRCCC..", "..CCCCRRRRCCCC..", "..CCCCRRRRCCCC..", "...CCCCRRCCCC...",
        "...DCCCCCCCCD...", "................"], {"C": hexc("1C1824"), "R": hexc("8E1226"), "D": hexc("0E0B14")})


def blade():
    px = blank(16, 16)
    for i in range(11):
        x, y = 3 + i, 12 - i
        px[y][x] = hexc("7A0F1E")
        px[y - 1][x] = hexc("C0182E")
        px[y][x + 1] = hexc("360810")
    for i in range(3):
        px[13 - i][2 + i] = hexc("D4AF37")
    px[12][3] = hexc("D4AF37")
    px[13][2] = hexc("5A3A22")
    px[14][1] = hexc("33200F")
    for dx in range(-2, 3):
        px[10 + dx][4 + dx + 1 - 1] = px[10 + dx][4 + dx + 1 - 1]
    return px


def pattern_item():
    px = blank(16, 16)
    for y in range(1, 15):
        for x in range(3, 13):
            px[y][x] = hexc("B8B2A0") if x in (3, 12) or y in (1, 14) else hexc("E8E4D8")
    ink = hexc("3A0B14")
    for x, y in [(8, 6), (8, 7), (8, 8), (7, 5), (9, 5), (5, 6), (6, 5), (10, 5), (11, 6), (5, 8), (6, 9), (7, 8), (9, 8), (10, 9), (11, 8)]:
        px[y][x] = ink
    return px


def garlic_block():
    px = blank(16, 16)
    green, dark, white, shade_w = hexc("5FA23A"), hexc("3F7A28"), hexc("F2EEDC"), hexc("CFC8AC")
    for y in range(3, 11):
        px[y][8] = green
        px[y][7 if y % 2 else 9] = dark
    for dx, dy in [(-3, 3), (3, 4), (-2, 6), (2, 7)]:
        for k in range(3):
            px[4 + dy - k][8 + dx + (k if dx < 0 else -k)] = green
    for x, y in [(7, 2), (8, 1), (9, 2), (8, 2)]:
        px[y][x] = white
    for y in range(11, 15):
        for x in range(5, 12):
            if (x - 8) ** 2 / 9.0 + (y - 12.5) ** 2 / 3.5 <= 1.0:
                px[y][x] = white if x < 9 else shade_w
    px[10][8] = dark
    return px


def sigil(ox, oy, w, h):
    px = blank(64, 64)
    white = [255, 255, 255, 255]
    cx = ox + w / 2.0
    cy = oy + h * 0.45
    for y in range(oy, oy + h):
        for x in range(ox, ox + w):
            nx, ny = (x + 0.5 - cx) / (w / 2.0), (y + 0.5 - cy) / (h / 2.0)
            body = (nx / 0.18) ** 2 + ((ny + 0.05) / 0.38) ** 2 <= 1.0
            head = (nx / 0.17) ** 2 + ((ny + 0.45) / 0.14) ** 2 <= 1.0
            ear = abs(nx) < 0.14 and -0.72 < ny < -0.52 and abs(nx) > 0.04
            wing = abs(nx) > 0.12 and abs(nx) < 0.95 and abs(ny - (0.15 - (abs(nx) - 0.12) * 0.55)) < 0.28 - (abs(nx) - 0.12) * 0.08 \
                and (math.sin(abs(nx) * 14) > -0.35 or ny < 0)
            if body or head or ear or wing:
                px[y][x] = white
    return px


def armour_layers(out: Path):
    rnd = random.Random(33)
    for layer in (1, 2):
        px = [[hexc(rnd.choice(["1C1824", "241D2E", "2E2438", "16111E"])) for _ in range(64)] for _ in range(32)]
        for y in range(32):
            for x in range(64):
                if (x * 3 + y * 5) % 17 == 0:
                    px[y][x] = hexc("8E1226")
                elif (x + y * 2) % 23 == 0:
                    px[y][x] = hexc("D4AF37")
        write_png(out / "textures" / "models" / "armor" / f"vampire_layer_{layer}.png", px)


def main(assets: Path):
    for folder in ("geo/entity", "animations/entity"):
        (assets / folder).mkdir(parents=True, exist_ok=True)
    models = {"cave_vampire": (CAVE, CAVE_BONES, cave_animations()), "castle_vampire": (CASTLE, CASTLE_BONES, castle_animations())}
    uvs = {}
    for name, (cubes, bones, animations) in models.items():
        uvs[name] = pack(cubes)
        (assets / "geo" / "entity" / f"{name}.geo.json").write_text(json.dumps(geometry(f"geometry.{name}", bones, cubes, uvs[name]), indent=2) + "\n", encoding="utf-8")
        (assets / "animations" / "entity" / f"{name}.animation.json").write_text(json.dumps(animations, indent=2) + "\n", encoding="utf-8")
    seeds = {"cave_vampire": 1, "castle_vampire": 2, "vampire_lord": 3}
    for tex_name, palette in PALETTES.items():
        model = "cave_vampire" if tex_name == "cave_vampire" else "castle_vampire"
        tex, glow = entity_texture(models[model][0], uvs[model], palette, seeds[tex_name])
        write_png(assets / "textures" / "entity" / "vampire" / f"{tex_name}.png", tex)
        write_png(assets / "textures" / "entity" / "vampire" / f"{tex_name}_glowmask.png", glow)
    t = assets / "textures"
    for name, px in [("vampire_fang", fang()), ("vial_of_blood", vial()), ("vampire_cloak", cloak()), ("sanguine_blade", blade()),
                     ("vampire_banner_pattern", pattern_item())]:
        write_png(t / "item" / f"{name}.png", px)
    write_png(t / "block" / "garlic.png", garlic_block())
    write_png(t / "entity" / "banner" / "vampire.png", sigil(1, 1, 20, 40))
    write_png(t / "entity" / "shield" / "vampire.png", sigil(1, 1, 12, 22))
    armour_layers(assets)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
