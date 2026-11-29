"""Assets of the goblins: models, animations, tribe textures, items, banner, crown armour layer.

Usage: python -I tools/goblin_assets.py <src/main/resources/assets/iaf_legends dir>
"""
import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import vampire_assets as v  # noqa: E402  (shares the box-UV packer and painters)

GOB = {
    "torso": ("body", (6, 7, 4), (-3, 6, -2), "cloth"),
    "belt": ("body", (6.4, 1.4, 4.4), (-3.2, 6.5, -2.2), "cloth2"),
    "head": ("head", (7, 6, 6), (-3.5, 13, -3), "head"),
    "nose": ("head", (2, 2, 1.5), (-1, 14, -4.5), "head"),
    "ear_l": ("head", (3, 1.5, 1), (3.5, 16, -0.5), "head"),
    "ear_r": ("head", (3, 1.5, 1), (-6.5, 16, -0.5), "head"),
    "arm_l": ("arm_l", (2, 6, 2), (3, 7, -1), "skin"),
    "arm_r": ("arm_r", (2, 6, 2), (-5, 7, -1), "skin"),
    "blade": ("arm_r", (1, 1, 5), (-4.5, 7, -6), "blade"),
    "leg_l": ("leg_l", (2.6, 6, 2.6), (0.2, 0, -1.3), "cloth2"),
    "leg_r": ("leg_r", (2.6, 6, 2.6), (-2.8, 0, -1.3), "cloth2"),
}
CHIEF_EXTRA = {
    "band": ("head", (7.6, 1.2, 6.6), (-3.8, 18.2, -3.3), "feather"),
    "feather_a": ("head", (1, 5, 1), (-0.5, 19.4, 2.2), "feather"),
    "feather_b": ("head", (1, 4, 1), (2.2, 19.4, 1.6), "feather"),
    "feather_c": ("head", (1, 4, 1), (-3.2, 19.4, 1.6), "feather"),
}
KING_EXTRA = {
    "crown": ("head", (7.4, 2, 6.4), (-3.7, 18.8, -3.2), "gold"),
    "point_a": ("head", (1.2, 2, 1.2), (-3.5, 20.8, -3.0), "gold"),
    "point_b": ("head", (1.2, 2, 1.2), (2.3, 20.8, -3.0), "gold"),
    "point_c": ("head", (1.2, 2, 1.2), (-0.6, 20.8, -3.0), "gold"),
    "point_d": ("head", (1.2, 2, 1.2), (-0.6, 20.8, 1.8), "gold"),
}
BONES = [("root", None, [0, 0, 0]), ("body", "root", [0, 6, 0]), ("head", "body", [0, 13, 0]),
         ("arm_l", "body", [4, 12.5, 0]), ("arm_r", "body", [-4, 12.5, 0]),
         ("leg_l", "root", [1.5, 6, 0]), ("leg_r", "root", [-1.5, 6, 0])]


def animations():
    return {"format_version": "1.8.0", "animations": {
        "animation.goblin.idle": v.anim(3.0, True, {
            "arm_l": {"rotation": v.keys((0.0, (0, 0, -4)), (1.5, (3, 0, -7)), (3.0, (0, 0, -4)))},
            "arm_r": {"rotation": v.keys((0.0, (0, 0, 4)), (1.5, (3, 0, 7)), (3.0, (0, 0, 4)))},
            "head": {"rotation": v.keys((0.0, (0, -6, 0)), (1.5, (0, 6, 0)), (3.0, (0, -6, 0)))}}),
        "animation.goblin.walk": v.anim(0.7, True, {
            "leg_l": v.swing("leg_l", 0.7, 38), "leg_r": v.swing("leg_r", 0.7, -38),
            "arm_l": v.swing("arm_l", 0.7, -32), "arm_r": v.swing("arm_r", 0.7, 32),
            "body": {"position": v.keys((0.0, (0, 0, 0)), (0.35, (0, 0.6, 0)), (0.7, (0, 0, 0)))}}),
        "animation.goblin.attack": v.anim(0.4, False, {
            "arm_r": {"rotation": v.keys((0.0, (-60, 0, 0)), (0.12, (-100, 0, 0)), (0.4, (0, 0, 0)))},
            "body": {"rotation": v.keys((0.0, (0, 0, 0)), (0.12, (10, -12, 0)), (0.4, (0, 0, 0)))}}),
        "animation.goblin.throw": v.anim(0.6, False, {
            "arm_r": {"rotation": v.keys((0.0, (0, 0, 0)), (0.2, (-170, 0, 0)), (0.35, (-30, 0, 0)), (0.6, (0, 0, 0)))}}),
    }}


