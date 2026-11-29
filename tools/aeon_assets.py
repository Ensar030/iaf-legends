"""Assets of the Aeon Dragon: GeckoLib geometry, animations, texture and glow mask.

The model is built at a quarter of its size (1 model block = 4 real blocks) and drawn four times larger. Its wings are
not membranes but floating fragments of obsidian, its neck and tail are circled by broken rings of end stone.

Usage: python -I tools/aeon_assets.py <src/main/resources/assets/iaf_legends dir>
"""
import json
import math
import random
import struct
import sys
import zlib
from pathlib import Path

W = H = 1024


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


# --- the model ---
CUBES = {}


def cube(name, bone, size, origin, role, rotation=None):
    CUBES[name] = (bone, size, origin, role, rotation)


# body and tail
cube("torso", "body", (56, 48, 112), (-28, 12, -56), "scale")
cube("spine", "body", (24, 14, 84), (-12, 60, -42), "shard")
cube("belly", "body", (40, 8, 90), (-20, 8, -45), "ring")
cube("neck_a", "neck", (30, 30, 56), (-15, 29, -104), "scale")
cube("neck_b", "neck", (24, 24, 40), (-12, 33, -140), "scale")
cube("head", "head", (36, 28, 52), (-18, 38, -190), "scale")
cube("snout", "head", (24, 16, 26), (-12, 48, -216), "scale")
cube("horn_l", "head", (7, 30, 7), (10, 62, -160), "shard", (-25, 0, -12))
cube("horn_r", "head", (7, 30, 7), (-17, 62, -160), "shard", (-25, 0, 12))
cube("jaw", "jaw", (26, 8, 44), (-13, 38, -214), "scale")
cube("eye_l1", "head", (8, 7, 3), (8, 58, -192), "eye")
cube("eye_r1", "head", (8, 7, 3), (-16, 58, -192), "eye")
cube("eye_l2", "head", (8, 7, 3), (13, 47, -192), "eye")
cube("eye_r2", "head", (8, 7, 3), (-21, 47, -192), "eye")
cube("tail_a", "tail1", (40, 36, 44), (-20, 14, 44), "scale")
cube("tail_b", "tail2", (30, 28, 44), (-15, 10, 84), "scale")
cube("tail_c", "tail3", (22, 20, 44), (-11, 6, 120), "scale")
cube("tail_tip", "tail3", (10, 10, 28), (-5, 8, 160), "shard")

# floating wing fragments
_rng = random.Random(11)
for side, tag in ((1, "l"), (-1, "r")):
    for group in range(3):
        bone = f"wing_{tag}_{'abc'[group]}"
        for k in range(3):
            w = _rng.randint(12, 20)
            h = _rng.randint(44, 70) - group * 8
            d = _rng.randint(8, 14)
            cx = side * (46 + group * 32 + k * 9)
            cy = 66 + group * 8 + _rng.randint(-10, 14) - k * 6
            cz = -28 + group * 22 + k * 16 + _rng.randint(-6, 6)
            rot = (_rng.randint(-25, 25), _rng.randint(-40, 40), side * _rng.randint(10, 48))
            cube(f"shard_{tag}{group}{k}", bone, (w, h, d), (cx - w / 2, cy - h / 2, cz - d / 2), "shard", rot)

# broken rings of end stone
for ring, bone, radius, cy, cz in (("neck", "ring_neck", 40, 44, -76), ("tail", "ring_tail", 46, 32, 64)):
    for k in range(7):  # one gap in the ring: they are broken
        angle = k * 2 * math.pi / 8
        cx, cz2 = math.cos(angle) * radius, math.sin(angle) * radius
        cube(f"{ring}_ring_{k}", bone, (12, 8, 30), (cx - 6, cy - 4, cz + cz2 - 15), "ring", (0, -math.degrees(angle) + 90, 0))

BONES = [
    ("root", None, [0, 0, 0]), ("body", "root", [0, 36, 0]),
    ("neck", "body", [0, 44, -50]), ("head", "neck", [0, 50, -140]), ("jaw", "head", [0, 40, -170]),
    ("tail1", "body", [0, 32, 44]), ("tail2", "tail1", [0, 26, 84]), ("tail3", "tail2", [0, 18, 120]),
    ("ring_neck", "body", [0, 44, -76]), ("ring_tail", "body", [0, 32, 64]),
]
for side, tag in ((1, "l"), (-1, "r")):
    BONES.append((f"wing_{tag}", "body", [side * 24, 60, 0]))
    for group, name in enumerate("abc"):
        BONES.append((f"wing_{tag}_{name}", f"wing_{tag}", [side * (46 + group * 32), 66 + group * 8, -28 + group * 22]))


