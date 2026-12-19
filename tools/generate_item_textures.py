#!/usr/bin/env python3
"""Generate crisp 16x16 pixel-art icons for ClassMath inventory items."""
from pathlib import Path
import struct
import zlib

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/classmath/textures/item"

def write_png(path, pixels):
    raw = b"".join(b"\x00" + bytes(channel for rgba in row for channel in rgba) for row in pixels)
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">2I5B", 16, 16, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.write_bytes(data)

def canvas(color=(0, 0, 0, 0)):
    return [[color for _ in range(16)] for _ in range(16)]

def rect(img, x0, y0, x1, y1, color):
    for y in range(y0, y1):
        for x in range(x0, x1): img[y][x] = color

# Smartphone: bevelled charcoal body, glass screen, tiny camera and home key.
p = canvas()
rect(p, 4, 0, 12, 1, (13, 21, 25, 255)); rect(p, 3, 1, 13, 15, (28, 39, 43, 255)); rect(p, 4, 1, 12, 14, (83, 100, 98, 255))
rect(p, 5, 2, 11, 12, (17, 42, 50, 255)); rect(p, 6, 3, 10, 4, (44, 120, 135, 255)); rect(p, 6, 5, 10, 6, (91, 177, 167, 255))
rect(p, 6, 8, 10, 8, (228, 219, 186, 255)); rect(p, 6, 10, 9, 10, (228, 219, 186, 255)); rect(p, 7, 13, 9, 13, (13, 21, 25, 255))
p[1][7] = (187, 204, 192, 255); p[1][8] = (36, 48, 51, 255); p[0][7] = (33, 45, 48, 255)
write_png(OUT / "phone.png", p)

# Exam paper: warm paper, dog-ear, red rubric header and ruled answer lines.
p = canvas(); paper=(240,225,190,255); shadow=(131,104,68,255); ink=(67,83,72,255); red=(154,64,53,255)
rect(p, 3, 1, 13, 15, shadow); rect(p, 2, 0, 12, 14, paper); rect(p, 10, 0, 12, 2, (202,181,139,255)); rect(p, 10, 0, 12, 1, (250,239,210,255))
rect(p, 4, 2, 9, 3, red); rect(p, 4, 5, 10, 5, ink); rect(p, 4, 7, 10, 7, ink); rect(p, 4, 9, 10, 9, ink); rect(p, 4, 11, 10, 11, ink)
for y in (5,7,9,11): p[y][3]=(176,147,103,255)
rect(p, 4, 13, 8, 13, (194,83,68,255)); write_png(OUT / "exam_sheet.png", p)

# Crumpled note: irregular folded paper silhouette with hand-shaded creases.
p = canvas(); paper=(220,210,180,255); light=(248,239,208,255); mid=(164,146,112,255); dark=(103,91,75,255)
for y, span in ((2,(6,10)),(3,(4,12)),(4,(3,13)),(5,(2,13)),(6,(2,14)),(7,(1,14)),(8,(2,14)),(9,(2,13)),(10,(3,13)),(11,(3,12)),(12,(4,11)),(13,(5,10))): rect(p, span[0], y, span[1], y+1, paper)
for x,y in ((5,3),(9,3),(3,5),(11,5),(5,7),(8,8),(3,10),(10,11),(6,12)): p[y][x]=light
for x,y in ((8,4),(4,6),(12,7),(6,9),(9,10),(5,11)): p[y][x]=mid
for x,y in ((7,5),(9,7),(4,9),(11,10)): p[y][x]=dark
write_png(OUT / "crumpled_paper.png", p)
print(f"Generated item icons in {OUT}")
