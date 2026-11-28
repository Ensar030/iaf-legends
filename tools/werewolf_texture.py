"""Generates the werewolf textures for the box-UV layouts of blockbench/werewolf.bbmodel and hermit.bbmodel.

Usage: python -I tools/werewolf_texture.py <output_dir>
Writes werewolf_{grey,brown,black}.png (+ _glowmask.png) and hermit.png (+ _glowmask.png), all 128x128.
"""
import random
import struct
import sys
import zlib
from pathlib import Path

W = H = 128
T = (0, 0, 0, 0)

WOLF = {
    "torso": ((0, 0), (10, 14, 8)),
    "abdomen": ((0, 24), (8, 6, 6)),
    "mane": ((0, 40), (12, 5, 9)),
    "skull": ((40, 0), (7, 6, 7)),
    "snout": ((72, 0), (4, 3, 5)),
    "jaw": ((94, 0), (3, 1, 5)),
    "ear": ((112, 0), (2, 3, 1)),
    "arm": ((44, 16), (4, 15, 4)),
    "hand": ((64, 16), (5, 3, 5)),
    "leg": ((88, 16), (4, 14, 4)),
    "foot": ((96, 40), (5, 2, 7)),
    "tail": ((44, 40), (3, 3, 9)),
    "claw": ((70, 40), (1, 2, 1)),
}

HERMIT = {
    "torso": ((0, 0), (8, 12, 5)),
    "skirt": ((0, 20), (9, 10, 6)),
    "beard": ((0, 40), (6, 7, 1)),
    "head": ((32, 0), (8, 8, 8)),
    "hood": ((66, 0), (9, 9, 9)),
    "nose": ((104, 0), (2, 3, 1)),
    "arm": ((36, 20), (4, 12, 4)),
    "staff": ((58, 20), (1, 36, 1)),
    "lantern": ((66, 20), (3, 4, 3)),
    "boot": ((80, 20), (4, 5, 4)),
}

COATS = {
    "grey": dict(fur=[(0x5E, 0x62, 0x6C), (0x6C, 0x70, 0x7B), (0x50, 0x54, 0x5E)], belly=[(0x9A, 0x9E, 0xA8), (0x8A, 0x8E, 0x98)],
                 dark=[(0x2E, 0x31, 0x38), (0x38, 0x3B, 0x43)]),
    "brown": dict(fur=[(0x5A, 0x44, 0x30), (0x68, 0x4E, 0x38), (0x4A, 0x38, 0x28)], belly=[(0x9C, 0x84, 0x66), (0x8C, 0x74, 0x58)],
                  dark=[(0x2C, 0x20, 0x16), (0x36, 0x28, 0x1C)]),
    "black": dict(fur=[(0x24, 0x25, 0x2B), (0x2E, 0x30, 0x37), (0x1C, 0x1D, 0x22)], belly=[(0x50, 0x52, 0x5C), (0x44, 0x46, 0x50)],
                  dark=[(0x10, 0x10, 0x14), (0x16, 0x17, 0x1B)]),
}
EYE = (0xFF, 0xC8, 0x20)
BONE = [(0xE8, 0xE2, 0xD0), (0xD2, 0xCB, 0xB6)]
GUM = (0x7A, 0x24, 0x2C)
NOSE = (0x10, 0x10, 0x12)
EAR_IN = (0x6E, 0x4A, 0x4C)


def faces(uv, size):
    (u, v), (w, h, d) = uv, size
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h),
    }


class Canvas:
    def __init__(self):
        self.px = [[T] * W for _ in range(H)]
        self.glow = [[T] * W for _ in range(H)]

    def put(self, x, y, c, glow=False):
        self.px[y][x] = (*c, 255)
        if glow:
            self.glow[y][x] = (*c, 255)

    def fill(self, rect, palette, rnd):
        x0, y0, w, h = rect
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                self.put(x, y, rnd.choice(palette))

    def streaks(self, rect, palette, rnd, vertical=True):
        x0, y0, w, h = rect
        if vertical:
            for x in range(x0, x0 + w):
                base = rnd.choice(palette)
                for y in range(y0, y0 + h):
                    self.put(x, y, base if rnd.random() > 0.2 else rnd.choice(palette))
        else:
            for y in range(y0, y0 + h):
                base = rnd.choice(palette)
                for x in range(x0, x0 + w):
                    self.put(x, y, base if rnd.random() > 0.2 else rnd.choice(palette))


