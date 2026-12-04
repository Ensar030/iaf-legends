"""Assets of the Ifrit: GeckoLib model, animations, skin with glowmask, items, altar block.

Usage: python -I tools/ifrit_assets.py <src/main/resources/assets/iaf_legends dir>
"""
import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import vampire_assets as v  # noqa: E402  (shares the box-UV packer and painters)

v.W = v.H = 256  # the Ifrit is big: the packer's default of 128 would not hold his cubes

CUBES = {
    "torso": ("body", (16, 18, 10), (-8, 28, -5), "skin"),
    "breastplate": ("body", (14, 11, 3), (-7, 32, -8), "plate"),
    "core": ("body", (4, 4, 1), (-2, 36, -9), "core"),
    "belt": ("body", (18, 3, 12), (-9, 26, -6), "lava"),
    "tasset": ("body", (10, 6, 2), (-5, 20, -7), "plate"),
    "shoulder_l": ("body", (10, 7, 12), (7, 41, -6), "plate"),
    "shoulder_r": ("body", (10, 7, 12), (-17, 41, -6), "plate"),
    "spike_l": ("body", (3, 7, 3), (11, 48, -1.5), "horn"),
    "spike_r": ("body", (3, 7, 3), (-14, 48, -1.5), "horn"),
    "head": ("head", (10, 10, 10), (-5, 46, -5), "head"),
    "brow": ("head", (11, 2, 2), (-5.5, 52, -6), "plate"),
    "jaw": ("head", (7, 2, 1), (-3.5, 45, -5.5), "plate"),
    "horn_l": ("head", (3, 13, 3), (3, 56, -1.5), "horn"),
    "horn_r": ("head", (3, 13, 3), (-6, 56, -1.5), "horn"),
    "horn_side_l": ("head", (3, 3, 12), (5, 52, -1), "horn"),
    "horn_side_r": ("head", (3, 3, 12), (-8, 52, -1), "horn"),
    "arm_l": ("arm_l", (7, 20, 7), (9, 24, -3.5), "skin"),
    "vambrace_l": ("arm_l", (8, 8, 8), (8.5, 24, -4), "plate"),
    "fist_l": ("arm_l", (9, 9, 9), (8, 15, -4.5), "plate"),
    "arm_r": ("arm_r", (7, 20, 7), (-16, 24, -3.5), "skin"),
    "vambrace_r": ("arm_r", (8, 8, 8), (-16.5, 24, -4), "plate"),
    "fist_r": ("arm_r", (9, 9, 9), (-17, 15, -4.5), "plate"),
    "sword_grip": ("arm_r", (2, 7, 2), (-13.5, 14, -1), "gold"),
    "sword_guard": ("arm_r", (10, 2, 3), (-17.5, 21, -1.5), "gold"),
    "sword_blade": ("arm_r", (4, 30, 1.5), (-14.5, 23, -0.75), "blade"),
    "sword_tip": ("arm_r", (2.5, 6, 1), (-13.75, 53, -0.5), "blade"),
    "flame_a": ("flame_a", (14, 10, 10), (-7, 19, -5), "fire"),
    "flame_b": ("flame_b", (10, 10, 8), (-5, 9, -4), "lava"),
    "flame_c": ("flame_c", (6, 9, 6), (-3, 0, -3), "fire"),
}
# cubes that are turned: name -> (rotation in degrees, pivot)
ROT = {
    "horn_l": ([0, 0, -14], [4.5, 56, 0]), "horn_r": ([0, 0, 14], [-4.5, 56, 0]),
    "horn_side_l": ([0, -22, 0], [6.5, 53, -1]), "horn_side_r": ([0, 22, 0], [-6.5, 53, -1]),
    "spike_l": ([0, 0, -22], [12.5, 48, 0]), "spike_r": ([0, 0, 22], [-12.5, 48, 0]),
    "sword_grip": ([-38, 0, 0], [-12.5, 18, 0]), "sword_guard": ([-38, 0, 0], [-12.5, 18, 0]),
    "sword_blade": ([-38, 0, 0], [-12.5, 18, 0]), "sword_tip": ([-38, 0, 0], [-12.5, 18, 0]),
}
for k in range(8):  # the ring that circles the lord of flame
    a = k * math.pi / 4
    CUBES[f"ring_{k}"] = ("ring", (4, 4, 4), (round(math.cos(a) * 20 - 2, 2), 33, round(math.sin(a) * 20 - 2, 2)), "ring")


