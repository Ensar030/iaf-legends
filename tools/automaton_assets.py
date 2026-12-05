"""Assets of the Automatons: three GeckoLib models (Barb Wheel, Bladeseeker, Creator's mech), animations, textures with glowmasks, items.

Usage: python -I tools/automaton_assets.py <src/main/resources/assets/iaf_legends dir>
"""
import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import vampire_assets as v  # noqa: E402

v.W = v.H = 256
GLOW_ROLES = {"glow", "glass"}
PALETTE = dict(skin="7A5535", plate="8A6240", plate2="4A3020", copper="B8683A", brass="C9A227", glow="E03030", glass="2FA8B8",
               eye="E03030", fang="F4F4F4", pilot="C08A60", iron="7A7E86", blade="B8BCC4")


def barb_cubes():
    c = {
        "frame": ("root", (10, 3, 7), (-5, 12, -3.5), "plate2"),
        "axle": ("wheel", (12, 3, 3), (-6, 6.5, -1.5), "copper"),
        "disc_l": ("wheel", (2, 12, 12), (5, 2, -6), "plate"),
        "disc_r": ("wheel", (2, 12, 12), (-7, 2, -6), "plate"),
        "turret": ("turret", (6, 5, 6), (-3, 15, -3), "plate"),
        "barrel": ("turret", (2, 2, 7), (-1, 16.5, -10), "plate2"),
        "quiver": ("turret", (4, 4, 3), (-2, 15.5, 3), "copper"),
        "sight": ("turret", (2, 1, 1), (-1, 18.5, -3.5), "glow"),
    }
    for i, (x, y, z) in enumerate([(0, 14, -1), (0, 0, -1), (0, 6, 5.5), (0, 6, -7.5)]):
        c[f"barb_l{i}"] = ("wheel", (2, 2.5, 2.5), (5.0, y, z - 0.25 if i < 2 else z), "brass")
        c[f"barb_r{i}"] = ("wheel", (2, 2.5, 2.5), (-7.0, y, z - 0.25 if i < 2 else z), "brass")
    return c


BARB_BONES = [("root", None, [0, 0, 0]), ("wheel", "root", [0, 8, 0]), ("turret", "root", [0, 15, 0])]


def blade_cubes():
    return {
        "torso": ("body", (6, 9, 4), (-3, 12, -2), "plate"),
        "core": ("body", (2.5, 2.5, 1), (-1.25, 16.5, -2.6), "glow"),
        "gear_back": ("body", (6, 6, 1.5), (-3, 14, 2), "brass"),
        "head": ("head", (5, 5, 5), (-2.5, 21, -2.5), "plate2"),
        "visor": ("head", (4, 1, 1), (-2, 23, -3.2), "glow"),
        "arm_l": ("arm_l", (2, 8, 2), (3, 13, -1), "plate2"),
        "blade_l": ("arm_l", (1.2, 18, 3.5), (3.4, -4, -1.75), "blade"),
        "arm_r": ("arm_r", (2, 8, 2), (-5, 13, -1), "plate2"),
        "blade_r": ("arm_r", (1.2, 18, 3.5), (-4.6, -4, -1.75), "blade"),
        "leg_l": ("leg_l", (2.5, 12, 2.5), (0.5, 0, -1.25), "plate2"),
        "leg_r": ("leg_r", (2.5, 12, 2.5), (-3, 0, -1.25), "plate2"),
    }


BLADE_BONES = [("root", None, [0, 0, 0]), ("body", "root", [0, 12, 0]), ("head", "body", [0, 21, 0]),
               ("arm_l", "body", [4, 21, 0]), ("arm_r", "body", [-4, 21, 0]),
               ("leg_l", "root", [1.8, 12, 0]), ("leg_r", "root", [-1.8, 12, 0])]


