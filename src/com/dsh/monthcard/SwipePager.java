package com.dsh.monthcard;

import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;

/**
 * 左右滑翻页：拖的时候两页跟着手指走，松手按方向收尾。
 * 只认横向手势，竖向留给里面的 ScrollView。
 */
public class SwipePager extends FrameLayout {

    public interface OnPage {
        /** 目标页马上要露出来了，先把内容准备好 */
        void prepare(int page);

        void changed(int page);
    }

    private final int slop;
    private final int minFling;
    private final Interpolator settleEase;
    private final VelocityTracker tracker = VelocityTracker.obtain();

    private float downX, downY;
    private boolean dragging;
    private int dir;
    private int current;
    private OnPage listener;

    public SwipePager(Context c) {
        super(c);
        ViewConfiguration vc = ViewConfiguration.get(c);
        slop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity();
        settleEase = new DecelerateInterpolator(1.6f);
    }

    public void setOnPage(OnPage l) {
        listener = l;
    }

    public int getCurrent() {
        return current;
    }

    public void setCurrent(int page) {
        current = page;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            v.animate().cancel();
            v.setTranslationX(0f);
            v.setVisibility(i == page ? VISIBLE : GONE);
        }
    }

    /** 点标签栏时用：带着滑动动画换页 */
    public void animateTo(int page) {
        if (page == current || page < 0 || page >= getChildCount()) return;
        prepare(page);
        int d = page > current ? 1 : -1;
        View from = getChildAt(current);
        View to = getChildAt(page);
        to.setVisibility(VISIBLE);
        to.setTranslationX(d * getWidth());
        slide(from, -d * getWidth(), 260);
        slide(to, 0f, 260);
        postDelayed(new Runnable() {
            int target = page;
            View f = from;
            View t = to;

            public void run() {
                finish(target, f, t);
            }
        }, 260);
    }

    private void prepare(int page) {
        if (listener != null) listener.prepare(page);
    }

    private void slide(View v, float to, long dur) {
        v.animate().translationX(to).setDuration(dur).setInterpolator(settleEase).start();
    }

    private void finish(int page, View from, View to) {
        if (from != null) {
            from.animate().cancel();
            from.setVisibility(GONE);
            from.setTranslationX(0f);
        }
        if (to != null) {
            to.animate().cancel();
            to.setTranslationX(0f);
        }
        current = page;
        if (listener != null) listener.changed(page);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                dragging = false;
                tracker.clear();
                tracker.addMovement(e);
                return false;

            case MotionEvent.ACTION_MOVE: {
                tracker.addMovement(e);
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                    int d = dx < 0 ? 1 : -1;
                    int target = current + d;
                    if (target < 0 || target >= getChildCount()) return false;
                    prepare(target);
                    dir = d;
                    dragging = true;
                    View to = getChildAt(target);
                    to.animate().cancel();
                    to.setVisibility(VISIBLE);
                    to.setTranslationX(d * getWidth());
                    getChildAt(current).animate().cancel();
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        tracker.addMovement(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE: {
                if (!dragging) return false;
                float dx = e.getX() - downX;
                float limit = getWidth() * 0.9f;
                if (dx > limit) dx = limit;
                if (dx < -limit) dx = -limit;
                getChildAt(current).setTranslationX(dx);
                getChildAt(current + dir).setTranslationX(dx + dir * getWidth());
                return true;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (!dragging) return false;
                dragging = false;
                tracker.computeCurrentVelocity(1000);
                float vx = tracker.getXVelocity();
                float dx = e.getX() - downX;
                boolean go = Math.abs(dx) > getWidth() * 0.22f
                        || (dir > 0 ? -vx : vx) > minFling;

                View from = getChildAt(current);
                View to = getChildAt(current + dir);
                int target = current + dir;

                if (go) {
                    slide(from, -dir * getWidth(), 240);
                    slide(to, 0f, 240);
                    final View f = from, t = to;
                    final int page = target;
                    postDelayed(new Runnable() {
                        public void run() {
                            finish(page, f, t);
                        }
                    }, 240);
                } else {
                    slide(from, 0f, 200);
                    slide(to, dir * getWidth(), 200);
                    final View t = to;
                    postDelayed(new Runnable() {
                        public void run() {
                            t.animate().cancel();
                            t.setVisibility(GONE);
                            t.setTranslationX(0f);
                        }
                    }, 200);
                }
                return true;
            }
        }
        return dragging;
    }
}
