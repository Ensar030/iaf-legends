"""The Kraken's body: GeckoLib geometry, animations, texture and glow mask.

The model is built at half size and drawn at twice its size (the renderer scales it by 2). The eight tentacles are not
part of it: they are drawn by the renderer as tubes from the body to the part positions the server computes.

Usage: python -I tools/kraken_model.py <src/main/resources/assets/iaf_legends dir>
"""
import json
import random
import struct
import sys
import zlib
from pathlib import Path

W = H = 128

# name, parent bone, (w, h, d), origin, texture offset (u, v)
CUBES = {
    "mantle": ("mantle", (14, 14, 16), (-7, 12, -2), (0, 0)),
    "mantle_tip": ("mantle", (10, 10, 8), (-5, 14, 12), (0, 56)),
    "head": ("head", (16, 12, 14), (-8, 8, -10), (0, 30)),
    "eye_l": ("head", (2, 5, 5), (8, 12, -8), (62, 56)),
    "eye_r": ("head", (2, 5, 5), (-10, 12, -8), (62, 66)),
    "beak_top": ("beak_top", (5, 4, 6), (-2.5, 7, -15), (40, 56)),
    "beak_bottom": ("beak_bottom", (4, 3, 5), (-2, 4.5, -14), (40, 66)),
}
BONES = [
    ("root", None, [0, 0, 0]),
    ("body", "root", [0, 14.4, 0]),
    ("mantle", "body", [0, 14, 6]),
    ("head", "body", [0, 14, -2]),
    ("beak_top", "head", [0, 8, -9]),
    ("beak_bottom", "head", [0, 7, -9]),
]


def geometry():
    bones = []
    for name, parent, pivot in BONES:
        bone = {"name": name, "pivot": pivot}
        if parent:
            bone["parent"] = parent
        cubes = []
        for _, (bone_name, (w, h, d), origin, uv) in CUBES.items():
            if bone_name == name:
                cubes.append({"origin": list(origin), "size": [w, h, d], "uv": list(uv)})
        if cubes:
            bone["cubes"] = cubes
        bones.append(bone)
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.kraken", "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 8, "visible_bounds_height": 6, "visible_bounds_offset": [0, 1.5, 0]},
        "bones": bones}]}


def anim(length, loop, bones):
    out = {"animation_length": length, "bones": bones}
    if loop:
        out["loop"] = True
    return out


def keys(*frames):
    return {str(t): list(v) for t, v in frames}


def animations():
    return {"format_version": "1.8.0", "animations": {
        "animation.kraken.idle": anim(4.0, True, {
            "mantle": {"rotation": keys((0.0, (0, 0, 0)), (2.0, (3, 0, 0)), (4.0, (0, 0, 0)))},
            "body": {"position": keys((0.0, (0, 0, 0)), (2.0, (0, 0.5, 0)), (4.0, (0, 0, 0)))},
            "head": {"rotation": keys((0.0, (0, 0, 0)), (2.0, (-2, 0, 0)), (4.0, (0, 0, 0)))}}),
        "animation.kraken.sleep": anim(6.0, True, {
            "mantle": {"scale": keys((0.0, (1, 1, 1)), (3.0, (1.03, 1.05, 1.03)), (6.0, (1, 1, 1)))},
            "head": {"rotation": keys((0.0, (14, 0, 0)), (6.0, (14, 0, 0)))},
            "body": {"position": keys((0.0, (0, -1.5, 0)), (6.0, (0, -1.5, 0)))}}),
        "animation.kraken.swim": anim(1.6, True, {
            "mantle": {"rotation": keys((0.0, (-8, 0, 0)), (0.8, (8, 0, 0)), (1.6, (-8, 0, 0)))},
            "body": {"position": keys((0.0, (0, 0, 0)), (0.8, (0, 1, 0)), (1.6, (0, 0, 0)))},
            "head": {"rotation": keys((0.0, (4, 0, 0)), (0.8, (-4, 0, 0)), (1.6, (4, 0, 0)))}}),
        "animation.kraken.awaken": anim(2.5, False, {
            "head": {"rotation": keys((0.0, (14, 0, 0)), (1.0, (-18, 0, 0)), (1.8, (-18, 0, 0)), (2.5, (0, 0, 0)))},
            "body": {"position": keys((0.0, (0, -1.5, 0)), (1.0, (0, 3, 0)), (2.5, (0, 0, 0)))},
            "mantle": {"scale": keys((0.0, (1, 1, 1)), (1.0, (1.2, 1.2, 1.2)), (2.5, (1, 1, 1)))}}),
        "animation.kraken.bite": anim(0.6, False, {
            "head": {"position": keys((0.0, (0, 0, 0)), (0.2, (0, 0, -3)), (0.6, (0, 0, 0)))},
            "beak_bottom": {"rotation": keys((0.0, (0, 0, 0)), (0.2, (38, 0, 0)), (0.4, (0, 0, 0)))}}),
        "animation.kraken.ink": anim(1.0, False, {
            "mantle": {"scale": keys((0.0, (1, 1, 1)), (0.3, (1.3, 1.3, 1.3)), (1.0, (1, 1, 1)))},
            "body": {"position": keys((0.0, (0, 0, 0)), (0.3, (0, 0, 2)), (1.0, (0, 0, 0)))}}),
    }}


