#!/usr/bin/env python3
"""Generate small, deterministic 16x16 pixel-art textures for ClassMath assets."""
from pathlib import Path
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/classmath/textures/block"
PALETTES = {
    "wood": [(83, 48, 31), (113, 67, 40), (145, 91, 52), (172, 119, 72), (201, 154, 97)],
    "laminate": [(201, 203, 197), (216, 217, 210), (228, 229, 221), (239, 239, 231), (248, 247, 239)],
    "beech": [(167, 125, 80), (190, 148, 96), (211, 172, 119), (225, 193, 144), (239, 213, 171)],
    "white_metal": [(158, 165, 164), (187, 192, 189), (211, 214, 209), (230, 231, 226), (245, 245, 239)],
    "rubber": [(28, 31, 31), (39, 43, 42), (54, 57, 54), (72, 75, 70), (92, 94, 87)],
    "cabinet": [(104, 118, 112), (139, 151, 143), (174, 183, 174), (202, 209, 199), (223, 226, 216)],
    "metal": [(49, 57, 58), (76, 87, 87), (105, 117, 113), (145, 153, 143), (183, 185, 168)],
    "paper": [(192, 166, 116), (220, 198, 151), (238, 222, 179), (248, 236, 204), (255, 247, 222)],
    "board": [(19, 54, 47), (27, 72, 60), (36, 91, 72), (55, 111, 85), (142, 184, 150)],
    "frame": [(55, 34, 27), (88, 50, 36), (121, 74, 48), (157, 101, 64), (196, 145, 91)],
    "paint": [(35, 83, 62), (46, 112, 78), (62, 139, 91), (83, 158, 106), (124, 183, 128)],
    "glow": [(70, 71, 63), (117, 113, 91), (191, 170, 117), (245, 220, 153), (255, 244, 197)],
    "screen": [(14, 30, 39), (19, 51, 63), (30, 83, 97), (57, 136, 142), (130, 204, 183)],
    "leaf": [(26, 73, 43), (42, 107, 52), (66, 139, 61), (97, 164, 73), (147, 188, 91)],
    "pot": [(91, 48, 35), (133, 65, 43), (174, 86, 53), (199, 112, 70), (227, 151, 97)],
    "clock": [(55, 42, 32), (111, 77, 48), (188, 154, 104), (232, 213, 164), (248, 239, 204)],
}

def png(path, pixels):
    raw = b"".join(b"\x00" + bytes(c for pixel in row for c in pixel) for row in pixels)
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", 16, 16, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)