def pack():
    x = y = shelf = 0
    out = {}
    for name, (_, (w, h, d), _, _, _) in CUBES.items():
        cw, ch = int(math.ceil(2 * d + 2 * w)), int(math.ceil(d + h))
        if x + cw > W:
            x, y, shelf = 0, y + shelf, 0
        out[name] = (x, y)
        x += cw
        shelf = max(shelf, ch)
    assert y + shelf <= H, "texture too small"
    return out


def geometry(uvs):
    bones = []
    for name, parent, pivot in BONES:
        bone = {"name": name, "pivot": pivot}
        if parent:
            bone["parent"] = parent
        owned = []
        for cube_name, (b, size, origin, _, rotation) in CUBES.items():
            if b == name:
                c = {"origin": [round(v, 2) for v in origin], "size": list(size), "uv": list(uvs[cube_name])}
                if rotation:
                    c["pivot"] = [round(origin[i] + size[i] / 2.0, 2) for i in range(3)]
                    c["rotation"] = list(rotation)
                owned.append(c)
        if owned:
            bone["cubes"] = owned
        bones.append(bone)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.aeon_dragon", "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 40, "visible_bounds_height": 20, "visible_bounds_offset": [0, 6, 0]},
        "bones": bones}]}


# --- animations ---

def keys(*frames):
    return {str(t): list(v) for t, v in frames}


def spin(length, degrees):
    return {"rotation": keys((0.0, (0, 0, 0)), (length, (0, degrees, 0)))}


def wing_bob(tag, length, phase, amount):
    """The three fragment groups of a wing drift up and down, each in its own rhythm."""
    side = 1 if tag == "l" else -1
    out = {}
    for i, name in enumerate("abc"):
        p = phase + i * 0.9
        out[f"wing_{tag}_{name}"] = {
            "position": keys((0.0, (0, math.sin(p) * amount, 0)), (length / 4, (0, math.sin(p + math.pi / 2) * amount, 0)),
                             (length / 2, (0, math.sin(p + math.pi) * amount, 0)), (length * 3 / 4, (0, math.sin(p + 1.5 * math.pi) * amount, 0)),
                             (length, (0, math.sin(p + 2 * math.pi) * amount, 0))),
            "rotation": keys((0.0, (0, 0, side * math.sin(p) * 5)), (length / 2, (0, 0, side * math.sin(p + math.pi) * 5)),
                             (length, (0, 0, side * math.sin(p + 2 * math.pi) * 5)))}
    return out


def anim(length, loop, bones):
    out = {"animation_length": length, "bones": bones}
    if loop:
        out["loop"] = True
    return out


def animations():
    hover_bones = {"body": {"position": keys((0.0, (0, 0, 0)), (3.0, (0, 3, 0)), (6.0, (0, 0, 0)), (9.0, (0, -3, 0)), (12.0, (0, 0, 0)))},
                   "ring_neck": spin(12.0, 360), "ring_tail": spin(12.0, -360),
                   "head": {"rotation": keys((0.0, (0, 0, 0)), (6.0, (-3, 0, 0)), (12.0, (0, 0, 0)))},
                   "tail1": {"rotation": keys((0.0, (0, -4, 0)), (6.0, (0, 4, 0)), (12.0, (0, -4, 0)))},
                   "tail2": {"rotation": keys((0.0, (0, 6, 0)), (6.0, (0, -6, 0)), (12.0, (0, 6, 0)))}}
    hover_bones.update(wing_bob("l", 12.0, 0.0, 3.0))
    hover_bones.update(wing_bob("r", 12.0, 1.1, 3.0))
    spread = {"wing_l": {"rotation": keys((0.0, (0, 0, 14)), (1.0, (0, 0, 14)))}, "wing_r": {"rotation": keys((0.0, (0, 0, -14)), (1.0, (0, 0, -14)))}}
    charge = {"jaw": {"rotation": keys((0.0, (0, 0, 0)), (1.0, (28, 0, 0)))}, "head": {"rotation": keys((0.0, (-6, 0, 0)), (1.0, (-6, 0, 0)))},
              "ring_neck": spin(1.0, 360), "ring_tail": spin(1.0, -360), **spread}
    fire = {"jaw": {"rotation": keys((0.0, (30, 0, 0)), (1.0, (30, 0, 0)))}, "head": {"rotation": keys((0.0, (-10, 0, 0)), (0.5, (-12, 0, 0)), (1.0, (-10, 0, 0)))},
            "body": {"position": keys((0.0, (0, 0, 0)), (0.1, (0, 0.6, 0.4)), (0.2, (0, 0, 0)))},
            "ring_neck": spin(1.0, 720), "ring_tail": spin(1.0, -720), **spread}
    singularity = {"head": {"rotation": keys((0.0, (-22, 0, 0)), (4.0, (-22, 0, 0)))}, "jaw": {"rotation": keys((0.0, (18, 0, 0)), (4.0, (18, 0, 0)))},
                   "wing_l": {"rotation": keys((0.0, (0, 0, -22)), (2.0, (0, 0, -30)), (4.0, (0, 0, -22)))},
                   "wing_r": {"rotation": keys((0.0, (0, 0, 22)), (2.0, (0, 0, 30)), (4.0, (0, 0, 22)))},
                   "ring_neck": spin(4.0, 1080), "ring_tail": spin(4.0, -1080),
                   "body": {"position": keys((0.0, (0, 0, 0)), (2.0, (0, 4, 0)), (4.0, (0, 0, 0)))}}
    return {"format_version": "1.8.0", "animations": {
        "animation.aeon.hover": anim(12.0, True, hover_bones),
        "animation.aeon.charge": anim(1.0, True, charge),
        "animation.aeon.fire": anim(1.0, True, fire),
        "animation.aeon.singularity": anim(4.0, True, singularity)}}