def geometry2(identifier, bones, cubes, uvs):
    """Like the shared geometry(), plus the turned cubes in ROT."""
    g = v.geometry(identifier, bones, cubes, uvs)
    by_bone = {}
    for name, (bone, _, _, _) in cubes.items():
        by_bone.setdefault(bone, []).append(name)
    for bone in g["minecraft:geometry"][0]["bones"]:
        for cube, name in zip(bone.get("cubes", []), by_bone.get(bone["name"], [])):
            if name in ROT and any(ROT[name][0]):
                cube["pivot"], cube["rotation"] = ROT[name][1], ROT[name][0]
    return g


BONES = [("root", None, [0, 0, 0]), ("body", "root", [0, 28, 0]), ("head", "body", [0, 46, 0]),
         ("arm_l", "body", [12, 43, 0]), ("arm_r", "body", [-12, 43, 0]),
         ("flame_a", "root", [0, 19, 0]), ("flame_b", "flame_a", [0, 9, 0]), ("flame_c", "flame_b", [0, 4, 0]),
         ("ring", "root", [0, 35, 0])]

PALETTE = dict(skin="2A1A16", armor="43302B", plate="17110F", head="9A241A", horn="14100E", fire="FF6A10", lava="FFB020", ring="F0A820",
               core="FFD060", eye="FFF080", fang="F4F4F4", gold="B8860B", blade="FF8A1A")
GLOW_ROLES = {"fire", "lava", "ring", "core", "blade"}


def animations():
    flap = lambda s: v.keys((0.0, (0, 0, 8 * s)), (2.0, (0, 0, 14 * s)), (4.0, (0, 0, 8 * s)))
    return {"format_version": "1.8.0", "animations": {
        "animation.ifrit.idle": v.anim(4.0, True, {
            "body": {"position": v.keys((0.0, (0, 0, 0)), (2.0, (0, 1.6, 0)), (4.0, (0, 0, 0)))},
            "arm_l": {"rotation": flap(-1)}, "arm_r": {"rotation": flap(1)},
            "head": {"rotation": v.keys((0.0, (0, -5, 0)), (2.0, (0, 5, 0)), (4.0, (0, -5, 0)))},
            "ring": {"rotation": v.keys((0.0, (0, 0, 0)), (4.0, (0, 360, 0)))},
            "flame_a": {"rotation": v.keys((0.0, (0, 0, 3)), (1.0, (0, 0, -3)), (2.0, (0, 0, 3)), (3.0, (0, 0, -3)), (4.0, (0, 0, 3)))},
            "flame_b": {"rotation": v.keys((0.0, (0, 0, -5)), (1.0, (0, 0, 5)), (2.0, (0, 0, -5)), (3.0, (0, 0, 5)), (4.0, (0, 0, -5)))}}),
        "animation.ifrit.cast": v.anim(1.0, False, {
            "arm_l": {"rotation": v.keys((0.0, (0, 0, -10)), (0.3, (-110, 0, -25)), (0.7, (-110, 0, -25)), (1.0, (0, 0, -10)))},
            "arm_r": {"rotation": v.keys((0.0, (0, 0, 10)), (0.3, (-110, 0, 25)), (0.7, (-110, 0, 25)), (1.0, (0, 0, 10)))},
            "head": {"rotation": v.keys((0.0, (0, 0, 0)), (0.3, (-14, 0, 0)), (1.0, (0, 0, 0)))}}),
        "animation.ifrit.slam": v.anim(0.9, False, {
            "arm_l": {"rotation": v.keys((0.0, (0, 0, -10)), (0.3, (-160, 0, -10)), (0.5, (35, 0, -10)), (0.9, (0, 0, -10)))},
            "arm_r": {"rotation": v.keys((0.0, (0, 0, 10)), (0.3, (-160, 0, 10)), (0.5, (35, 0, 10)), (0.9, (0, 0, 10)))},
            "body": {"rotation": v.keys((0.0, (0, 0, 0)), (0.3, (-8, 0, 0)), (0.5, (14, 0, 0)), (0.9, (0, 0, 0)))}}),
    }}


