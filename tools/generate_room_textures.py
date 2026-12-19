#!/usr/bin/env python3
"""Generate repeatable low-noise classroom surfaces and pale school-furniture materials."""
from pathlib import Path
import json
import struct
import zlib

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/classmath"
BLOCKS = ASSETS / "textures/block"


def write_png(path, pixels):
    height, width = len(pixels), len(pixels[0])
    raw = b"".join(b"\0" + bytes(channel for pixel in row for channel in pixel) for row in pixels)
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", width, height, 8, 2, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    path.write_bytes(png)


def tile_floor():
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 1, 15) or y in (0, 1, 15):
                c = (119, 125, 126)
            else:
                shade = ((x * 13 + y * 7 + (x * y) % 11) % 9) - 4
                c = tuple(max(0, min(255, n + shade)) for n in (201, 204, 201))
            row.append(c)
        px.append(row)
    return px


def plaster(base, seed):
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            d = ((x * 17 + y * 11 + (x + seed) * (y + 3)) % 7) - 3
            row.append(tuple(max(0, min(255, v + d)) for v in base))
        px.append(row)
    return px


def panel_ceiling():
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 15) or y in (0, 15): c = (177, 181, 179)
            else:
                shade = ((x // 4 + y // 4) % 2) * 3
                c = (233 - shade, 234 - shade, 229 - shade)
            row.append(c)
        px.append(row)
    return px


def laminate():
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            noise = ((x * 5 + y * 9 + (x * y) % 13) % 5) - 2
            row.append(tuple(max(0, min(255, c + noise)) for c in (224, 225, 218)))
        px.append(row)
    return px


def chair_beech():
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            stripe = ((x // 3 + y // 7) % 3) * 5
            n = ((x * 3 + y * 7) % 5) - 2
            row.append((207 + stripe + n, 169 + stripe + n, 119 + stripe + n))
        px.append(row)
    return px


def door_texture(upper=False):
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 1, 14, 15) or y in (0, 15):
                c = (38, 76, 56)
            elif x in (3, 12) or y in (3, 12):
                c = (54, 96, 69)
            elif (x in (4, 11) or y in (4, 11)):
                c = (92, 128, 94)
            else:
                grain = ((x * 5 + y * 3) % 5) - 2
                c = (72 + grain, 109 + grain, 78 + grain)
            if not upper and 9 <= x <= 10 and 7 <= y <= 9:
                c = (191, 162, 88) if y == 8 else (125, 100, 59)
            row.append(c)
        px.append(row)
    return px

def light_metal():
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            v = 222 if x in (0, 15) or y in (0, 15) else (239 if x % 5 == 0 else 230)
            row.append((v, v + (v < 245), min(255, v + 2)))
        px.append(row)
    return px


for name, image in {
    "classroom_floor": tile_floor(),
    "classroom_wall": plaster((232, 231, 222), 2),
    "chalkboard_wall": plaster((107, 139, 111), 7),
    "ceiling_panel": panel_ceiling(),
    "student_desk_top": laminate(),
    "student_desk_wood": laminate(),
    "teacher_desk_top": laminate(),
    "teacher_desk_wood": laminate(),
    "student_chair_wood": chair_beech(),
    "teacher_chair_wood": chair_beech(),
    "student_desk_metal": light_metal(),
    "teacher_chair_metal": light_metal(),
    "student_chair_metal": light_metal(),
    "classroom_door_lower": door_texture(False),
    "classroom_door_upper": door_texture(True),
    "teacher_desk_paper": plaster((242, 239, 222), 4),
}.items():
    write_png(BLOCKS / f"{name}.png", image)

for name in ("classroom_floor", "classroom_wall", "chalkboard_wall", "ceiling_panel"):
    model = {"parent": "minecraft:block/cube_all", "textures": {"all": f"classmath:block/{name}"}}
    (ASSETS / "models/block" / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n")
    (ASSETS / "models/item" / f"{name}.json").write_text(json.dumps({"parent": f"classmath:block/{name}"}, indent=2) + "\n")
    (ASSETS / "blockstates" / f"{name}.json").write_text(json.dumps({"variants": {"": {"model": f"classmath:block/{name}"}}}, indent=2) + "\n")
door_textures = {"lower": "classroom_door_lower", "upper": "classroom_door_upper"}
faces = {face: {"texture": "#all"} for face in ("north", "south", "east", "west", "up", "down")}
for half, texture in door_textures.items():
    model = {"textures": {"all": f"classmath:block/{texture}", "particle": "#all"},
             "elements": [{"from": [14, 0, 0], "to": [16, 16, 16], "faces": faces}]}
    (ASSETS / "models/block" / f"classroom_door_{half}.json").write_text(json.dumps(model, indent=2) + "\n")
(ASSETS / "blockstates" / "classroom_door.json").write_text(json.dumps({"variants": {
    "half=lower": {"model": "classmath:block/classroom_door_lower"},
    "half=upper": {"model": "classmath:block/classroom_door_upper"}
}}, indent=2) + "\n")
(ASSETS / "models/item" / "classroom_door.json").write_text(json.dumps({"parent": "classmath:block/classroom_door_lower"}, indent=2) + "\n")
print("Generated tiled floor, painted walls, acoustic ceiling, school-furniture materials and closed door.")