# --- the texture ---

def faces(u, v, w, h, d):
    w, h, d = int(math.ceil(w)), int(math.ceil(h)), int(math.ceil(d))
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "west": (u + d + w, v + d, d, h), "south": (u + d + w + d, v + d, w, h)}


PALETTE = {"scale": hexc("0E0A18"), "shard": hexc("160D26"), "ring": hexc("C9CC8E"), "eye": hexc("FF2EC8")}


def crack(tex, glow, rect, rng, count):
    x0, y0, w, h = rect
    for _ in range(count):
        x, y = rng.randrange(w), rng.randrange(h)
        for _ in range(rng.randint(6, 22)):
            if 0 <= x < w and 0 <= y < h:
                strength = rng.uniform(0.7, 1.0)
                colour = [int(150 * strength), int(60 * strength), int(255 * strength), 255]
                tex[y0 + y][x0 + x] = colour
                glow[y0 + y][x0 + x] = colour
            x += rng.choice((-1, 0, 1))
            y += rng.choice((-1, 0, 1, 1))


def build_texture(uvs):
    rng = random.Random(5)
    tex = [[[0, 0, 0, 0] for _ in range(W)] for _ in range(H)]
    glow = [[[0, 0, 0, 0] for _ in range(W)] for _ in range(H)]
    for name, (_, size, _, role, _) in CUBES.items():
        for face, rect in faces(*uvs[name], *size).items():
            x0, y0, w, h = rect
            base = PALETTE[role]
            for y in range(h):
                for x in range(w):
                    noise = 0.88 + rng.random() * 0.24
                    edge = 1.35 if role == "shard" and (x in (0, w - 1) or y in (0, h - 1)) else 1.0
                    tex[y0 + y][x0 + x] = shade(base, noise * edge)
                    if role == "eye":
                        glow[y0 + y][x0 + x] = tex[y0 + y][x0 + x]
            if role in ("scale", "shard"):
                crack(tex, glow, rect, rng, max(1, w * h // 260))
            elif role == "ring":
                for _ in range(w * h // 40):
                    px, py = rng.randrange(w), rng.randrange(h)
                    tex[y0 + py][x0 + px] = shade(base, 0.7)
    return tex, glow


def main(assets: Path):
    uvs = pack()
    (assets / "geo" / "entity").mkdir(parents=True, exist_ok=True)
    (assets / "animations" / "entity").mkdir(parents=True, exist_ok=True)
    (assets / "geo" / "entity" / "aeon_dragon.geo.json").write_text(json.dumps(geometry(uvs), indent=2) + "\n", encoding="utf-8")
    (assets / "animations" / "entity" / "aeon_dragon.animation.json").write_text(json.dumps(animations(), indent=2) + "\n", encoding="utf-8")
    tex, glow = build_texture(uvs)
    write_png(assets / "textures" / "entity" / "aeon" / "aeon_dragon.png", tex)
    write_png(assets / "textures" / "entity" / "aeon" / "aeon_dragon_glowmask.png", glow)
    print(f"{len(CUBES)} cubes, texture {W}x{H}")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