def wolf(coat):
    c = COATS[coat]
    rnd = random.Random(31)
    cv = Canvas()
    F = {name: faces(uv, size) for name, (uv, size) in WOLF.items()}
    fur, belly, dark = c["fur"], c["belly"], c["dark"]

    for name in ("torso", "abdomen", "skull", "arm", "leg", "snout", "ear"):
        for rect in F[name].values():
            cv.fill(rect, fur, rnd)
    for rect in F["mane"].values():
        cv.streaks(rect, fur + dark, rnd)
    for rect in F["tail"].values():
        cv.streaks(rect, fur + dark, rnd, vertical=False)
    for name in ("hand", "foot", "jaw"):
        for rect in F[name].values():
            cv.fill(rect, dark, rnd)
    for rect in F["claw"].values():
        cv.fill(rect, BONE, rnd)

    # chest and belly: lighter fur on the front, a dark saddle on the back
    x0, y0, w, h = F["torso"]["north"]
    for y in range(y0 + 2, y0 + h):
        for x in range(x0 + 2, x0 + w - 2):
            cv.put(x, y, rnd.choice(belly))
    cv.fill(F["abdomen"]["north"], belly, rnd)
    cv.fill(F["abdomen"]["down"], belly, rnd)
    cv.fill(F["torso"]["south"], dark + fur, rnd)

    # face
    x0, y0, w, h = F["skull"]["north"]
    for ex in (x0 + 1, x0 + 2, x0 + 4, x0 + 5):
        cv.put(ex, y0 + 2, EYE, True)
    cv.put(x0 + 1, y0 + 1, dark[0])
    cv.put(x0 + 5, y0 + 1, dark[0])
    x0, y0, w, h = F["snout"]["north"]
    for x in range(x0 + 1, x0 + w - 1):
        cv.put(x, y0, NOSE)
    cv.put(x0 + 1, y0 + 1, belly[0])
    cv.put(x0 + 2, y0 + 1, belly[0])
    for side in ("east", "west"):
        x0, y0, w, h = F["snout"][side]
        for x in range(x0, x0 + w):
            cv.put(x, y0 + h - 1, rnd.choice(BONE))  # fangs
    cv.fill(F["snout"]["down"], [GUM], rnd)
    x0, y0, w, h = F["jaw"]["up"]
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            cv.put(x, y, GUM if (x + y) % 3 else rnd.choice(BONE))
    for side in ("east", "west"):
        x0, y0, w, h = F["ear"][side]
        cv.put(x0 + 1, y0 + 1, EAR_IN)
    cv.fill(F["ear"]["north"], [EAR_IN], rnd)
    # claw-tipped fingers: bone on the knuckle row of the hands
    for side in ("north", "east", "west", "south"):
        x0, y0, w, h = F["hand"][side]
        for x in range(x0, x0 + w):
            if (x + y0) % 2 == 0:
                cv.put(x, y0 + h - 1, rnd.choice(BONE))
    return cv


def hermit():
    rnd = random.Random(77)
    cv = Canvas()
    F = {name: faces(uv, size) for name, (uv, size) in HERMIT.items()}
    CLOTH = [(0x4E, 0x46, 0x34), (0x58, 0x4F, 0x3A), (0x44, 0x3D, 0x2D)]
    HOOD = [(0x2E, 0x34, 0x2C), (0x36, 0x3C, 0x32), (0x28, 0x2D, 0x26)]
    SKIN = [(0xC9, 0xA0, 0x82), (0xBC, 0x94, 0x76)]
    BEARD = [(0xB8, 0xB6, 0xB0), (0xA4, 0xA2, 0x9C), (0xCC, 0xCA, 0xC4)]
    WOOD = [(0x5A, 0x3E, 0x24), (0x4C, 0x33, 0x1D)]
    LEATHER = [(0x2E, 0x22, 0x18), (0x38, 0x2A, 0x1E)]
    ROPE = (0x8E, 0x7A, 0x4E)

    for rect in F["torso"].values():
        cv.fill(rect, CLOTH, rnd)
    for rect in F["skirt"].values():
        cv.streaks(rect, CLOTH, rnd)
    for name in ("torso", "skirt"):
        x0, y0, w, h = F[name]["north"]
        if name == "torso":
            for x in range(x0, x0 + w):
                cv.put(x, y0 + h - 2, ROPE)  # rope belt
    for rect in F["head"].values():
        cv.fill(rect, SKIN, rnd)
    x0, y0, w, h = F["head"]["north"]
    cv.put(x0 + 1, y0 + 3, (0x22, 0x1C, 0x18))
    cv.put(x0 + 2, y0 + 3, (0x22, 0x1C, 0x18))
    cv.put(x0 + 5, y0 + 3, (0x22, 0x1C, 0x18))
    cv.put(x0 + 6, y0 + 3, (0x22, 0x1C, 0x18))
    for x in range(x0 + 1, x0 + 7):
        cv.put(x, y0 + 1, (0x7C, 0x6C, 0x5C))  # heavy brow
    for rect in F["hood"].values():
        cv.fill(rect, HOOD, rnd)
    # the hood is open at the front: the face shows through
    x0, y0, w, h = F["hood"]["north"]
    for y in range(y0 + 3, y0 + h):
        for x in range(x0 + 1, x0 + w - 1):
            cv.px[y][x] = T
    for x in range(x0, x0 + w):
        cv.put(x, y0 + 2, HOOD[2])
    x0, y0, w, h = F["hood"]["down"]
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            cv.px[y][x] = T
    for rect in F["nose"].values():
        cv.fill(rect, SKIN, rnd)
    for rect in F["beard"].values():
        cv.streaks(rect, BEARD, rnd)
    for rect in F["arm"].values():
        cv.fill(rect, CLOTH, rnd)
    for side in ("north", "east", "west", "south"):
        x0, y0, w, h = F["arm"][side]
        for y in range(y0 + h - 3, y0 + h):
            for x in range(x0, x0 + w):
                cv.put(x, y, rnd.choice(SKIN))
    for rect in F["staff"].values():
        cv.streaks(rect, WOOD, rnd)
    for rect in F["lantern"].values():
        cv.fill(rect, [(0xFF, 0xD0, 0x60), (0xF0, 0xB0, 0x40)], rnd)
    for rect in F["lantern"].values():
        x0, y0, w, h = rect
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                cv.glow[y][x] = cv.px[y][x]
    for rect in F["boot"].values():
        cv.fill(rect, LEATHER, rnd)
    return cv


def write_png(path: Path, px):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def main(out: Path):
    out.mkdir(parents=True, exist_ok=True)
    for coat in COATS:
        cv = wolf(coat)
        write_png(out / f"werewolf_{coat}.png", cv.px)
        write_png(out / f"werewolf_{coat}_glowmask.png", cv.glow)
    cv = hermit()
    write_png(out / "hermit.png", cv.px)
    write_png(out / "hermit_glowmask.png", cv.glow)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
