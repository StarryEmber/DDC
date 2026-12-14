package com.dsh.monthcard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.widget.Scroller;

/**
 * 滚轮选择器：中间一行大字、上下渐隐，松手自动吸到最近一格。
 */
public class WheelPicker extends View {

    public interface OnValue {

    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Scroller scroller;
    private final VelocityTracker tracker = VelocityTracker.obtain();

    private final int min, max;
    private final float itemH;
    private final float centerSize;
    private int value;
    private float scroll;
    private int lastY;
    private boolean dragging;
    private int lastValue;

    public WheelPicker(Context c, int min, int max, int value) {
        super(c);
        float d = c.getResources().getDisplayMetrics().density;
        this.min = min;
        this.max = max;
        this.value = value;
        this.itemH = 44 * d;
        this.centerSize = 30 * d;
        this.scroll = (value - min) * itemH;
        this.lastValue = value;
        scroller = new Scroller(c);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Ef.label());
        setClickable(true);
    }

    public int getValue() {
        return value;
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(itemH * 5));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int cx = getWidth() / 2;
        float cy = getHeight() / 2f;
        int count = max - min + 1;
        for (int i = 0; i < count; i++) {
            float dy = i * itemH - scroll;
            float dist = Math.abs(dy) / itemH;
            if (dist > 2.6f) continue;
            float scale = Math.max(0.55f, 1f - dist * 0.2f);
            float alpha = Math.max(0.08f, 1f - dist * 0.42f);
            paint.setTextSize(centerSize * scale);
            int c = Ef.ink;
            paint.setColor((c & 0x00FFFFFF) | (((int) (255 * alpha)) << 24));
            float baseline = cy + dy - (paint.descent() + paint.ascent()) / 2f;
            if (max <= 9) {
                canvas.drawText(String.valueOf(min + i), cx, baseline, paint);
            } else {
                canvas.drawText(String.format("%02d", min + i), cx, baseline, paint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                scroller.forceFinished(true);
                dragging = true;
                lastY = (int) e.getY();
                if (tracker == null) return true;
                tracker.clear();
                tracker.addMovement(e);
                return true;

            case MotionEvent.ACTION_MOVE: {
                if (!dragging) return true;
                int y = (int) e.getY();
                scroll -= (y - lastY);
                lastY = y;
                clampScroll();
                updateValue();
                invalidate();
                tracker.addMovement(e);
                return true;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                dragging = false;
                tracker.addMovement(e);
                tracker.computeCurrentVelocity(1000);
                int vy = (int) tracker.getYVelocity();
                if (Math.abs(vy) > 200) {
                    scroller.fling(0, (int) scroll, 0, -vy, 0, 0,
                            0, Math.round((max - min) * itemH));
                    invalidate();
                } else {
                    snapToNearest();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scroll = scroller.getCurrY();
            clampScroll();
            updateValue();
            invalidate();
            if (scroller.isFinished()) snapToNearest();
        }
    }

    private void clampScroll() {
        float maxScroll = (max - min) * itemH;
        if (scroll < 0) scroll = 0;
        if (scroll > maxScroll) scroll = maxScroll;
    }

    private void updateValue() {
        int v = Math.round(scroll / itemH) + min;
        if (v < min) v = min;
        if (v > max) v = max;
        if (v != value) {
            value = v;
        }
    }

    private void snapToNearest() {
        int target = Math.round(scroll / itemH) * Math.round(itemH);
        final int from = (int) scroll;
        final int to = target;
        if (Math.abs(to - from) < 2) {
            scroll = to;
            updateValue();
            invalidate();
            return;
        }
        final long t0 = System.currentTimeMillis();
        final long dur = 160;
        post(new Runnable() {
            public void run() {
                float t = (System.currentTimeMillis() - t0) / (float) dur;
                if (t >= 1f) {
                    scroll = to;
                    updateValue();
                    invalidate();
                    return;
                }
                float eased = 1f - (1f - t) * (1f - t);
                scroll = from + (to - from) * eased;
                updateValue();
                invalidate();
                post(this);
            }
        });
    }
}
