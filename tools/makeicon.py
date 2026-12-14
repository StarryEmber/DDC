#!/usr/bin/env python3
"""生成 App 图标与通知小图标（纯标准库，无 Pillow 依赖）

样式跟界面一致：墨色底 + 一块右下切角的酸黄 + 墨色对勾。
"""
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

INK = (0x16, 0x16, 0x16)
PAPER = (0xF4, 0xF4, 0xF2)
SIGNAL = (0xFF, 0xFA, 0x00)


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


def in_poly(x, y, pts):
    inside = False
    n = len(pts)
    for i in range(n):
        x1, y1 = pts[i]
        x2, y2 = pts[(i + 1) % n]
        if (y1 > y) != (y2 > y):
            xi = x1 + (y - y1) * (x2 - x1) / (y2 - y1)
            if x < xi:
                inside = not inside
    return inside


def sd_seg(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    wx, wy = px - ax, py - ay
    t = (wx * vx + wy * vy) / (vx * vx + vy * vy)
    t = max(0.0, min(1.0, t))
    return math.hypot(px - (ax + t * vx), py - (ay + t * vy))


def app_icon(x, y):
    # 右下切角的黄块
    block = [(0.20, 0.20), (0.80, 0.20), (0.80, 0.645), (0.645, 0.80), (0.20, 0.80)]
    if in_poly(x, y, block):
        d = min(sd_seg(x, y, 0.335, 0.515, 0.455, 0.635),
                sd_seg(x, y, 0.455, 0.635, 0.685, 0.355))
        if d < 0.052:
            return INK + (255,)
        return SIGNAL + (255,)
    return INK + (255,)


def stat_icon(x, y):
    d = min(sd_seg(x, y, 0.16, 0.53, 0.40, 0.77),
            sd_seg(x, y, 0.40, 0.77, 0.85, 0.29))
    if d < 0.085:
        return (255, 255, 255, 255)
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
                row.append((int(acc[0] / n / f), int(acc[1] / n / f),
                            int(acc[2] / n / f), int(round(a))))
        rows.append(row)
    png(path, size, size, rows)
    print("  ", os.path.relpath(path, ROOT), size)


def main():
    for d, size in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        render(os.path.join(ROOT, "res", "mipmap-" + d, "ic_launcher.png"), size, app_icon)
    for d, size in (("xhdpi", 48), ("xxhdpi", 72), ("xxxhdpi", 96)):
        render(os.path.join(ROOT, "res", "drawable-" + d, "ic_stat.png"), size, stat_icon, ss=3)


main()
