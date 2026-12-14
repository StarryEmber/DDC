package com.dsh.monthcard;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/**
 * 左右滑翻页：只偷横向手势，竖向留给里面的 ScrollView。
 */
public class SwipePager extends FrameLayout {

    public interface OnSwipe {
        /** dir = 1 往左滑（下一页），-1 往右滑（上一页） */
        void onSwipe(int dir);
    }

    private final int slop;
    private float downX, downY, lastX;
    private boolean stealing;
    private OnSwipe listener;

    public SwipePager(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    public void setOnSwipe(OnSwipe l) {
        listener = l;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getX();
                downY = e.getY();
                stealing = false;
                return false;

            case MotionEvent.ACTION_MOVE: {
                float dx = Math.abs(e.getX() - downX);
                float dy = Math.abs(e.getY() - downY);
                if (dx > slop && dx > dy * 1.4f) {
                    stealing = true;
                    lastX = e.getX();
                    return true;
                }
                return false;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                stealing = false;
                return false;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                lastX = e.getX();
                return true;

            case MotionEvent.ACTION_UP: {
                float total = e.getX() - downX;
                float min = Math.max(getWidth() * 0.18f, slop * 4);
                if (Math.abs(total) > min && listener != null) {
                    listener.onSwipe(total < 0 ? 1 : -1);
                }
                stealing = false;
                return true;
            }

            case MotionEvent.ACTION_CANCEL:
                stealing = false;
                return true;
        }
        return stealing;
    }
}
