#!/usr/bin/env python3
"""Create opaque-base 64x64 human skin maps for the custom classroom NPC renderer."""
from pathlib import Path
import struct
import zlib

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/classmath/textures/entity"
TRANSPARENT = (0, 0, 0, 0)

def png(path, pixels):
    raw = b"".join(b"\x00" + bytes(c for pixel in row for c in pixel) for row in pixels)
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", 64, 64, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)

def paint(img, box, color):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1): img[y][x] = color

def skin(kind):
    img = [[TRANSPARENT for _ in range(64)] for _ in range(64)]
    is_teacher = kind == "teacher"
    face = (205, 158, 116, 255) if is_teacher else (235, 190, 148, 255)
    face_light = (227, 181, 137, 255) if is_teacher else (247, 207, 169, 255)
    hair = (57, 39, 32, 255) if is_teacher else (105, 67, 38, 255)
    hair_hi = (82, 55, 42, 255) if is_teacher else (145, 96, 53, 255)
    shirt = (47, 82, 105, 255) if is_teacher else (78, 117, 69, 255)
    shirt_hi = (68, 113, 139, 255) if is_teacher else (106, 151, 84, 255)
    pants = (42, 48, 58, 255) if is_teacher else (55, 72, 78, 255)
    pants_hi = (64, 70, 80, 255) if is_teacher else (77, 94, 96, 255)
    eye = (54, 43, 35, 255)
    white = (244, 229, 206, 255)
    # Head base: all six faces, with hair cap/back and a readable 8x8 face.
    paint(img, (0, 8, 8, 16), hair); paint(img, (16, 8, 24, 16), hair_hi); paint(img, (24, 8, 32, 16), hair)
    paint(img, (8, 0, 16, 8), hair); paint(img, (16, 0, 24, 8), face)
    paint(img, (8, 8, 16, 16), face)
    for x in range(8, 16): img[8][x] = hair; img[9][x] = hair_hi if x % 3 else hair
    # Eyes, eyebrows, simple nose/mouth pixels on the front face.
    for x in (9, 13): img[11][x] = hair
    for x in (10, 14): img[12][x] = (70, 111, 139, 255) if is_teacher else (92, 133, 81, 255)
    img[14][11] = (135, 76, 64, 255); img[14][12] = (135, 76, 64, 255)
    if is_teacher:
        paint(img, (8, 14, 16, 16), (124, 73, 56, 255))
    else:
        # Student fringe is asymmetrical to avoid a generic blank head.
        for x in (8, 9, 12, 13): img[10][x] = hair
    # Torso base UV panels (front/back/sides/top/bottom).
    paint(img, (16, 20, 20, 32), shirt); paint(img, (20, 20, 28, 32), shirt); paint(img, (28, 20, 32, 32), shirt); paint(img, (32, 20, 40, 32), shirt)
    paint(img, (20, 16, 28, 20), shirt_hi); paint(img, (28, 16, 36, 20), shirt)
    for y in range(21, 32):
        if y % 4 == 1:
            for x in range(21, 27): img[y][x] = shirt_hi
    # Teacher gets a jacket, pale shirt and tie on the front panel.
    if is_teacher:
        paint(img, (22, 20, 26, 32), (226, 217, 192, 255))
        paint(img, (23, 20, 25, 29), (157, 48, 42, 255))
        for y in (23, 27, 30): img[y][21] = (205, 177, 105, 255)
    else:
        # Small yellow school crest.
        img[23][22] = (232, 199, 92, 255); img[24][23] = (232, 199, 92, 255)
    # Limbs helper: paint base skin, then shirt sleeves/pants on upper sections.
    def arm(u, v, left=False):
        for box in ((u, v+4, u+4, v+16), (u+4, v+4, u+8, v+16), (u+8, v+4, u+12, v+16), (u+12, v+4, u+16, v+16)):
            paint(img, box, face)
        for box in ((u+4, v, u+8, v+4), (u+8, v, u+12, v+4)):
            paint(img, box, shirt)
        paint(img, (u, v+4, u+16, v+11), shirt)
        for y in range(v+4, v+11):
            if (y-v) % 3 == 0: paint(img, (u+4, y, u+8, y+1), shirt_hi)
        paint(img, (u, v+11, u+16, v+16), face)
        paint(img, (u+4, v+14, u+8, v+15), face_light)
    arm(40, 16); arm(32, 48, True)
    def leg(u, v):
        for box in ((u, v+4, u+4, v+16), (u+4, v+4, u+8, v+16), (u+8, v+4, u+12, v+16), (u+12, v+4, u+16, v+16)):
            paint(img, box, pants)
        paint(img, (u+4, v, u+8, v+4), pants_hi); paint(img, (u+8, v, u+12, v+4), pants)
        for y in range(v+4, v+16):
            if y % 4 == 0: paint(img, (u+4, y, u+8, y+1), pants_hi)
    leg(0, 16); leg(16, 48)
    # Leather shoes at the bottom ends of both leg islands.
    shoe = (55, 39, 34, 255) if is_teacher else (66, 52, 38, 255)
    paint(img, (0, 28, 16, 32), shoe); paint(img, (16, 60, 32, 64), shoe)
    return img

OUT.mkdir(parents=True, exist_ok=True)
for role in ("student", "teacher"):
    png(OUT / f"{role}.png", skin(role))
print(f"Generated human-proportioned player skins in {OUT}")
