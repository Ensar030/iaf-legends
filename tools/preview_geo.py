"""Software preview of a GeckoLib/Bedrock geo model with its texture (rest pose, bone rotations ignored).

Usage: python tools/preview_geo.py <geo.json> <texture.png> <out.png> [yaw ...]   (yaw in degrees, default 0 35 90 180)
"""
import json
import math
import sys

import numpy as np
from PIL import Image


def rotate(p, pivot, rot):
    x, y, z = (p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2])
    rx, ry, rz = (math.radians(a) for a in rot)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)       # X first
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return (x + pivot[0], y + pivot[1], z + pivot[2])


def cube_faces(origin, size, uv, pivot=None, rot=None):
    x, y, z = origin
    w, h, d = size
    u, v = uv
    x1, y1, z1 = x + w, y + h, z + d
    # corner order: top-left, top-right, bottom-right, bottom-left as seen from outside; uv rect (u0, v0, du, dv)
    faces = [
        ("north", [(x1, y1, z), (x, y1, z), (x, y, z), (x1, y, z)], (u + d, v + d, w, h)),
        ("south", [(x, y1, z1), (x1, y1, z1), (x1, y, z1), (x, y, z1)], (u + d + w + d, v + d, w, h)),
        ("east", [(x1, y1, z1), (x1, y1, z), (x1, y, z), (x1, y, z1)], (u, v + d, d, h)),
        ("west", [(x, y1, z), (x, y1, z1), (x, y, z1), (x, y, z)], (u + d + w, v + d, d, h)),
        ("up", [(x1, y1, z), (x, y1, z), (x, y1, z1), (x1, y1, z1)], (u + d, v, w, d)),
        ("down", [(x1, y, z1), (x, y, z1), (x, y, z), (x1, y, z)], (u + d + w, v, w, d)),
    ]
    if rot and any(rot):
        faces = [(n, [rotate(c, pivot, rot) for c in cs], r) for n, cs, r in faces]
    return faces


def load(geo_path):
    g = json.load(open(geo_path))["minecraft:geometry"][0]
    quads = []
    bones = {b["name"]: b for b in g["bones"]}
    for bone in g["bones"]:
        for c in bone.get("cubes", []):
            qs = cube_faces(c["origin"], c["size"], c["uv"], c.get("pivot"), c.get("rotation"))
            b = bone
            while b is not None:  # the bone's own rotation, then its parents'
                if any(b.get("rotation", [0, 0, 0])):
                    qs = [(n, [rotate(p, b["pivot"], b["rotation"]) for p in cs], r) for n, cs, r in qs]
                b = bones.get(b.get("parent"))
            quads += qs
    return quads


def render(quads, tex, yaw_deg, size=420):
    tw, th = tex.size
    t = np.asarray(tex.convert("RGBA"))
    yaw = math.radians(yaw_deg)
    pts = np.array([p for _, c, _ in quads for p in c], dtype=float)
    centre = (pts.min(0) + pts.max(0)) / 2
    radius = np.linalg.norm(pts.max(0) - pts.min(0)) / 2
    scale = size / (2.0 * radius) * 0.95
    img = np.zeros((size, size, 4), dtype=np.uint8)
    img[..., :3] = 40
    img[..., 3] = 255
    zbuf = np.full((size, size), 1e9)
    cy, sy = math.cos(yaw), math.sin(yaw)

    def proj(p):
        x, y, z = p[0] - centre[0], p[1] - centre[1], p[2] - centre[2]
        # the model faces -Z; yaw 0 looks at its front
        xr = x * cy + z * sy
        zr = -x * sy + z * cy
        return np.array([size / 2 - xr * scale, size / 2 - y * scale, zr])

    for name, corners, (u0, v0, du, dv) in quads:
        P = [proj(c) for c in corners]
        # back-face cull
        a, b, c = P[0], P[1], P[2]
        if (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]) < 0:
            continue
        uvs = [(u0, v0), (u0 + du, v0), (u0 + du, v0 + dv), (u0, v0 + dv)]
        for tri in ((0, 1, 2), (0, 2, 3)):
            A, B, C = (P[i] for i in tri)
            ua, ub, uc = (uvs[i] for i in tri)
            minx, maxx = int(max(0, math.floor(min(A[0], B[0], C[0])))), int(min(size - 1, math.ceil(max(A[0], B[0], C[0]))))
            miny, maxy = int(max(0, math.floor(min(A[1], B[1], C[1])))), int(min(size - 1, math.ceil(max(A[1], B[1], C[1]))))
            if minx > maxx or miny > maxy:
                continue
            xs, ys = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
            den = (B[1] - C[1]) * (A[0] - C[0]) + (C[0] - B[0]) * (A[1] - C[1])
            if abs(den) < 1e-9:
                continue
            l1 = ((B[1] - C[1]) * (xs - C[0]) + (C[0] - B[0]) * (ys - C[1])) / den
            l2 = ((C[1] - A[1]) * (xs - C[0]) + (A[0] - C[0]) * (ys - C[1])) / den
            l3 = 1 - l1 - l2
            m = (l1 >= -0.001) & (l2 >= -0.001) & (l3 >= -0.001)
            z = l1 * A[2] + l2 * B[2] + l3 * C[2]
            uu = l1 * ua[0] + l2 * ub[0] + l3 * uc[0]
            vv = l1 * ua[1] + l2 * ub[1] + l3 * uc[1]
            px = np.clip(np.floor(uu).astype(int), 0, tw - 1)
            py = np.clip(np.floor(vv).astype(int), 0, th - 1)
            col = t[py, px]
            sub_z = zbuf[miny:maxy + 1, minx:maxx + 1]
            ok = m & (z < sub_z) & (col[..., 3] > 20)
            sub_z[ok] = z[ok]
            shade = {"up": 1.0, "north": 0.9, "south": 0.9, "east": 0.78, "west": 0.78, "down": 0.6}[name]
            region = img[miny:maxy + 1, minx:maxx + 1]
            region[ok, :3] = (col[ok, :3] * shade).astype(np.uint8)
    return Image.fromarray(img)


def main():
    geo, tex, out = sys.argv[1:4]
    yaws = [float(a) for a in sys.argv[4:]] or [0, 35, 90, 180]
    quads = load(geo)
    texture = Image.open(tex)
    views = [render(quads, texture, y) for y in yaws]
    sheet = Image.new("RGBA", (420 * len(views), 420))
    for i, v in enumerate(views):
        sheet.paste(v, (420 * i, 0))
    sheet.save(out)


if __name__ == "__main__":
    main()
