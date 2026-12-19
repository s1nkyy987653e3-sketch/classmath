#!/usr/bin/env python3
"""Generate articulated-looking, pixel-grid furniture meshes from small cuboid parts.

All models stay within Minecraft's supported extended model bounds and use independent
textures for laminate, beech, powder-coated tube steel, paper, and rubber feet.
"""
from pathlib import Path
import json

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/classmath"
MODELS = ASSETS / "models/block"
ALL_FACES = {side: {"texture": "#material"} for side in ("north", "south", "east", "west", "up", "down")}


def build_model(name, textures, parts):
    elements = []
    for material, start, end in parts:
        elements.append({"from": list(start), "to": list(end),
                         "faces": {side: {"texture": f"#{material}"} for side in ALL_FACES}})
    particle = next((key for key in ("top", "wood", "paint", "shelf", "paper") if key in textures), next(iter(textures)))
    model = {"textures": {**textures, "particle": f"#{particle}"}, "elements": elements}
    (MODELS / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n")


# Two-seat classroom table: a quiet matte top, rolled edge, powder-coated frame,
# under-table braces, screw heads, and rubber feet.
build_model("student_desk", {
    "top": "classmath:block/student_desk_top",
    "wood": "classmath:block/student_desk_wood",
    "metal": "classmath:block/student_desk_metal",
    "rubber": "classmath:block/rubber_feet",
}, [
    ("wood", (-8, 7, 0), (24, 9, 16)),
    ("top", (-8, 9, 0), (24, 10, 16)),
    ("wood", (-7, 6, 1), (23, 8, 3)), ("wood", (-7, 6, 13), (23, 8, 15)),
    ("wood", (-7, 6, 3), (-5, 8, 13)), ("wood", (21, 6, 3), (23, 8, 13)),
    ("metal", (-6, 1, 2), (-4, 7, 4)), ("metal", (20, 1, 2), (22, 7, 4)),
    ("metal", (-6, 1, 12), (-4, 7, 14)), ("metal", (20, 1, 12), (22, 7, 14)),
    ("rubber", (-6, 0, 2), (-4, 1, 4)), ("rubber", (20, 0, 2), (22, 1, 4)),
    ("rubber", (-6, 0, 12), (-4, 1, 14)), ("rubber", (20, 0, 12), (22, 1, 14)),
    ("metal", (-4, 2, 3), (20, 3, 4)), ("metal", (-4, 2, 12), (20, 3, 13)),
    ("metal", (-4, 5, 4), (20, 6, 5)), ("metal", (-4, 5, 11), (20, 6, 12)),
    ("metal", (-2, 3, 5), (18, 4, 11)),
    ("metal", (-6, 8, 2), (-4, 9, 3)), ("metal", (20, 8, 2), (22, 9, 3)),
    ("metal", (-6, 8, 13), (-4, 9, 14)), ("metal", (20, 8, 13), (22, 9, 14)),
])

# Student chair, oriented toward north. The seat, bent-back board, slim tubular
# support, cross-braces and floor glides are separate readable shapes.
build_model("student_chair", {
    "wood": "classmath:block/student_chair_wood",
    "metal": "classmath:block/student_chair_metal",
    "rubber": "classmath:block/rubber_feet",
}, [
    ("wood", (3, 9, 4), (13, 10, 12)),
    ("wood", (3, 10, 4), (13, 11, 11)),
    ("wood", (3, 11, 11), (13, 18, 12)),
    ("wood", (4, 18, 11), (12, 19, 12)),
    ("metal", (4, 1, 5), (5, 9, 6)), ("metal", (11, 1, 5), (12, 9, 6)),
    ("metal", (4, 1, 10), (5, 9, 11)), ("metal", (11, 1, 10), (12, 9, 11)),
    ("rubber", (4, 0, 5), (5, 1, 6)), ("rubber", (11, 0, 5), (12, 1, 6)),
    ("rubber", (4, 0, 10), (5, 1, 11)), ("rubber", (11, 0, 10), (12, 1, 11)),
    ("metal", (4, 7, 5), (12, 8, 6)), ("metal", (4, 7, 10), (12, 8, 11)),
    ("metal", (4, 8, 10), (5, 17, 12)), ("metal", (11, 8, 10), (12, 17, 12)),
    ("metal", (4, 16, 11), (12, 17, 12)),
    ("metal", (4, 10, 5), (12, 11, 6)),
])

# The teacher's wider table gets a real modest drawer bank and hardware instead
# of a flat brown slab; paper and chalk are props already present in the texture.
build_model("teacher_desk", {
    "top": "classmath:block/teacher_desk_top",
    "wood": "classmath:block/teacher_desk_wood",
    "metal": "classmath:block/student_desk_metal",
    "paper": "classmath:block/teacher_desk_paper",
}, [
    ("wood", (-8, 8, 0), (24, 10, 16)), ("top", (-8, 10, 0), (24, 11, 16)),
    ("wood", (-7, 6, 1), (23, 8, 3)), ("wood", (-7, 6, 13), (23, 8, 15)),
    ("wood", (-6, 1, 2), (-2, 8, 14)),
    ("wood", (8, 1, 2), (22, 8, 14)),
    ("wood", (-2, 1, 2), (8, 8, 3)), ("wood", (-2, 1, 13), (8, 8, 14)),
    ("wood", (8, 6, 2), (22, 8, 14)),
    ("wood", (9, 2, 14), (21, 7, 15)),
    ("wood", (10, 2, 3), (20, 3, 14)), ("wood", (10, 5, 3), (20, 6, 14)),
    ("metal", (13, 4, 14), (17, 5, 15)), ("metal", (13, 7, 14), (17, 8, 15)),
    ("paper", (1, 11, 4), (8, 12, 11)),
    ("paper", (9, 11, 5), (15, 12, 10)),
])

# Teacher chair: wider, raised seat, thicker back panel and broad tubular feet.
build_model("teacher_chair", {
    "wood": "classmath:block/teacher_chair_wood",
    "metal": "classmath:block/teacher_chair_metal",
    "rubber": "classmath:block/rubber_feet",
}, [
    ("wood", (2, 10, 3), (14, 12, 13)),
    ("wood", (3, 12, 11), (13, 20, 13)),
    ("wood", (4, 20, 11), (12, 21, 13)),
    ("metal", (3, 1, 4), (4, 10, 5)), ("metal", (12, 1, 4), (13, 10, 5)),
    ("metal", (3, 1, 11), (4, 10, 12)), ("metal", (12, 1, 11), (13, 10, 12)),
    ("rubber", (3, 0, 4), (4, 1, 5)), ("rubber", (12, 0, 4), (13, 1, 5)),
    ("rubber", (3, 0, 11), (4, 1, 12)), ("rubber", (12, 0, 11), (13, 1, 12)),
    ("metal", (3, 8, 4), (13, 9, 5)), ("metal", (3, 8, 11), (13, 9, 12)),
    ("metal", (3, 9, 11), (4, 19, 13)), ("metal", (12, 9, 11), (13, 19, 13)),
    ("metal", (4, 18, 12), (12, 19, 13)),
])

# Taller bookcase module with three shelves, contrasting uprights and mixed spines.
build_model("bookshelf", {
    "paint": "classmath:block/bookshelf_paint",
    "shelf": "classmath:block/bookshelf_shelf",
    "paper": "classmath:block/bookshelf_paper",
}, [
    ("paint", (1, 0, 2), (15, 27, 14)),
    ("shelf", (0, 0, 1), (16, 1, 15)),
    ("shelf", (1, 8, 1), (15, 9, 15)),
    ("shelf", (1, 17, 1), (15, 18, 15)),
    ("shelf", (1, 26, 1), (15, 27, 15)),
    ("paint", (2, 1, 2), (3, 26, 3)), ("paint", (13, 1, 2), (14, 26, 3)),
    ("paper", (4, 2, 4), (6, 7, 12)), ("paper", (7, 2, 4), (9, 7, 12)),
    ("paper", (10, 2, 4), (12, 7, 12)), ("paper", (4, 10, 4), (5, 16, 12)),
    ("paper", (6, 10, 4), (9, 16, 12)), ("paper", (10, 10, 4), (12, 16, 12)),
    ("paper", (4, 19, 4), (7, 25, 12)), ("paper", (8, 19, 4), (10, 25, 12)),
    ("paper", (11, 19, 4), (13, 25, 12)),
])

# Compact open-sided cabinet module: powder-coated carcass, shelves, open cubbies,
# file spines and two upper doors with metal pulls. Repeated modules make a long bank.
build_model("cabinet", {
    "paint": "classmath:block/cabinet_paint",
    "shelf": "classmath:block/cabinet_shelf",
    "metal": "classmath:block/cabinet_metal",
    "paper": "classmath:block/cabinet_paper",
}, [
    ("paint", (0, 0, 3), (16, 28, 13)),
    ("metal", (0, 0, 12), (16, 28, 14)),
    ("shelf", (1, 1, 2), (15, 3, 14)),
    ("shelf", (1, 9, 2), (15, 10, 14)),
    ("shelf", (1, 18, 2), (15, 19, 14)),
    ("paint", (1, 19, 3), (7, 27, 4)), ("paint", (9, 19, 3), (15, 27, 4)),
    ("metal", (7, 19, 2), (9, 27, 4)),
    ("metal", (6, 21, 2), (7, 23, 3)), ("metal", (9, 21, 2), (10, 23, 3)),
    ("paper", (2, 3, 5), (5, 8, 11)), ("paper", (6, 3, 5), (9, 8, 11)),
    ("paper", (10, 3, 5), (13, 8, 11)),
    ("paper", (2, 10, 5), (4, 17, 11)), ("paper", (5, 10, 5), (8, 17, 11)),
    ("paper", (9, 10, 5), (12, 17, 11)), ("paper", (12, 10, 5), (14, 17, 11)),
])

print("Generated detailed desk, chair, teacher desk, and cabinet models.")
