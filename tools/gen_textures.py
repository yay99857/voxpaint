"""
Generates crisp pixel-art textures for VoxPaint paint coat,
GUI color wheel sprites, and the mod icon.
Uses pure Python PNG encoding (zlib + struct) so it runs with zero external dependencies.
"""
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "voxpaint", "textures")


def write_png(path, width, height, rgba_rows):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for row in rgba_rows:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r & 0xFF, g & 0xFF, b & 0xFF, a & 0xFF))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), 9)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", ihdr))
        f.write(chunk(b"IDAT", idat))
        f.write(chunk(b"IEND", b""))


def make_grid(w=16, h=16, fill=(0, 0, 0, 0)):
    return [[fill for _ in range(w)] for _ in range(h)]


def generate_paint_coat():
    grid = make_grid()
    for y in range(16):
        for x in range(16):
            n = ((x * 13 + y * 29 + (x ^ y) * 7) % 11) - 5
            v = max(232, min(252, 244 + n))
            grid[y][x] = (v, v, v, 255)
    write_png(os.path.join(ASSETS, "block", "paint_coat.png"), 16, 16, grid)


CLEAR = (0, 0, 0, 0)


def generate_logo():
    size = 64
    grid = make_grid(size, size, (34, 16, 20, 255))
    cx, cy = 32, 32
    swatches = [
        (223, 52, 52, 255),
        (245, 166, 35, 255),
        (156, 214, 56, 255),
        (69, 199, 232, 255),
        (58, 82, 200, 255),
        (168, 68, 204, 255),
        (235, 110, 154, 255),
        (123, 75, 42, 255),
    ]
    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if 26 <= d <= 29:
                grid[y][x] = (125, 59, 34, 255)
            elif 17 <= d <= 25:
                ang = (math.atan2(dy, dx) + math.pi) / (2 * math.pi)
                idx = int(ang * len(swatches)) % len(swatches)
                grid[y][x] = swatches[idx]
            elif d < 12:
                grid[y][x] = (232, 232, 238, 255) if ((x // 4 + y // 4) % 2 == 0) else (205, 205, 214, 255)
    write_png(os.path.join(RES, "voxpaint_logo.png"), size, size, grid)


def generate_gui_sprites():
    gui_dir = os.path.join(ASSETS, "gui")

    # 1. swatch_frame.png (24x24): symmetrical beveled walnut medallion rim with transparent center
    sf = make_grid(24, 24, CLEAR)
    cx = cy = 11.5
    for y in range(24):
        for x in range(24):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if 10.2 <= d <= 11.7:
                sf[y][x] = (54, 22, 13, 255)
            elif 8.7 <= d < 10.2:
                if dx + dy < -2.0:
                    sf[y][x] = (158, 86, 50, 255)
                elif dx + dy > 3.0:
                    sf[y][x] = (96, 44, 24, 255)
                else:
                    sf[y][x] = (128, 62, 34, 255)
            elif 7.4 <= d < 8.7:
                sf[y][x] = (46, 20, 14, 255)
    write_png(os.path.join(gui_dir, "swatch_frame.png"), 24, 24, sf)

    # 2. swatch_fill.png (24x24): symmetrical domed white paint bead for clean ARGB tinting
    fill = make_grid(24, 24, CLEAR)
    for y in range(24):
        for x in range(24):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if d < 7.6:
                if -4.6 <= dx <= -1.2 and -4.6 <= dy <= -1.2 and (dx + dy) < -4.2:
                    fill[y][x] = (255, 255, 255, 255)
                elif dx + dy > 4.2:
                    fill[y][x] = (218, 218, 224, 255)
                else:
                    fill[y][x] = (246, 246, 248, 255)
    write_png(os.path.join(gui_dir, "swatch_fill.png"), 24, 24, fill)

    # 3. swatch_ring.png (28x28): crisp symmetrical circular selection halo (white for tinting)
    ring = make_grid(28, 28, CLEAR)
    rcx = rcy = 13.5
    for y in range(28):
        for x in range(28):
            d = math.hypot(x - rcx, y - rcy)
            if 11.6 <= d <= 13.4:
                ring[y][x] = (255, 255, 255, 255)
    write_png(os.path.join(gui_dir, "swatch_ring.png"), 28, 28, ring)


if __name__ == "__main__":
    # Item icons (brush_handle.png, brush_bristles.png) are authored in Pontilha:
    # see art-src/artisan_brush.pontilha.
    generate_paint_coat()
    generate_logo()
    generate_gui_sprites()
    print("Generated VoxPaint block/GUI textures successfully.")
