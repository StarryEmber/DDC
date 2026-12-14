package com.dsh.monthcard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 半明半暗的小圆点：明暗切换按钮上的图形 */
public class ContrastDot extends View {

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final float strokeW;

    public ContrastDot(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        strokeW = Math.max(1.5f, 1.5f * d);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(strokeW);
        stroke.setColor(Ef.ink);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(Ef.ink);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) / 2f - strokeW;
        float cx = w / 2f;
        float cy = h / 2f;
        canvas.drawCircle(cx, cy, r, stroke);
        oval.set(cx - r, cy - r, cx + r, cy + r);
        canvas.drawArc(oval, -90, 180, true, fill);
    }
}
