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

def skin(kind, variant=0):
    img = [[TRANSPARENT for _ in range(64)] for _ in range(64)]
    is_teacher = kind == "teacher"
    student_styles = [
        ((235, 190, 148, 255), (247, 207, 169, 255), (105, 67, 38, 255), (145, 96, 53, 255), (78, 117, 69, 255), (106, 151, 84, 255), (55, 72, 78, 255), (77, 94, 96, 255)),
        ((210, 168, 126, 255), (232, 190, 146, 255), (45, 37, 34, 255), (80, 67, 57, 255), (57, 96, 135, 255), (82, 128, 165, 255), (45, 55, 72, 255), (67, 80, 100, 255)),
        ((244, 204, 164, 255), (252, 219, 183, 255), (177, 130, 66, 255), (215, 172, 96, 255), (133, 61, 68, 255), (173, 82, 86, 255), (63, 65, 74, 255), (90, 92, 101, 255)),
        ((226, 184, 153, 255), (245, 207, 178, 255), (55, 43, 39, 255), (91, 68, 53, 255), (58, 83, 63, 255), (91, 116, 78, 255), (57, 62, 68, 255), (77, 82, 89, 255)),
        ((196, 145, 111, 255), (221, 173, 135, 255), (31, 28, 28, 255), (68, 58, 53, 255), (112, 104, 91, 255), (151, 142, 126, 255), (50, 57, 67, 255), (74, 83, 94, 255)),
        ((237, 197, 164, 255), (252, 219, 187, 255), (130, 77, 50, 255), (174, 111, 67, 255), (65, 77, 112, 255), (93, 111, 146, 255), (64, 59, 62, 255), (87, 81, 84, 255)),
    ]
    sf, sfl, sh, shl, ss, ssh, sp, sph = student_styles[variant % len(student_styles)]
    face = (205, 158, 116, 255) if is_teacher else sf
    face_light = (227, 181, 137, 255) if is_teacher else sfl
    hair = (57, 39, 32, 255) if is_teacher else sh
    hair_hi = (82, 55, 42, 255) if is_teacher else shl
    shirt = (47, 82, 105, 255) if is_teacher else ss
    shirt_hi = (68, 113, 139, 255) if is_teacher else ssh
    pants = (42, 48, 58, 255) if is_teacher else sp
    pants_hi = (64, 70, 80, 255) if is_teacher else sph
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
for style in range(6):
    png(OUT / f"student_{style + 1}.png", skin("student", style))
png(OUT / "teacher.png", skin("teacher"))
print(f"Generated six student skins and one teacher skin in {OUT}")
