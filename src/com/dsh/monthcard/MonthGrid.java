package com.dsh.monthcard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/**
 * 一个月的打卡格子，整块自绘。
 * 一格一天：实心 = 全做完，半墨 = 漏了一部分，空心 = 全漏，带黄条 = 今天。
 */
public class MonthGrid extends View {

    public static final int NONE = 0, FULL = 1, PARTIAL = 2, MISS = 3;

    private final Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private final float gap;
    private final float cut;
    private final float barH;

    private int daysInMonth;
    private int offset;
    private int todayIndex = -1;
    private int maxDay;
    private int[] kind = new int[32];
    private int cellW;
    private int cellH;
    private int rowGap;

    public interface OnDayClick {
        void onDayClick(int dayNum);
    }

    private OnDayClick listener;

    public MonthGrid(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        gap = 4 * d;
        cut = 4 * d;
        barH = 3 * d;
        rowGap = Math.round(4 * d);
        numPaint.setTextAlign(Paint.Align.CENTER);
        numPaint.setTypeface(Ef.field());
        fillPaint.setStyle(Paint.Style.FILL);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Math.max(1f, d));
        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(Ef.signal);
    }

    public void setMonth(int daysInMonth, int offset, int todayIndex, int maxDay, int[] kindByDay) {
        this.maxDay = maxDay;
        this.daysInMonth = daysInMonth;
        this.offset = offset;
        this.todayIndex = todayIndex;
        this.kind = kindByDay;
        requestLayout();
        invalidate();
    }

    public void setOnDayClick(OnDayClick l) {
        listener = l;
    }

    private int rows() {
        return (offset + daysInMonth + 6) / 7;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        cellW = (w - Math.round(gap) * 6) / 7;
        cellH = cellW;
        int h = rows() * (cellH + rowGap);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        numPaint.setTextSize(Math.max(11f, cellW * 0.42f));
        for (int i = 0; i < daysInMonth; i++) {
            int pos = offset + i;
            int r = pos / 7, c = pos % 7;
            float x = c * (cellW + gap);
            float y = r * (cellH + rowGap);
            drawCell(canvas, x, y, i + 1, kind[i + 1]);
        }
    }

    private void drawCell(Canvas canvas, float x, float y, int dayNum, int k) {
        boolean filled = k == FULL || k == PARTIAL;
        if (k != NONE) {
            path.reset();
            float c = cut;
            path.moveTo(x, y);
            path.lineTo(x + cellW, y);
            path.lineTo(x + cellW, y + cellH - c);
            path.lineTo(x + cellW - c, y + cellH);
            path.lineTo(x, y + cellH);
            path.close();
            fillPaint.setColor(k == FULL ? Ef.ink : k == PARTIAL ? mix(Ef.ink, Ef.paper, 0.45f) : Ef.paper);
            canvas.drawPath(path, fillPaint);
            if (k == MISS) canvas.drawPath(path, linePaint);
        }

        numPaint.setColor(filled ? Ef.paper : Ef.ink2);
        float cy = y + cellH / 2f - (numPaint.descent() + numPaint.ascent()) / 2f;
        canvas.drawText(String.valueOf(dayNum), x + cellW / 2f, cy, numPaint);

        if (dayNum == todayIndex) {
            canvas.drawRect(x, y + cellH + rowGap * 0.3f, x + cellW,
                    y + cellH + rowGap * 0.3f + barH, barPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_DOWN) return false;
        int c = (int) (e.getX() / (cellW + gap));
        int r = (int) (e.getY() / (cellH + rowGap));
        if (c < 0 || c > 6) return false;
        int pos = r * 7 + c;
        int dayNum = pos - offset + 1;
        if (dayNum < 1 || dayNum > daysInMonth) return false;
        if (dayNum > maxDay) return false;   // 未来的日子不能点
        if (listener != null) listener.onDayClick(dayNum);
        return true;
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