def creator_cubes():
    return {
        "foot_l": ("leg_l", (14, 6, 18), (6, 0, -10), "plate2"),
        "shin_l": ("leg_l", (8, 22, 8), (9, 6, -4), "plate"),
        "foot_r": ("leg_r", (14, 6, 18), (-20, 0, -10), "plate2"),
        "shin_r": ("leg_r", (8, 22, 8), (-17, 6, -4), "plate"),
        "pelvis": ("body", (30, 6, 16), (-15, 28, -8), "plate2"),
        "torso": ("body", (32, 18, 20), (-16, 34, -10), "plate"),
        "chest_vent": ("body", (12, 3, 1), (-6, 38, -10.6), "glow"),
        "lamp_l": ("body", (3, 3, 1), (5, 44, -10.6), "glow"),
        "lamp_r": ("body", (3, 3, 1), (-8, 44, -10.6), "glow"),
        "cockpit_frame": ("body", (18, 4, 16), (-9, 52, -8), "copper"),
        "pilot": ("body", (8, 9, 8), (-4, 56, -4), "pilot"),
        "post_a": ("body", (2, 12, 2), (-9, 56, -8), "copper"),
        "post_b": ("body", (2, 12, 2), (7, 56, -8), "copper"),
        "post_c": ("body", (2, 12, 2), (-9, 56, 6), "copper"),
        "post_d": ("body", (2, 12, 2), (7, 56, 6), "copper"),
        "canopy": ("body", (20, 2, 16), (-10, 68, -8), "plate2"),
        "backpack": ("body", (24, 18, 8), (-12, 34, 10), "plate2"),
        "stack_a": ("body", (5, 16, 5), (-10, 52, 11), "copper"),
        "stack_b": ("body", (5, 16, 5), (5, 52, 11), "copper"),
        "vent": ("body", (20, 2, 1), (-10, 40, 18.6), "glow"),
        "shoulder_r": ("arm_r", (8, 8, 8), (-24, 44, -4), "brass"),
        "upper_r": ("arm_r", (6, 14, 6), (-27, 36, -3), "plate"),
        "gat_a": ("arm_r", (3, 3, 16), (-28.5, 33, -19), "plate2"),
        "gat_b": ("arm_r", (3, 3, 16), (-24.5, 33, -19), "plate2"),
        "gat_c": ("arm_r", (3, 3, 16), (-26.5, 37, -19), "plate2"),
        "shoulder_l": ("arm_l", (8, 8, 8), (16, 44, -4), "brass"),
        "upper_l": ("arm_l", (6, 16, 6), (21, 34, -3), "plate"),
        "forearm_l": ("arm_l", (7, 8, 7), (20.5, 26, -3.5), "plate2"),
        "axe_haft": ("arm_l", (3, 44, 3), (22.5, 4, -1.5), "plate2"),
        "axe_head": ("arm_l", (3, 20, 14), (22.5, 26, -13), "blade"),
        "axe_back": ("arm_l", (3, 10, 5), (22.5, 31, 1.5), "iron"),
    }


CREATOR_BONES = [("root", None, [0, 0, 0]), ("body", "root", [0, 28, 0]),
                 ("leg_l", "root", [13, 28, 0]), ("leg_r", "root", [-13, 28, 0]),
                 ("arm_r", "body", [-23, 48, 0]), ("arm_l", "body", [23, 48, 0])]


