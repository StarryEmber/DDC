#!/usr/bin/env python3
"""生成 App 图标和通知小图标（纯标准库，无需 Pillow）"""
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

ACCENT = (76, 141, 255)
WHITE = (255, 255, 255)


def png(path, w, h, rows):
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = rows[y][x]
            raw += bytes((r, g, b, a))

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    blob = b"\x89PNG\r\n\x1a\n"
    blob += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    blob += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    blob += chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(blob)


def sd_rrect(x, y, x0, y0, x1, y1, r):
    cx, cy = (x0 + x1) / 2.0, (y0 + y1) / 2.0
    hw, hh = (x1 - x0) / 2.0 - r, (y1 - y0) / 2.0 - r
    qx = abs(x - cx) - hw
    qy = abs(y - cy) - hh
    return math.hypot(max(qx, 0.0), max(qy, 0.0)) + min(max(qx, qy), 0.0) - r


def sd_seg(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    wx, wy = px - ax, py - ay
    t = (wx * vx + wy * vy) / (vx * vx + vy * vy)
    t = max(0.0, min(1.0, t))
    return math.hypot(px - (ax + t * vx), py - (ay + t * vy))


def sd_check(x, y, pts, thick):
    return min(sd_seg(x, y, *pts[i], *pts[i + 1]) for i in range(len(pts) - 1)) - thick / 2.0


def app_icon(x, y):
    if sd_rrect(x, y, 0.02, 0.02, 0.98, 0.98, 0.23) > 0:
        return (0, 0, 0, 0)
    if sd_rrect(x, y, 0.24, 0.27, 0.76, 0.73, 0.07) <= 0:
        if sd_check(x, y, [(0.35, 0.50), (0.45, 0.61), (0.65, 0.38)], 0.085) <= 0:
            return ACCENT + (255,)
        return WHITE + (255,)
    return ACCENT + (255,)


def stat_icon(x, y):
    if sd_check(x, y, [(0.16, 0.53), (0.40, 0.77), (0.85, 0.29)], 0.16) <= 0:
        return WHITE + (255,)
    return (0, 0, 0, 0)


def render(path, size, scene, ss=4):
    rows = []
    for py in range(size):
        row = []
        for px in range(size):
            acc = [0.0, 0.0, 0.0, 0.0]
            for sy in range(ss):
                for sx in range(ss):
                    x = (px + (sx + 0.5) / ss) / size
                    y = (py + (sy + 0.5) / ss) / size
                    r, g, b, a = scene(x, y)
                    f = a / 255.0
                    acc[0] += r * f
                    acc[1] += g * f
                    acc[2] += b * f
                    acc[3] += a
            n = ss * ss
            a = acc[3] / n
            if a <= 0.5:
                row.append((0, 0, 0, 0))
            else:
                f = a / 255.0
                row.append((int(acc[0] / n / f) if f else 0,
                            int(acc[1] / n / f) if f else 0,
                            int(acc[2] / n / f) if f else 0,
                            int(round(a))))
        rows.append(row)
    png(path, size, size, rows)
    print("  ", os.path.relpath(path, ROOT), size)


def main():
    for d, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        render(os.path.join(ROOT, "res", "mipmap-" + d, "ic_launcher.png"), size, app_icon)
    for d, size in (("xhdpi", 48), ("xxhdpi", 72), ("xxxhdpi", 96)):
        render(os.path.join(ROOT, "res", "drawable-" + d, "ic_stat.png"), size, stat_icon, ss=3)


main()