def skin():
    uvs = v.pack(CUBES)
    last = max(uv[1] + math.ceil(CUBES[n][1][2]) + math.ceil(CUBES[n][1][1]) for n, uv in uvs.items())
    assert last <= v.H, f"the packed cubes need {last} rows of the {v.H} available"
    tex, glow = v.entity_texture(CUBES, uvs, PALETTE, 77)
    rng = random.Random(78)
    put = lambda x, y, c, g=True: (tex[y].__setitem__(x, c), g and glow[y].__setitem__(x, list(c)))
    for name, (_, (w, h, d), _, role) in CUBES.items():
        for face, (x0, y0, fw, fh) in v.faces(*uvs[name], w, h, d).items():
            if role in GLOW_ROLES:  # the fire gives light of its own
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        if role == "blade":  # white-hot core, orange edge
                            t = abs((x - x0) - (fw - 1) / 2) / max(1.0, fw / 2)
                            tex[y][x] = v.hexc("FFF2B0") if t < 0.34 else v.hexc("FFB030") if t < 0.75 else v.hexc("E8520C")
                        glow[y][x] = list(tex[y][x])
            elif role == "plate":  # black armour with a glowing orange trim and a few rivets
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        edge = y == y0 + fh - 1 or (y == y0 and face in ("north", "south", "east", "west"))
                        if edge and fw > 5 and fh > 4:
                            put(x, y, v.hexc("B8480F"))
                        elif rng.random() < 0.05:
                            put(x, y, v.hexc("5A4A44"), False)
            elif role in ("skin", "armor"):  # cracks of glowing lava in the charred skin
                for _ in range(max(1, fw * fh // 12)):
                    x, y = x0 + rng.randrange(fw), y0 + rng.randrange(fh)
                    if tex[y][x][3]:
                        put(x, y, v.hexc(rng.choice(["FF6A10", "FF8A20", "C03A08"])))
            elif role == "head":
                if face == "north":  # the demon's face: brow, burning eyes, fangs
                    for y in range(y0, y0 + fh):
                        for x in range(x0, x0 + fw):
                            tex[y][x] = v.shade(v.hexc("9A241A"), 0.92 + 0.16 * rng.random())
                    for x in range(x0 + 1, x0 + 4):
                        put(x, y0 + 3, v.hexc("FFD84A")); put(x, y0 + 4, v.hexc("FF9A20"))
                    for x in range(x0 + fw - 4, x0 + fw - 1):
                        put(x, y0 + 3, v.hexc("FFD84A")); put(x, y0 + 4, v.hexc("FF9A20"))
                    for x in range(x0 + 1, x0 + fw - 1):
                        tex[y0 + 2][x] = v.hexc("4A0E0A")
                    for x in range(x0 + 2, x0 + fw - 2):
                        tex[y0 + 7][x] = v.hexc("2A0505")
                    for x in (x0 + 3, x0 + fw - 4):
                        tex[y0 + 8][x] = v.hexc("F4F4F4")
                else:
                    for y in range(y0, y0 + fh):
                        for x in range(x0, x0 + fw):
                            tex[y][x] = v.shade(v.hexc("8A2016"), 0.9 + 0.2 * rng.random())
            elif role == "horn":
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        tex[y][x] = v.shade(v.hexc("1A1513"), 0.8 + 0.5 * ((y - y0) % 3 == 0))
            elif role == "gold":
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        tex[y][x] = v.shade(v.hexc("C8961A"), 0.85 + 0.3 * rng.random())
    return uvs, tex, glow


def ember():
    return v.rows_to_px([
        "................", ".......OO.......", "......OYYO......", ".....OYYYYO.....", "....OYYWWYYO....", "....OYWWWWYO....",
        "....OYYWWYYO....", ".....OYYYYO.....", "......OOOO......", "................"],
        {"O": v.hexc("C03A08"), "Y": v.hexc("FF8A20"), "W": v.hexc("FFE070")})


def ring():
    px = v.blank(16, 16)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 9)
            if 3.4 <= d <= 5.6:
                px[y][x] = v.hexc("F0A820") if y < 9 else v.hexc("B8780E")
    for x, y in [(6, 2), (7, 2), (8, 2), (9, 2), (7, 1), (8, 1), (7, 3), (8, 3)]:
        px[y][x] = v.hexc("FF4A10")
    px[1][7] = v.hexc("FFE070")
    px[2][8] = v.hexc("FFD060")
    return px


def ash():
    return v.rows_to_px([
        "................", "................", "......GG........", ".....GGLG.......", "....GGLGGG......", "...GGGGLGGGG....", "..GDGGGGGGGDG...",
        "..DDGGGGGGDDD...", "...DDDDDDDDD....", "................"],
        {"G": v.hexc("6A625E"), "L": v.hexc("9A928E"), "D": v.hexc("3A3532")})


def altar_textures():
    rnd = random.Random(5)
    top, side, bottom = v.blank(16, 16), v.blank(16, 16), v.blank(16, 16)
    for y in range(16):
        for x in range(16):
            base = rnd.choice(["1E1816", "241C19", "1A1412"])
            top[y][x] = v.hexc(base)
            side[y][x] = v.hexc(base)
            bottom[y][x] = v.hexc(rnd.choice(["14100E", "181210"]))
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if 5.0 <= d <= 6.0 or (d < 1.8):
                top[y][x] = v.hexc("FF7A18")
            if abs(x - 8) <= 0.6 and 2 <= y <= 13 or abs(y - 8) <= 0.6 and 2 <= x <= 13:
                top[y][x] = v.hexc("FFB030") if d > 1.8 else top[y][x]
    for x in range(16):  # glowing seams in the side
        side[0][x] = v.hexc("C0480E")
        side[8][x] = v.hexc("C0480E")
    for y in range(16):
        side[y][0] = v.hexc("C0480E")
        side[y][8] = v.hexc("C0480E")
    return top, side, bottom


def main(assets: Path):
    for folder in ("geo/entity", "animations/entity", "blockstates", "models/block"):
        (assets / folder).mkdir(parents=True, exist_ok=True)
    uvs, tex, glow = skin()
    (assets / "geo" / "entity" / "ifrit.geo.json").write_text(
        json.dumps(geometry2("geometry.ifrit", BONES, CUBES, uvs), indent=2) + "\n", encoding="utf-8")
    (assets / "animations" / "entity" / "ifrit.animation.json").write_text(json.dumps(animations(), indent=2) + "\n", encoding="utf-8")
    v.write_png(assets / "textures" / "entity" / "ifrit" / "ifrit.png", tex)
    v.write_png(assets / "textures" / "entity" / "ifrit" / "ifrit_glowmask.png", glow)
    t = assets / "textures"
    for name, px in [("primordial_ember", ember()), ("primordial_ring", ring()), ("ifrit_ash", ash())]:
        v.write_png(t / "item" / f"{name}.png", px)
    top, side, bottom = altar_textures()
    v.write_png(t / "block" / "ifrit_altar_top.png", top)
    v.write_png(t / "block" / "ifrit_altar_side.png", side)
    v.write_png(t / "block" / "ifrit_altar_bottom.png", bottom)
    (assets / "blockstates" / "ifrit_altar.json").write_text(json.dumps({"variants": {"": {"model": "iaf_legends:block/ifrit_altar"}}}, indent=2) + "\n", encoding="utf-8")
    (assets / "models" / "block" / "ifrit_altar.json").write_text(json.dumps({
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": "iaf_legends:block/ifrit_altar_top", "bottom": "iaf_legends:block/ifrit_altar_bottom",
                     "side": "iaf_legends:block/ifrit_altar_side"}}, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