def animations_machine():
    k, a = v.keys, v.anim
    return {"format_version": "1.8.0", "animations": {
        "animation.barb_wheel.idle": a(3.0, True, {
            "turret": {"rotation": k((0.0, (0, -14, 0)), (1.5, (0, 14, 0)), (3.0, (0, -14, 0)))}}),
        "animation.barb_wheel.walk": a(0.6, True, {
            "wheel": {"rotation": k((0.0, (0, 0, 0)), (0.3, (-180, 0, 0)), (0.6, (-360, 0, 0)))},
            "turret": {"position": k((0.0, (0, 0, 0)), (0.3, (0, 0.5, 0)), (0.6, (0, 0, 0)))}}),
        "animation.barb_wheel.attack": a(0.4, False, {
            "wheel": {"rotation": k((0.0, (0, 0, 0)), (0.4, (-360, 0, 0)))}}),
        "animation.barb_wheel.shoot": a(0.4, False, {
            "turret": {"position": k((0.0, (0, 0, 0)), (0.08, (0, 0, 2.5)), (0.4, (0, 0, 0)))}}),
        "animation.bladeseeker.idle": a(3.0, True, {
            "arm_l": {"rotation": k((0.0, (0, 0, -6)), (1.5, (4, 0, -10)), (3.0, (0, 0, -6)))},
            "arm_r": {"rotation": k((0.0, (0, 0, 6)), (1.5, (4, 0, 10)), (3.0, (0, 0, 6)))},
            "head": {"rotation": k((0.0, (0, -8, 0)), (1.5, (0, 8, 0)), (3.0, (0, -8, 0)))}}),
        "animation.bladeseeker.walk": a(0.5, True, {
            "leg_l": v.swing("leg_l", 0.5, 42), "leg_r": v.swing("leg_r", 0.5, -42),
            "arm_l": v.swing("arm_l", 0.5, -30), "arm_r": v.swing("arm_r", 0.5, 30),
            "body": {"position": k((0.0, (0, 0, 0)), (0.25, (0, 0.6, 0)), (0.5, (0, 0, 0)))}}),
        "animation.bladeseeker.attack": a(0.45, False, {
            "arm_r": {"rotation": k((0.0, (-70, 0, 10)), (0.12, (-120, 0, 10)), (0.28, (20, 0, 10)), (0.45, (0, 0, 6)))},
            "arm_l": {"rotation": k((0.0, (0, 0, -6)), (0.2, (-110, 0, -10)), (0.36, (20, 0, -10)), (0.45, (0, 0, -6)))},
            "body": {"rotation": k((0.0, (0, 0, 0)), (0.12, (8, -14, 0)), (0.28, (6, 12, 0)), (0.45, (0, 0, 0)))}}),
        "animation.bladeseeker.shoot": a(0.3, False, {
            "arm_r": {"rotation": k((0.0, (0, 0, 6)), (0.15, (-90, 0, 6)), (0.3, (0, 0, 6)))}}),
    }}