# --- texture ---

def hexc(s):
    return [int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255]


def faces(u, v, w, h, d):
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h), "south": (u + d + w + d, v + d, w, h),
    }


def shade(c, f):
    return [max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), 255]


def paint(tex, rect, base, rng, spots=True, spot_color=None):
    x0, y0, w, h = rect
    ix0, iy0 = int(x0), int(y0)
    for y in range(int(h)):
        for x in range(int(w)):
            n = 0.9 + rng.random() * 0.2
            tex[iy0 + y][ix0 + x] = shade(base, n)
    if spots:
        for _ in range(max(2, int(w * h / 18))):
            cx, cy = rng.randrange(int(w)), rng.randrange(int(h))
            for dy in range(-1, 2):
                for dx in range(-1, 2):
                    if abs(dx) + abs(dy) <= 1 and 0 <= cx + dx < w and 0 <= cy + dy < h:
                        tex[iy0 + cy + dy][ix0 + cx + dx] = spot_color or shade(base, 0.7)


def build_texture():
    rng = random.Random(7)
    tex = [[[0, 0, 0, 0] for _ in range(W)] for _ in range(H)]
    glow = [[[0, 0, 0, 0] for _ in range(W)] for _ in range(H)]
    top, belly = hexc("5E2B63"), hexc("B891C4")
    horn, horn_light = hexc("2C1B2E"), hexc("6A4A6E")
    eye = hexc("D9F55C")
    for name, (_, (w, h, d), _, (u, v)) in CUBES.items():
        for face, rect in faces(u, v, w, h, d).items():
            if name.startswith("eye"):
                paint(tex, rect, eye, rng, spots=False)
                x0, y0, fw, fh = rect
                for yy in range(int(fh)):
                    for xx in range(int(fw)):
                        glow[int(y0) + yy][int(x0) + xx] = tex[int(y0) + yy][int(x0) + xx]
                if face in ("east", "west"):
                    cx = int(x0 + fw // 2)
                    for yy in range(int(fh)):
                        tex[int(y0) + yy][cx] = [10, 10, 10, 255]
                        glow[int(y0) + yy][cx] = [0, 0, 0, 0]
            elif name.startswith("beak"):
                paint(tex, rect, horn, rng, spots=False)
                x0, y0, fw, fh = rect
                for xx in range(int(fw)):
                    tex[int(y0)][int(x0) + xx] = horn_light
            elif face == "down":
                paint(tex, rect, belly, rng, spots=True, spot_color=shade(belly, 0.8))
            else:
                paint(tex, rect, shade(top, 1.0 if face == "up" else 0.92), rng)
    # the tentacle strip: sides (u 96..111) and underside with suckers (u 112..127)
    paint(tex, (96, 0, 16, 32), top, rng)
    paint(tex, (112, 0, 16, 32), belly, rng, spots=False)
    for cy in range(3, 32, 6):
        for cx in (116, 123):
            for dy in range(-1, 2):
                for dx in range(-1, 2):
                    if abs(dx) + abs(dy) <= 1:
                        tex[cy + dy][cx + dx] = hexc("F3DDF7") if (dx, dy) != (0, 0) else hexc("7E4C8A")
    return tex, glow


def write_png(path: Path, pixels):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in pixels)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def main(assets: Path):
    (assets / "geo" / "entity").mkdir(parents=True, exist_ok=True)
    (assets / "animations" / "entity").mkdir(parents=True, exist_ok=True)
    (assets / "geo" / "entity" / "kraken.geo.json").write_text(json.dumps(geometry(), indent=2) + "\n", encoding="utf-8")
    (assets / "animations" / "entity" / "kraken.animation.json").write_text(json.dumps(animations(), indent=2) + "\n", encoding="utf-8")
    tex, glow = build_texture()
    write_png(assets / "textures" / "entity" / "kraken" / "kraken.png", tex)
    write_png(assets / "textures" / "entity" / "kraken" / "kraken_glowmask.png", glow)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
