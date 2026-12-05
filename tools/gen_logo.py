"""Draws the mod logo (512x512) to src/main/resources/logo.png and docs/logo.png. Needs Pillow."""
import math
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = 4                      # supersampling
N = 512 * S
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")


def p(x, y):
    return (x * S, y * S)


def glow(layer, radius, strength=1.0):
    blur = layer.filter(ImageFilter.GaussianBlur(radius * S))
    if strength != 1.0:
        a = blur.getchannel("A").point(lambda v: min(255, int(v * strength)))
        blur.putalpha(a)
    return blur


# background: deep night gradient, rounded square
bg = Image.new("RGBA", (N, N), (0, 0, 0, 0))
px = ImageDraw.Draw(bg)
for y in range(N):
    t = y / N
    r = int(14 + 26 * t)
    g = int(10 + 8 * t)
    b = int(34 + 40 * t)
    px.line([(0, y), (N, y)], fill=(r, g, b, 255))
mask = Image.new("L", (N, N), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, N - 1, N - 1], radius=90 * S, fill=255)
bg.putalpha(mask)

img = bg.copy()

# violet radial haze behind the emblem
haze = Image.new("RGBA", (N, N), (0, 0, 0, 0))
ImageDraw.Draw(haze).ellipse([p(96, 70), p(416, 390)], fill=(150, 70, 255, 150))
img = Image.alpha_composite(img, glow(haze, 60))

# wings: two mirrored fans of bat-wing fingers
wings = Image.new("RGBA", (N, N), (0, 0, 0, 0))
wd = ImageDraw.Draw(wings)
cx, cy = 256, 215
for side in (-1, 1):
    def w(x, y):
        return p(cx + side * x, y)
    membrane = [w(24, 190), w(70, 120), w(150, 62), w(236, 42), w(190, 96), w(212, 128),
                w(160, 150), w(172, 190), w(116, 196), w(110, 236), w(70, 218), w(40, 262)]
    wd.polygon(membrane, fill=(88, 40, 170, 255))
    # fingers
    for tip in [(236, 42), (212, 128), (172, 190), (110, 236)]:
        wd.line([w(22, 178), w(*tip)], fill=(196, 140, 255, 255), width=5 * S)
img = Image.alpha_composite(img, glow(wings, 10, 0.9))
img = Image.alpha_composite(img, wings)

# central lightning bolt
bolt = [(280, 60), (196, 232), (246, 232), (214, 372), (326, 182), (272, 182), (312, 60)]
bl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
ImageDraw.Draw(bl).polygon([p(x, y) for x, y in bolt], fill=(230, 200, 255, 255))
img = Image.alpha_composite(img, glow(bl, 16, 1.6))
img = Image.alpha_composite(img, glow(bl, 5, 1.2))
core = Image.new("RGBA", (N, N), (0, 0, 0, 0))
cd = ImageDraw.Draw(core)
cd.polygon([p(x, y) for x, y in bolt], fill=(250, 240, 255, 255), outline=(190, 120, 255, 255), width=3 * S)
img = Image.alpha_composite(img, core)

# small fire / ice sparks around the bolt: orange left, ice-blue right
sp = Image.new("RGBA", (N, N), (0, 0, 0, 0))
sd = ImageDraw.Draw(sp)
for i, (x, y, rr) in enumerate([(120, 330, 9), (150, 300, 6), (96, 296, 5), (392, 330, 9), (362, 300, 6), (416, 296, 5)]):
    col = (255, 150, 50, 255) if x < 256 else (120, 220, 255, 255)
    sd.ellipse([p(x - rr, y - rr), p(x + rr, y + rr)], fill=col)
img = Image.alpha_composite(img, glow(sp, 8, 1.4))
img = Image.alpha_composite(img, sp)

# title
def font(size):
    for name in ("impact.ttf", "arialbd.ttf", "segoeuib.ttf"):
        path = os.path.join("C:/Windows/Fonts", name)
        if os.path.exists(path):
            return ImageFont.truetype(path, size * S)
    return ImageFont.load_default()


def centred(draw, text, y, f, fill, spacing=0):
    widths = [draw.textlength(ch, font=f) + spacing * S for ch in text]
    total = sum(widths) - spacing * S
    x = (N - total) / 2
    for ch, wd_ in zip(text, widths):
        draw.text((x, y * S), ch, font=f, fill=fill)
        x += wd_


tl = Image.new("RGBA", (N, N), (0, 0, 0, 0))
td = ImageDraw.Draw(tl)
centred(td, "ICE AND FIRE", 392, font(30), (255, 255, 255, 255), 4)
centred(td, "LEGENDS", 428, font(58), (214, 160, 255, 255), 6)
shadow = Image.new("RGBA", (N, N), (0, 0, 0, 0))
ImageDraw.Draw(shadow).bitmap((0, 0), tl.getchannel("A"), fill=(0, 0, 0, 255))
shadow = shadow.filter(ImageFilter.GaussianBlur(4 * S))
img = Image.alpha_composite(img, shadow)
img = Image.alpha_composite(img, glow(tl, 6, 0.7))
img = Image.alpha_composite(img, tl)

# frame
fr = ImageDraw.Draw(img)
fr.rounded_rectangle([6 * S, 6 * S, N - 7 * S, N - 7 * S], radius=86 * S, outline=(170, 110, 255, 255), width=5 * S)

out = img.resize((512, 512), Image.LANCZOS)
for rel in ("src/main/resources/logo.png", "docs/logo.png"):
    path = os.path.normpath(os.path.join(ROOT, rel))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    out.save(path)
    print(path)
