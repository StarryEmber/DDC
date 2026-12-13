#!/usr/bin/env python3
"""从 Saira 可变字体切出两个静态实例（标签用 600/125%，字段用 400/112%），
并裁掉中文用不到的字形，塞进 assets/fonts/。

Saira 是 SIL OFL 1.1 授权，许可证一起放进 assets/fonts/。
"""
import os
import shutil

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

SKILL = "/root/.dsh/skills/endfield-ui/templates/flutter/fonts"
SRC = os.path.join(SKILL, "Saira.ttf")
LICENSE = os.path.join(SKILL, "Saira-OFL.txt")

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "assets", "fonts")

CHARS = (
    "".join(chr(c) for c in range(0x20, 0x7F))
    + "·│—–…′″°%‰×÷±"
)

TARGETS = [
    ("saira-label.ttf", {"wght": 600, "wdth": 125}),
    ("saira-field.ttf", {"wght": 400, "wdth": 112}),
]


def build(name, axes):
    f = TTFont(SRC)
    inst = instantiateVariableFont(f, axes, inplace=False)
    opts = subset.Options()
    opts.layout_features = ["kern", "liga", "tnum", "lnum"]
    opts.name_IDs = ["*"]
    opts.notdef_outline = True
    opts.drop_tables += ["DSIG"]
    sub = subset.Subsetter(options=opts)
    sub.populate(text=CHARS)
    sub.subset(inst)
    path = os.path.join(OUT, name)
    inst.save(path)
    print("  %-18s %6.1f KB" % (name, os.path.getsize(path) / 1024))


def main():
    os.makedirs(OUT, exist_ok=True)
    print("生成静态字体：")
    for name, axes in TARGETS:
        build(name, axes)
    shutil.copyfile(LICENSE, os.path.join(OUT, "Saira-OFL.txt"))
    print("  Saira-OFL.txt 已随附")


main()