def palette(tribe_color, cave, leader=None):
    skin = "8C9AA6" if cave else "6FA14A"
    base = dict(skin=skin, head=skin, cloth=tribe_color, blade="9AA0A8", gold="D4AF37", feather="C0392B",
                eye="FFE14A" if cave else "F0F0E0", fang="F4F4F4")
    cloth = v.hexc(tribe_color)
    base["cloth2"] = "%02X%02X%02X" % tuple(int(c * 0.6) for c in cloth[:3])
    if leader == "chief":
        base.update(cloth="4A3A22", cloth2="2A2014", feather="D8433A")
    if leader == "king":
        base.update(cloth="2A2A33", cloth2="14141A")
    return base


# --- items ---

def dagger():
    px = v.blank(16, 16)
    for i in range(9):
        px[12 - i][3 + i] = v.hexc("8FA08A")
        px[11 - i][3 + i] = v.hexc("5F7A5A")
        px[12 - i][4 + i] = v.hexc("2F3A2C")
    for i in range(3):
        px[13 - i][2 + i] = v.hexc("6B4A2B")
    px[12][4] = v.hexc("B8B8B8")
    px[11][3] = v.hexc("B8B8B8")
    px[14][1] = v.hexc("3A2A18")
    return px


def bomb():
    px = v.blank(16, 16)
    for y in range(16):
        for x in range(16):
            if (x + 0.5 - 7.5) ** 2 + (y + 0.5 - 9.5) ** 2 <= 20:
                px[y][x] = v.hexc("2B2B30")
            if (x + 0.5 - 6.2) ** 2 + (y + 0.5 - 8.0) ** 2 <= 3:
                px[y][x] = v.hexc("5A5A66")
    for x, y in [(8, 4), (9, 3), (10, 3), (10, 2)]:
        px[y][x] = v.hexc("8A6A3A")
    px[1][11] = v.hexc("FFB020")
    px[2][11] = v.hexc("FF6A10")
    px[1][10] = v.hexc("FFE060")
    return px


def totem():
    return v.rows_to_px([
        "................", ".....FFFFF......", "....FRRFRRF.....", ".....WWWWW......", "....WBWWWBW.....", "....WWWWWWW.....",
        ".....WNNNW......", ".....WWWWW......", "......WWW.......", ".....WGGGW......", ".....WWWWW......", "......WWW.......",
        ".....WWWWW......", "................"],
        {"F": v.hexc("D8433A"), "R": v.hexc("F0C040"), "W": v.hexc("8A5A2B"), "B": v.hexc("1A1008"), "N": v.hexc("D8C890"),
         "G": v.hexc("6FA14A")})


def crown():
    return v.rows_to_px([
        "................", "................", "..G...GG...G....", "..GG..GG..GG....", "..GGGGGGGGGG....", "..GRGGGGGGRG....",
        "..GGGGGGGGGG....", "..DDDDDDDDDD....", "................"],
        {"G": v.hexc("E0B83A"), "D": v.hexc("9A7A1E"), "R": v.hexc("C02030")})


def pattern_item():
    px = v.pattern_item()
    ink = v.hexc("2F5A24")
    for y in range(3, 12):
        for x in range(4, 12):
            px[y][x] = v.hexc("E8E4D8")
    for x, y in [(6, 6), (7, 5), (8, 5), (9, 6), (5, 5), (10, 5), (4, 6), (11, 6), (6, 7), (9, 7), (7, 8), (8, 8), (7, 9), (8, 9)]:
        px[y][x] = ink
    return px


