package com.dsh.monthcard;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

/**
 * 终末地风味的主题：纸色 + 墨色 + 单一酸黄强调色。
 * 一切颜色只在这里定义一次。
 */
public final class Ef {

    public static boolean dark;
    public static int paper, panel, ink, ink2, rule, chip, signal, onSignal, trace, tagBg, tagFg, danger;

    /** 命令栏两套主题下都是深色 */
    public static final int COMMAND = 0xFF161616;
    public static final int COMMAND_TEXT = 0xFFEDEDED;
    public static final int COMMAND_DIM = 0xFFA3A3A3;
    public static final int TRI_A = 0xFFFF00F0;
    public static final int TRI_C = 0xFF00FFA2;

    /** 切角方向 */
    public static final int NONE = 0, BR = 1, TL = 2;

    private static Typeface labelFace, fieldFace;

    private Ef() {
    }

    public static boolean systemDark(Context c) {
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    public static void init(Context c) {
        init(c, systemDark(c));
    }

    public static void init(Context c, boolean forceDark) {
        dark = forceDark;
        if (dark) {
            paper = 0xFF191919;
            panel = 0xFF222222;
            ink = 0xFFEDEDED;
            ink2 = 0xFFA3A3A3;
            rule = 0xFF353535;
            chip = 0xFF2E2E2E;
            signal = 0xFFFFFA00;
            onSignal = 0xFF161616;
            trace = 0xFFFFFA00;
            tagBg = 0xFF3A3A3A;
            tagFg = 0xFFEDEDED;
            danger = 0xFFFF8A7A;
        } else {
            paper = 0xFFF4F4F2;
            panel = 0xFFFFFFFF;
            ink = 0xFF161616;
            ink2 = 0xFF5C5C5C;
            rule = 0xFFD9D9D6;
            chip = 0xFFE4E4E0;
            signal = 0xFFFFFA00;
            onSignal = 0xFF161616;
            trace = 0xFF161616;
            tagBg = 0xFF161616;
            tagFg = 0xFFFFFFFF;
            danger = 0xFFB3261E;
        }
        labelFace = load(c, "fonts/saira-label.ttf", Typeface.DEFAULT_BOLD);
        fieldFace = load(c, "fonts/saira-field.ttf", Typeface.MONOSPACE);
    }

    private static Typeface load(Context c, String path, Typeface fallback) {
        try {
            return Typeface.createFromAsset(c.getAssets(), path);
        } catch (Throwable t) {
            return fallback;
        }
    }

    /** 宽体拉丁：标签、眉标、字标、按钮 */
    public static Typeface label() {
        return labelFace == null ? Typeface.DEFAULT_BOLD : labelFace;
    }

    /** 宽体等宽数字：编号、日期、计数 */
    public static Typeface field() {
        return fieldFace == null ? Typeface.MONOSPACE : fieldFace;
    }

    /** 切角块。切掉一个角 = 可以按。 */
    public static class Cut extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float cut;
        private final int corner;
        private final int stroke;

        public Cut(int fillColor, int strokeColor, float cutPx, int corner, int strokePx) {
            this.cut = cutPx;
            this.corner = corner;
            this.stroke = strokePx;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(fillColor);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(strokePx);
            line.setColor(strokeColor);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float i = stroke / 2f;
            float l = b.left + i, t = b.top + i, r = b.right - i, bo = b.bottom - i;
            float c = Math.min(cut, Math.min(r - l, bo - t) / 2f);

            path.reset();
            if (corner == BR) {
                path.moveTo(l, t);
                path.lineTo(r, t);
                path.lineTo(r, bo - c);
                path.lineTo(r - c, bo);
                path.lineTo(l, bo);
            } else if (corner == TL) {
                path.moveTo(l, t + c);
                path.lineTo(l + c, t);
                path.lineTo(r, t);
                path.lineTo(r, bo);
                path.lineTo(l, bo);
            } else {
                path.moveTo(l, t);
                path.lineTo(r, t);
                path.lineTo(r, bo);
                path.lineTo(l, bo);
            }
            path.close();
            canvas.drawPath(path, fill);
            if (stroke > 0) canvas.drawPath(path, line);
        }

        @Override
        public void setAlpha(int alpha) {
            fill.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            fill.setColorFilter(cf);
            line.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** 看板：板色底 + 1px 细线 + 顶边 5dp 墨色页签 + 右下切角 */
    public static class Board extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tab = new Paint();
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float cut;

        public Board(float cutPx, float tabPx) {
            cut = cutPx;
            fill.setColor(panel);
            tab.setColor(ink);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(1f);
            line.setColor(rule);
            this.tabH = tabPx;
        }

        private final float tabH;

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float l = b.left + 0.5f, t = b.top + 0.5f, r = b.right - 0.5f, bo = b.bottom - 0.5f;
            path.reset();
            path.moveTo(l, t);
            path.lineTo(r, t);
            path.lineTo(r, bo - cut);
            path.lineTo(r - cut, bo);
            path.lineTo(l, bo);
            path.close();
            canvas.drawPath(path, fill);
            canvas.drawRect(l, t, r, t + tabH, tab);
            canvas.drawPath(path, line);
        }

        @Override
        public void setAlpha(int alpha) {
            fill.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            fill.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** 45° 斜线纹：空状态、不可用 */
    public static class Hatch extends Drawable {
        private final Paint back = new Paint();
        private final Paint lines = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float step;

        public Hatch(int backColor, int lineColor, float stepPx, float strokePx) {
            back.setColor(backColor);
            lines.setColor(lineColor);
            lines.setStrokeWidth(strokePx);
            step = stepPx;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            canvas.drawRect(b, back);
            canvas.save();
            canvas.clipRect(b);
            int h = b.height();
            for (float x = b.left - h; x < b.right; x += step) {
                canvas.drawLine(x, b.bottom, x + h, b.top, lines);
            }
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            lines.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