def animations_creator():
    k, a = v.keys, v.anim
    return {"format_version": "1.8.0", "animations": {
        "animation.automaton_creator.idle": a(4.0, True, {
            "body": {"position": k((0.0, (0, 0, 0)), (2.0, (0, 0.8, 0)), (4.0, (0, 0, 0)))},
            "arm_r": {"rotation": k((0.0, (-5, 0, 0)), (2.0, (-8, 0, 0)), (4.0, (-5, 0, 0)))},
            "arm_l": {"rotation": k((0.0, (0, 0, -3)), (2.0, (4, 0, -6)), (4.0, (0, 0, -3)))}}),
        "animation.automaton_creator.walk": a(1.2, True, {
            "leg_l": v.swing("leg_l", 1.2, 24), "leg_r": v.swing("leg_r", 1.2, -24),
            "arm_l": v.swing("arm_l", 1.2, -10), "arm_r": v.swing("arm_r", 1.2, 6),
            "body": {"position": k((0.0, (0, 0, 0)), (0.3, (0, 1.2, 0)), (0.6, (0, 0, 0)), (0.9, (0, 1.2, 0)), (1.2, (0, 0, 0)))}}),
        "animation.automaton_creator.stomp": a(1.2, False, {
            "leg_l": {"rotation": k((0.0, (0, 0, 0)), (0.5, (-55, 0, 0)), (0.8, (-55, 0, 0)), (0.95, (8, 0, 0)), (1.2, (0, 0, 0)))},
            "body": {"rotation": k((0.0, (0, 0, 0)), (0.5, (-6, 0, 0)), (0.95, (8, 0, 0)), (1.2, (0, 0, 0))),
                     "position": k((0.0, (0, 0, 0)), (0.8, (0, 1.5, 0)), (0.95, (0, -2, 0)), (1.2, (0, 0, 0)))},
            "arm_l": {"rotation": k((0.0, (0, 0, 0)), (0.5, (-40, 0, -25)), (0.95, (20, 0, -10)), (1.2, (0, 0, 0)))}}),
        "animation.automaton_creator.volley": a(1.5, False, {
            "arm_r": {"rotation": k((0.0, (0, 0, 0)), (0.25, (-75, 0, 0)), (1.2, (-75, 0, 0)), (1.5, (0, 0, 0))),
                      "position": k((0.0, (0, 0, 0)), (0.4, (0, 0, 0)), (0.5, (0, 0, 1.5)), (0.6, (0, 0, 0)), (0.7, (0, 0, 1.5)),
                                    (0.8, (0, 0, 0)), (0.9, (0, 0, 1.5)), (1.0, (0, 0, 0)), (1.1, (0, 0, 1.5)), (1.2, (0, 0, 0)))},
            "body": {"rotation": k((0.0, (0, 0, 0)), (0.25, (0, 10, 0)), (1.2, (0, 10, 0)), (1.5, (0, 0, 0)))}}),
        "animation.automaton_creator.cast": a(1.5, False, {
            "arm_r": {"rotation": k((0.0, (0, 0, 0)), (0.4, (-150, 0, -15)), (1.1, (-150, 0, -15)), (1.5, (0, 0, 0)))},
            "arm_l": {"rotation": k((0.0, (0, 0, 0)), (0.4, (-150, 0, 15)), (1.1, (-150, 0, 15)), (1.5, (0, 0, 0)))},
            "body": {"position": k((0.0, (0, 0, 0)), (0.6, (0, 2, 0)), (1.1, (0, 2, 0)), (1.5, (0, 0, 0)))}}),
    }}