def goblin_sigil(ox, oy, w, h):
    px = v.blank(64, 64)
    white = [255, 255, 255, 255]
    cx, cy = ox + w / 2.0, oy + h * 0.45
    for y in range(oy, oy + h):
        for x in range(ox, ox + w):
            nx, ny = (x + 0.5 - cx) / (w / 2.0), (y + 0.5 - cy) / (h / 2.0)
            head = (nx / 0.5) ** 2 + ((ny + 0.05) / 0.3) ** 2 <= 1.0
            ear = 0.45 < abs(nx) < 0.97 and abs(ny + 0.12 - (abs(nx) - 0.45) * 0.5) < 0.1
            eye = (abs(nx) - 0.22) ** 2 / 0.01 + (ny + 0.1) ** 2 / 0.012 <= 1.0
            mouth = abs(nx) < 0.3 and 0.12 < ny < 0.2
            body = abs(nx) < 0.3 and 0.3 < ny < 0.8
            if (head or ear or body) and not eye and not mouth:
                px[y][x] = white
    return px


def crown_layers(out: Path):
    rnd = random.Random(44)
    for layer in (1, 2):
        px = [[v.hexc(rnd.choice(["E0B83A", "D4AF37", "C9A22E", "B8921F"])) for _ in range(64)] for _ in range(32)]
        v.write_png(out / "textures" / "models" / "armor" / f"goblin_crown_layer_{layer}.png", px)


def build_geo(path: Path, cubes, name):
    uvs = v.pack(cubes)
    path.write_text(json.dumps(v.geometry(f"geometry.{name}", BONES, cubes, uvs), indent=2) + "\n", encoding="utf-8")
    return uvs


def main(assets: Path):
    (assets / "geo" / "entity").mkdir(parents=True, exist_ok=True)
    (assets / "animations" / "entity").mkdir(parents=True, exist_ok=True)
    sets = {"goblin": GOB, "goblin_chief": {**GOB, **CHIEF_EXTRA}, "goblin_king": {**GOB, **KING_EXTRA}}
    uvs = {name: build_geo(assets / "geo" / "entity" / f"{name}.geo.json", cubes, name) for name, cubes in sets.items()}
    (assets / "animations" / "entity" / "goblin.animation.json").write_text(json.dumps(animations(), indent=2) + "\n", encoding="utf-8")
    tex_dir = assets / "textures" / "entity" / "goblin"
    tribes = [("6B8F3A", False), ("8A5A2B", False), ("B03030", False), ("6A7480", True), ("7A4FA0", True), ("3F8FA0", True)]
    for i, (color, cave) in enumerate(tribes):
        tex, glow = v.entity_texture(GOB, uvs["goblin"], palette(color, cave), 10 + i)
        v.write_png(tex_dir / f"tribe_{i}.png", tex)
        v.write_png(tex_dir / f"tribe_{i}_glowmask.png", glow)
    for name, leader, cave, tribe in (("goblin_chief", "chief", False, "6B8F3A"), ("goblin_king", "king", True, "6A7480")):
        tex, glow = v.entity_texture(sets[name], uvs[name], palette(tribe, cave, leader), 30 + len(name))
        v.write_png(tex_dir / f"{name}.png", tex)
        v.write_png(tex_dir / f"{name}_glowmask.png", glow)
    t = assets / "textures"
    for name, px in [("goblin_dagger", dagger()), ("goblin_bomb", bomb()), ("chief_totem", totem()), ("king_crown", crown()),
                     ("goblin_banner_pattern", pattern_item())]:
        v.write_png(t / "item" / f"{name}.png", px)
    v.write_png(t / "entity" / "banner" / "goblin.png", goblin_sigil(1, 1, 20, 40))
    v.write_png(t / "entity" / "shield" / "goblin.png", goblin_sigil(1, 1, 12, 22))
    crown_layers(assets)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
