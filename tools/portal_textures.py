"""Generates the Dread Portal textures: keystone (top + 10 fill states) and the animated portal surface.

Usage: python -I tools/portal_textures.py <textures/block dir>
"""
import math
import random
import struct
import sys
import zlib
from pathlib import Path

BRICK = [(0x2B, 0x34, 0x42), (0x33, 0x3D, 0x4D), (0x26, 0x2E, 0x3A)]
MORTAR = (0x18, 0x1D, 0x26)
SOCKET_EMPTY = (0x0C, 0x10, 0x16)
SOCKET_RIM = (0x4A, 0x58, 0x6C)
SHARD = [(0x7F, 0xE3, 0xFF), (0xC8, 0xF6, 0xFF)]


def png(path: Path, px):
    w, h = len(px[0]), len(px)
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in px)

    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def stone(rnd):
    px = [[(*rnd.choice(BRICK), 255) for _ in range(16)] for _ in range(16)]
    for i in range(16):
        px[0][i] = px[15][i] = px[i][0] = px[i][15] = (*MORTAR, 255)
    return px


def keystone(n, rnd):
    px = stone(rnd)
    # 3x3 sockets, each 2x2 with a rim, filled in reading order
    for idx in range(9):
        sx, sy = 3 + (idx % 3) * 4, 3 + (idx // 3) * 4
        for dy in range(-1, 3):
            for dx in range(-1, 3):
                px[sy + dy][sx + dx] = (*SOCKET_RIM, 255)
        for dy in range(2):
            for dx in range(2):
                c = SHARD[(dx + dy) % 2] if idx < n else SOCKET_EMPTY
                px[sy + dy][sx + dx] = (*c, 255)
    return px


def portal(frames=8):
    out = []
    for f in range(frames):
        t = f / frames * 2 * math.pi
        for y in range(16):
            row = []
            for x in range(16):
                cx, cy = x - 7.5, y - 7.5
                r = math.hypot(cx, cy)
                a = math.atan2(cy, cx)
                v = 0.5 + 0.5 * math.sin(a * 3 + r * 0.9 - t)
                v2 = 0.5 + 0.5 * math.sin(x * 0.7 + y * 0.4 + t)
                k = 0.65 * v + 0.35 * v2
                rr = int(20 + 60 * k)
                gg = int(60 + 130 * k)
                bb = int(110 + 140 * k)
                row.append((min(rr, 255), min(gg, 255), min(bb, 255), int(170 + 60 * k)))
            out.append(row)
    return out


def main(out: Path):
    out.mkdir(parents=True, exist_ok=True)
    for n in range(10):
        png(out / f"dread_portal_keystone_{n}.png", keystone(n, random.Random(7)))
    top = stone(random.Random(9))
    for i in range(5, 11):
        top[7][i] = top[8][i] = (*SOCKET_RIM, 255)
    png(out / "dread_portal_keystone_top.png", top)
    png(out / "dread_portal.png", portal())


if __name__ == "__main__":
    main(Path(sys.argv[1]))