def skin(cubes, uvs, seed):
    tex, glow = v.entity_texture(cubes, uvs, PALETTE, seed)
    rng = random.Random(seed + 1)
    for name, (_, (w, h, d), _, role) in cubes.items():
        for face, (x0, y0, fw, fh) in v.faces(*uvs[name], w, h, d).items():
            if role in GLOW_ROLES:
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        glow[y][x] = list(tex[y][x])
            elif role in ("plate", "plate2"):  # wooden planks with grain and iron nails
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        if (y - y0) % 4 == 0:
                            tex[y][x] = v.shade(tex[y][x], 0.7)
                        elif rng.random() < 0.12:
                            tex[y][x] = v.shade(tex[y][x], 0.85)
                for _ in range(max(1, fw * fh // 40)):
                    x, y = x0 + rng.randrange(fw), y0 + rng.randrange(fh)
                    tex[y][x] = v.hexc("9A9EA6")
            elif role in ("copper", "brass"):
                for _ in range(max(1, fw * fh // 30)):  # rivets and scratches
                    x, y = x0 + rng.randrange(fw), y0 + rng.randrange(fh)
                    tex[y][x] = v.hexc(rng.choice(["E0C050", "7A5A12", "7A4A28"]))
            elif role == "pilot":  # the creator himself, a villager at the controls
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        tex[y][x] = v.shade(v.hexc("C08A60"), 0.9 + 0.2 * rng.random())
                if face == "north" and fw == 8:
                    for x in range(x0 + 1, x0 + 7):
                        tex[y0 + 2][x] = v.hexc("3A2A1A")                 # one long brow
                    for x in (x0 + 1, x0 + 2, x0 + 5, x0 + 6):
                        tex[y0 + 3][x] = v.hexc("2E7A3A")                 # green eyes
                    for y in range(y0 + 3, y0 + 7):
                        for x in (x0 + 3, x0 + 4):
                            tex[y][x] = v.hexc("A8704A")                  # the big nose
                    for x in range(x0 + 2, x0 + 6):
                        tex[y0 + 7][x] = v.hexc("5A3A22")
                elif face == "up":
                    for y in range(y0, y0 + fh):
                        for x in range(x0, x0 + fw):
                            tex[y][x] = v.hexc("5A3A22")
            elif role in ("blade", "iron"):  # polished steel with a bright edge
                for y in range(y0, y0 + fh):
                    for x in range(x0, x0 + fw):
                        tex[y][x] = v.shade(v.hexc("B8BCC4" if role == "blade" else "7A7E86"), 0.85 + 0.25 * ((x - x0) / max(1, fw)))
    return tex, glow


def write_model(assets, name, bones, cubes, seed):
    uvs = v.pack(cubes)
    last = max(uv[1] + math.ceil(cubes[n][1][2]) + math.ceil(cubes[n][1][1]) for n, uv in uvs.items())
    assert last <= v.H, f"{name}: the packed cubes need {last} rows of the {v.H} available"
    (assets / "geo" / "entity" / f"{name}.geo.json").write_text(
        json.dumps(v.geometry(f"geometry.{name}", bones, cubes, uvs), indent=2) + "\n", encoding="utf-8")
    tex, glow = skin(cubes, uvs, seed)
    out = assets / "textures" / "entity" / "automaton"
    v.write_png(out / f"{name}.png", tex)
    v.write_png(out / f"{name}_glowmask.png", glow)


# --- items ---

def gear():
    px = v.blank(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            tooth = 6.6 if math.cos(ang * 8) > 0.2 else 5.4
            if 2.2 <= d <= tooth:
                px[y][x] = v.hexc("E0B83A" if dx + dy < 0 else "A8841E")
            if 2.2 <= d <= 3.0:
                px[y][x] = v.hexc("7A5A12")
    return px


def core():
    px = v.blank(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            if abs(dx) + abs(dy) <= 7.5:
                px[y][x] = v.hexc("6A6E75" if dx + dy < 0 else "3A3D42")
            if abs(dx) + abs(dy) <= 4.6:
                px[y][x] = v.hexc("2FA8B8")
            if abs(dx) + abs(dy) <= 2.6:
                px[y][x] = v.hexc("A8F4FF")
    for i in range(4):  # brass studs
        px[7 + (i % 2) * 2 - 1][2 if i < 2 else 13] = v.hexc("C9A227")
    return px


def rod():
    px = v.blank(16, 16)
    for i in range(10):
        px[13 - i][2 + i] = v.hexc("C9A227")
        px[13 - i][3 + i] = v.hexc("7A5A12")
    for x, y in [(11, 3), (12, 2), (11, 2), (12, 3), (10, 4), (13, 1)]:
        px[y][x] = v.hexc("5ED0E0")
    px[2][12] = v.hexc("A8F4FF")
    for x, y in [(9, 5), (8, 6), (7, 7)]:
        px[y][x] = v.hexc("B8683A")
    px[14][1] = v.hexc("3A2A18")
    return px


def main(assets: Path):
    for folder in ("geo/entity", "animations/entity", "textures/entity/automaton", "textures/item"):
        (assets / folder).mkdir(parents=True, exist_ok=True)
    write_model(assets, "barb_wheel", BARB_BONES, barb_cubes(), 301)
    write_model(assets, "bladeseeker", BLADE_BONES, blade_cubes(), 302)
    write_model(assets, "automaton_creator", CREATOR_BONES, creator_cubes(), 303)
    for name, data in (("automaton", animations_machine()), ("automaton_creator", animations_creator())):
        (assets / "animations" / "entity" / f"{name}.animation.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    for name, px in (("clockwork_gear", gear()), ("automaton_core", core()), ("control_rod", rod())):
        v.write_png(assets / "textures" / "item" / f"{name}.png", px)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
