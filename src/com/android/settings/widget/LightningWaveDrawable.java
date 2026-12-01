/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

public class LightningWaveDrawable extends Drawable {

    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final float mStroke;
    private final float mHalfWave;
    private float mFraction;

    public LightningWaveDrawable(float strokeWidth, float halfWave, int trackColor,
            int fillColor) {
        mStroke = strokeWidth;
        mHalfWave = halfWave;
        setupPaint(mTrackPaint, trackColor);
        setupPaint(mFillPaint, fillColor);
    }

    private void setupPaint(Paint paint, int color) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(mStroke);
        paint.setColor(color);
    }

    public void setFraction(float fraction) {
        final float clamped = Math.max(0f, Math.min(1f, fraction));
        if (clamped != mFraction) {
            mFraction = clamped;
            invalidateSelf();
        }
    }

    public void setColors(int trackColor, int fillColor) {
        mTrackPaint.setColor(trackColor);
        mFillPaint.setColor(fillColor);
        invalidateSelf();
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        mPath.reset();
        final float start = bounds.left + mStroke / 2f;
        final float end = bounds.right - mStroke / 2f;
        final float mid = bounds.exactCenterY();
        final float amplitude = Math.max(0f, bounds.height() / 2f - mStroke / 2f);
        mPath.moveTo(start, mid);
        float x = start;
        boolean up = true;
        while (x + mHalfWave <= end) {
            mPath.quadTo(x + mHalfWave / 2f, up ? mid - amplitude * 2f : mid + amplitude * 2f,
                    x + mHalfWave, mid);
            x += mHalfWave;
            up = !up;
        }
        if (x < end) {
            mPath.lineTo(end, mid);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        final Rect bounds = getBounds();
        canvas.drawPath(mPath, mTrackPaint);
        if (mFraction <= 0f) {
            return;
        }
        final int save = canvas.save();
        final float width = bounds.width() - mStroke;
        canvas.clipRect(bounds.left, bounds.top - mStroke,
                bounds.left + mStroke + width * mFraction, bounds.bottom + mStroke);
        canvas.drawPath(mPath, mFillPaint);
        canvas.restoreToCount(save);
    }

    @Override
    public void setAlpha(int alpha) {
        mTrackPaint.setAlpha(alpha);
        mFillPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        mTrackPaint.setColorFilter(colorFilter);
        mFillPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
