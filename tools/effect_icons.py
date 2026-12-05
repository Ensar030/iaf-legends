"""Draws the 18x18 status-effect icons to assets/iaf_legends/textures/mob_effect. Needs Pillow."""
import os
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/iaf_legends/textures/mob_effect")
os.makedirs(OUT, exist_ok=True)


def icon(name, draw):
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    im.save(os.path.join(OUT, name + ".png"))


def bloodlust(d):  # a blood drop with two fangs
    drop = [(9, 1), (8, 3), (6, 6), (5, 9), (6, 12), (9, 14), (12, 12), (13, 9), (12, 6), (10, 3)]
    d.polygon(drop, fill=(150, 8, 20, 255), outline=(70, 0, 8, 255))
    d.polygon([(8, 4), (7, 7), (6, 9), (7, 10), (8, 7)], fill=(235, 70, 80, 255))
    d.polygon([(6, 12), (7, 17), (8, 12)], fill=(245, 245, 235, 255), outline=(150, 150, 150, 255))
    d.polygon([(10, 12), (11, 17), (12, 12)], fill=(245, 245, 235, 255), outline=(150, 150, 150, 255))


def purity(d):  # a four-point sparkle
    d.polygon([(9, 1), (11, 7), (17, 9), (11, 11), (9, 17), (7, 11), (1, 9), (7, 7)], fill=(250, 250, 255, 255), outline=(120, 190, 240, 255))
    d.ellipse([7, 7, 11, 11], fill=(150, 220, 255, 255))


def wolfsbane(d):  # a purple monkshood flower on a stem
    d.line([(9, 17), (9, 8)], fill=(40, 130, 50, 255), width=2)
    d.polygon([(9, 12), (4, 10), (7, 13)], fill=(50, 150, 60, 255))
    d.polygon([(9, 13), (14, 11), (11, 14)], fill=(50, 150, 60, 255))
    d.polygon([(5, 2), (13, 2), (14, 8), (9, 10), (4, 8)], fill=(110, 60, 190, 255), outline=(60, 25, 120, 255))
    d.line([(9, 3), (9, 9)], fill=(160, 110, 230, 255))


def frostbite(d):  # an ice crystal
    c = (170, 225, 255, 255)
    for a, b in (((9, 1), (9, 17)), ((2, 5), (16, 13)), ((16, 5), (2, 13))):
        d.line([a, b], fill=c, width=2)
    d.ellipse([6, 6, 12, 12], fill=(235, 250, 255, 255), outline=(90, 160, 230, 255))


for n, f in (("bloodlust", bloodlust), ("purity", purity), ("wolfsbane", wolfsbane), ("frostbite", frostbite)):
    icon(n, f)
print("ok")