def make(name):
    rng = random.Random(name)
    if name == "rubber_feet": family = "rubber"
    elif name.endswith("_top") or name.endswith("_desk_wood"): family = "laminate"
    elif name.endswith("chair_wood"): family = "beech"
    elif name.endswith("desk_metal") or name.endswith("chair_metal") or name in ("ceiling_light_frame", "chalkboard_frame"): family = "white_metal"
    elif name == "cabinet_paint": family = "cabinet"
    elif "metal" in name: family = "metal"
    elif "paper" in name or name.endswith("_chalk"): family = "paper"
    elif "board" in name: family = "board"
    elif "frame" in name: family = "frame"
    elif "paint" in name or "shelf" in name: family = "paint" if "paint" in name else "wood"
    elif "glow" in name: family = "glow"
    elif "screen" in name: family = "screen"
    elif "leaf" in name: family = "leaf"
    elif "pot" in name: family = "pot"
    elif "clock" in name or "face" in name: family = "clock"
    else: family = "wood"
    pal = PALETTES[family]
    image = [[pal[2] for _ in range(16)] for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if family == "wood":
                idx = 1 + ((y // 3 + (x // 5)) % 3)
                if x % 7 == (y * 3) % 7: idx = min(4, idx + 1)
                if y in (0, 15): idx = max(0, idx - 1)
            elif family == "laminate":
                idx = 2 + ((x // 6 + y // 8) % 2)
                if x in (0, 15) or y in (0, 15): idx = 1
                if (x + y * 3) % 11 == 0: idx = min(4, idx + 1)
            elif family == "beech":
                idx = 1 + ((x // 4 + y // 6) % 3)
                if x in (0, 15) or y in (0, 15): idx = 0
            elif family == "white_metal":
                idx = 2 + (x // 6) % 2
                if x in (0, 15) or y in (0, 15): idx = 1
                if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)): idx = 4
            elif family == "rubber":
                idx = 1 + ((x // 4 + y // 5) % 2)
                if (x + y) % 9 == 0: idx = 3
            elif family == "cabinet":
                idx = 1 + ((x // 5 + y // 7) % 3)
                if x in (0, 15) or y in (0, 15): idx = 0
            elif family == "metal":
                idx = 1 + (x // 5) % 3
                if x in (0, 15) or y in (0, 15): idx = max(0, idx - 1)
                if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)): idx = 4
            elif family in ("paper", "clock"):
                idx = 2 + ((x + y // 5) % 2)
                if y in (0, 15): idx = max(0, idx - 1)
                if family == "paper" and "paper" in name and y in (4, 8, 12): idx = 1
            elif family == "board":
                idx = 1 + ((x + y) % 2 == 0)
                if y in (0, 15) or x in (0, 15): idx = 3
                if (y in (4, 9, 12) and 3 <= x <= 12 and (x + y) % 4 != 0): idx = 4
            elif family == "frame":
                idx = 1 + (y // 5) % 3
                if x in (0, 15) or y in (0, 15): idx = 4
            elif family == "paint":
                idx = 1 + ((x // 4 + y // 5) % 3)
                if x in (0, 15) or y in (0, 15): idx = 0
            elif family == "glow":
                dist = abs(x - 7.5) + abs(y - 7.5)
                idx = 4 if dist < 4 else 3 if dist < 8 else 1
                if x in (0, 15) or y in (0, 15): idx = 0
            elif family == "screen":
                idx = 1 + ((x // 4 + y // 4) % 2)
                if 3 <= x <= 12 and y in (5, 9): idx = 4
                if y == 7 and x in (4, 5, 8, 9, 11): idx = 3
            elif family == "leaf":
                idx = 1 + ((x + y * 2 + rng.randrange(2)) % 4)
                if (x + y) % 7 == 0: idx = 4
            elif family == "pot":
                idx = 2 + (y // 5) % 2
                if y < 3: idx = 1
                if x in (3, 12) and 4 <= y <= 13: idx = 4
            image[y][x] = pal[idx]
    if "clock_face" in name:
        for p in range(2, 14): image[7][p] = pal[0]
        for p in range(3, 13): image[p][8] = pal[0]
        image[7][8] = (33, 34, 31)
    if "display_screen_screen" in name:
        for y in range(5, 11):
            for x in range(4, 13): image[y][x] = pal[1]
        for x, y in ((5, 8), (6, 7), (7, 8), (8, 9), (9, 8), (10, 7), (11, 8)):
            image[y][x] = pal[4]
    if "teacher_desk_paper" in name or "paper_stack_paper" in name:
        for y in (3, 6, 9, 12):
            for x in range(3, 13): image[y][x] = (112, 133, 104)
    return image

names = [
    "bookshelf_paint", "bookshelf_paper", "bookshelf_shelf",
    "cabinet_metal", "cabinet_paint", "cabinet_paper", "cabinet_shelf",
    "ceiling_light_frame", "ceiling_light_glow",
    "chalkboard_board", "chalkboard_chalk", "chalkboard_frame",
    "display_screen_frame", "display_screen_metal", "display_screen_screen",
    "paper_stack_paper", "potted_tree_leaf", "potted_tree_pot", "potted_tree_wood",
    "student_chair_metal", "student_chair_wood", "student_desk_metal", "student_desk_top", "student_desk_wood",
    "teacher_chair_metal", "teacher_chair_wood", "teacher_desk_paper", "teacher_desk_top", "teacher_desk_wood", "rubber_feet",
    "wall_clock_face", "wall_clock_frame", "wall_clock_metal",
]
ROOT.mkdir(parents=True, exist_ok=True)
for name in names:
    png(ROOT / f"{name}.png", make(name))
print(f"Generated {len(names)} 16x16 pixel-art textures in {ROOT}")
