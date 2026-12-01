/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

public class LightningSlider extends View {

    public interface OnChangeListener {
        void onChange(float fraction, boolean fromUser, boolean finished);
    }

    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final RectF mRect = new RectF();
    private final float mDensity;
    private Drawable mIcon;
    private float mFraction;
    private OnChangeListener mListener;

    public LightningSlider(Context context) {
        super(context);
        mDensity = context.getResources().getDisplayMetrics().density;
        setMinimumHeight(Math.round(44 * mDensity));
        setFocusable(true);
        setClickable(true);
    }

    public void setColors(int track, int fill) {
        mTrackPaint.setColor(track);
        mFillPaint.setColor(fill);
        invalidate();
    }

    public void setIcon(Drawable icon) {
        mIcon = icon;
        invalidate();
    }

    public void setFraction(float fraction) {
        mFraction = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    public float getFraction() {
        return mFraction;
    }

    public void setOnChangeListener(OnChangeListener listener) {
        mListener = listener;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec),
                Math.round(44 * mDensity));
    }

    private float knobX() {
        final float min = 44 * mDensity;
        return Math.max(min, getWidth() * mFraction) + 4 * mDensity;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float top = 4 * mDensity;
        final float bottom = getHeight() - 4 * mDensity;
        final float big = 14 * mDensity;
        final float small = 6 * mDensity;
        mRect.set(0, top, getWidth(), bottom);
        canvas.drawRoundRect(mRect, big, big, mTrackPaint);
        final float fill = Math.min(getWidth(), Math.max(44 * mDensity, getWidth() * mFraction));
        mPath.reset();
        mRect.set(0, top, fill, bottom);
        mPath.addRoundRect(mRect, new float[] {big, big, small, small, small, small, big, big},
                Path.Direction.CW);
        canvas.drawPath(mPath, mFillPaint);
        if (mIcon != null) {
            final int size = Math.round(20 * mDensity);
            final int left = Math.round(10 * mDensity);
            final int y = Math.round((getHeight() - size) / 2f);
            mIcon.setBounds(left, y, left + size, y + size);
            mIcon.draw(canvas);
        }
        final float knob = Math.min(getWidth() - 2 * mDensity, knobX());
        mRect.set(knob - 2 * mDensity, 0, knob + 2 * mDensity, getHeight());
        canvas.drawRoundRect(mRect, 2 * mDensity, 2 * mDensity, mFillPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled() || getWidth() == 0) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                update(event.getX(), false);
                return true;
            case MotionEvent.ACTION_MOVE:
                update(event.getX(), false);
                return true;
            case MotionEvent.ACTION_UP:
                update(event.getX(), true);
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (mListener != null) {
                    mListener.onChange(mFraction, true, true);
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void update(float x, boolean finished) {
        setFraction(x / getWidth());
        if (mListener != null) {
            mListener.onChange(mFraction, true, finished);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0f, 100f, mFraction * 100f));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override
    public boolean performAccessibilityAction(int action, android.os.Bundle arguments) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            final float step = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    ? 0.05f : -0.05f;
            setFraction(mFraction + step);
            if (mListener != null) {
                mListener.onChange(mFraction, true, true);
            }
            return true;
        }
        return super.performAccessibilityAction(action, arguments);
    }
}
