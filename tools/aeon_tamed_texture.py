"""Paints the skin of the tamed Aeon Dragon on the UV layout of the Ice and Fire lightning dragon.

Only the layout (where every box of the model lies in the texture) and the position of the eye pixels are read from the
Ice and Fire jar; every pixel written here is painted by this script.

Usage: python -I tools/aeon_tamed_texture.py <IceAndFire jar> <assets/iaf_legends/textures/entity/aeon dir>
"""
import json
import math
import random
import struct
import sys
import zipfile
import zlib
from pathlib import Path

SCALE = 2  # the model is laid out on 256x128, the textures are 512x256


def read_png(data: bytes):
    """Minimal PNG reader: 8-bit RGBA or RGB, no interlacing. Returns (width, height, rows of (r, g, b, a))."""
    assert data[:8] == b"\x89PNG\r\n\x1a\n"
    pos, idat, width, height, colour = 8, b"", 0, 0, 6
    palette, alpha, depth = [], [], 8
    while pos < len(data):
        length = struct.unpack(">I", data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        if kind == b"IHDR":
            width, height, depth, colour = struct.unpack(">IIBB", body[:10])
            assert depth in (1, 2, 4, 8)
        elif kind == b"PLTE":
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif kind == b"tRNS":
            alpha = list(body)
        elif kind == b"IDAT":
            idat += body
        pos += 12 + length
    channels = {6: 4, 2: 3, 4: 2, 0: 1, 3: 1}[colour]
    raw = zlib.decompress(idat)
    bits = depth * channels
    stride = (width * bits + 7) // 8
    step = max(1, bits // 8)
    rows, prev = [], bytearray(stride)
    i = 0
    for _ in range(height):
        f = raw[i]
        line = bytearray(raw[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - step] if x >= step else 0
            b = prev[x]
            c = prev[x - step] if x >= step else 0
            if f == 1:
                line[x] = (line[x] + a) & 255
            elif f == 2:
                line[x] = (line[x] + b) & 255
            elif f == 3:
                line[x] = (line[x] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        rows.append(line)
        prev = line
    out = []
    for line in rows:
        row = []
        for x in range(width):
            if colour == 3:
                index = (line[x * depth // 8] >> (8 - depth - (x * depth) % 8)) & ((1 << depth) - 1) if depth < 8 else line[x]
                rgb = palette[index] if index < len(palette) else (0, 0, 0)
                row.append((rgb[0], rgb[1], rgb[2], alpha[index] if index < len(alpha) else 255))
                continue
            px = line[x * channels:(x + 1) * channels]
            if channels == 4:
                row.append(tuple(px))
            elif channels == 3:
                row.append((px[0], px[1], px[2], 255))
            else:
                row.append((px[0], px[0], px[0], px[1] if channels == 2 else 255))
        out.append(row)
    return width, height, out


def write_png(path: Path, pixels):
    h, w = len(pixels), len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in pixels)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), c[3])


def cubes_of(model):
    out = []

    def walk(items):
        for c in items:
            out.append(c)
            walk(c.get("children", []))

    walk(model["cubes"])
    return out


def faces(u, v, w, h, d):
    return [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + d + w + d, v + d, w, h)]


def main(jar: Path, out: Path):
    z = zipfile.ZipFile(jar)
    tbl = zipfile.ZipFile(__import__("io").BytesIO(z.read("assets/iceandfire/models/tabula/lightningdragon/lightningdragon_ground.tbl")))
    model = json.loads(tbl.read("model.json"))
    tw, th = model["textureWidth"] * SCALE, model["textureHeight"] * SCALE
    rng = random.Random(42)
    tex = [[(0, 0, 0, 0)] * tw for _ in range(th)]
    body, edge, crack = (18, 12, 30, 255), (40, 28, 62, 255), (160, 70, 255, 255)
    tooth, horn = (232, 226, 240, 255), (30, 22, 46, 255)
    for cube in cubes_of(model):
        w, h, d = cube["dimensions"]
        u, v = cube["txOffset"]
        name = cube["name"].lower()
        base = tooth if "teeth" in name or "claw" in name else horn if "horn" in name or "spike" in name else body
        membrane = name.startswith("membrane")
        for (x, y, fw, fh) in faces(u, v, w, h, d):
            for py in range(y * SCALE, (y + fh) * SCALE):
                for px in range(x * SCALE, (x + fw) * SCALE):
                    if 0 <= px < tw and 0 <= py < th:
                        noise = 0.85 + rng.random() * 0.3
                        tex[py][px] = shade(base if not membrane else (24, 14, 44, 255), noise)
            if fw * fh > 6:
                for _ in range(max(1, fw * fh // 14)):
                    cx, cy = rng.randrange(fw * SCALE), rng.randrange(fh * SCALE)
                    for _ in range(rng.randint(3, 10)):
                        px, py = x * SCALE + cx, y * SCALE + cy
                        if 0 <= px < tw and 0 <= py < th and px < (x + fw) * SCALE and py < (y + fh) * SCALE:
                            tex[py][px] = shade(crack, rng.uniform(0.6, 1.0))
                        cx += rng.choice((-1, 0, 1))
                        cy += rng.choice((-1, 0, 1, 1))
    write_png(out / "aeon_tamed.png", tex)
    # the eyes: wherever Ice and Fire puts its own eye pixels, magenta
    _, _, eyes = read_png(z.read("assets/iceandfire/textures/entity/lightningdragon/black_1_eyes.png"))
    glow = [[(0, 0, 0, 0)] * len(eyes[0]) for _ in eyes]
    for y, row in enumerate(eyes):
        for x, p in enumerate(row):
            if p[3] > 0:
                glow[y][x] = (255, 46, 200, 255)
    write_png(out / "aeon_tamed_eyes.png", glow)
    print("cubes:", len(cubes_of(model)), "eye pixels:", sum(1 for r in glow for p in r if p[3] > 0), "texture", tw, th, len(eyes[0]), len(eyes))


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
