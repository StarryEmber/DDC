package com.dsh.monthcard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** 拖动排序的把手：三条短线 */
public class Grip extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public Grip(Context c) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        paint.setColor(Ef.ink2);
        paint.setAlpha(150);
        paint.setStrokeWidth(Math.max(1.5f, 1.5f * d));
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float x0 = w * 0.22f;
        float x1 = w * 0.78f;
        float[] ys = {h * 0.34f, h * 0.5f, h * 0.66f};
        for (float y : ys) {
            canvas.drawLine(x0, y, x1, y, paint);
        }
    }
}
