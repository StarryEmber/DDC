#!/usr/bin/env python3
"""按 App 里实际的 dp/sp 尺寸画一张界面示意图（真机安装前的预览）"""
import os

from PIL import Image, ImageDraw, ImageFont

S = 2  # 1dp = 2px
W = 720

BG = (0x0F, 0x11, 0x15)
CARD = (0x1A, 0x1D, 0x25)
TEXT = (0xF2, 0xF5, 0xFA)
SUB = (0x8A, 0x93, 0xA6)
ACCENT = (0x4C, 0x8D, 0xFF)
GOOD = (0x2F, 0xBF, 0x8F)
BAD = (0xE0, 0x61, 0x6F)
WARN = (0xFF, 0x9F, 0x43)
HINT = (0x5E, 0x66, 0x75)
STROKE = (0x2B, 0x30, 0x3A)

REG = "/system/fonts/NotoSansCJK-Regular.ttc"
BOLD = "/system/fonts/NotoSansCJK-Bold.ttc"
if not os.path.exists(BOLD):
    BOLD = REG


def font(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size, index=0)


def wrap(draw, text, fnt, max_w):
    lines, cur = [], ""
    for ch in text:
        trial = cur + ch
        if cur and draw.textlength(trial, font=fnt) > max_w:
            lines.append(cur)
            cur = ch
        else:
            cur = trial
    if cur:
        lines.append(cur)
    return lines


img = Image.new("RGB", (W, 1180), BG)
d = ImageDraw.Draw(img)

pad = 18 * S
f_title = font(50, True)
f_date = font(24)
f_sum = font(30)
f_name = font(32, True)
f_sub = font(24)
f_pill = font(24, True)
f_add = font(32, True)
f_small = font(26)
f_hint = font(22)

d.text((pad, 52), "月卡签到", font=f_title, fill=TEXT, anchor="lt")
d.text((W - pad, 60), "12月14日 周日", font=f_date, fill=SUB, anchor="rt")
d.text((pad, 138), "今天还差 4 项 · 共 4 个游戏", font=f_sum, fill=SUB, anchor="lt")

# 名字, 副标题, 副标题色, 点色, 月卡状态(None/True/False), 任务状态
games = [
    ("明日方舟", "剩 21 天 · 连续 6 天", SUB, ACCENT, True, None),
    ("碧蓝航线", "剩 3 天 · 连续 12 天 · 任务 5 天 · 漏 1", WARN, GOOD, False, False),
    ("少女前线2：追放", "任务 2 天", SUB, WARN, None, False),
    ("云·终末地", "月卡到期 · 连续 0 天 · 任务 9 天", BAD, BAD, False, True),
]

PW, PH, PGAP = 88, 60, 8
y = 200
for name, sub, subc, color, card, task in games:
    pills = []
    if card is not None:
        pills.append(("已领", True) if card else ("月卡", False))
    if task is not None:
        pills.append(("已做", True) if task else ("任务", False))

    pills_w = len(pills) * PW + (len(pills) - 1) * PGAP
    tx = pad + 28 + 18 + 24
    max_text = W - pad - 24 - pills_w - 12 - tx
    lines = wrap(d, sub, f_sub, max_text)
    h = 26 * 2 + 43 + 3 + 34 * len(lines)

    d.rounded_rectangle((pad, y, W - pad, y + h), radius=32, fill=CARD)
    cy = y + 26 + 16
    d.ellipse((pad + 28, cy - 9, pad + 28 + 18, cy + 9), fill=color)
    d.text((tx, y + 60), name, font=f_name, fill=TEXT, anchor="ls")
    for i, line in enumerate(lines):
        d.text((tx, y + 98 + 34 * i), line, font=f_sub, fill=subc, anchor="ls")

    py = y + (h - PH) // 2
    for k, (label, done) in enumerate(pills):
        px = W - pad - 24 - pills_w + k * (PW + PGAP)
        if done:
            d.rounded_rectangle((px, py, px + PW, py + PH), radius=30, fill=GOOD)
            fill = (0x06, 0x20, 0x1A)
        else:
            d.rounded_rectangle((px, py, px + PW, py + PH), radius=30,
                                outline=ACCENT, width=2)
            fill = ACCENT
        d.text((px + PW // 2, py + PH // 2), label, font=f_pill, fill=fill, anchor="mm")

    y += h + 18

# 添加按钮
y += 12
d.rounded_rectangle((pad, y, W - pad, y + 92), radius=28, fill=ACCENT)
d.text((W // 2, y + 46), "＋  添加游戏", font=f_add, fill=(255, 255, 255), anchor="mm")
y += 92 + 28

# 两个设置按钮
bw2 = (W - pad * 2 - 20) // 2
for k, label in enumerate(("每日提醒  21:00", "试一下通知")):
    x = pad + k * (bw2 + 20)
    d.rounded_rectangle((x, y, x + bw2, y + 74), radius=24, outline=STROKE, width=2)
    d.text((x + bw2 // 2, y + 37), label, font=f_small, fill=SUB, anchor="mm")
y += 74 + 44

d.text((W // 2, y), "点圆形按钮打卡 · 长按卡片可编辑或删除", font=f_hint, fill=HINT, anchor="mt")

img = img.crop((0, 0, W, y + 40))
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "mock.png")
img.save(out)
print("生成", out, img.size)
