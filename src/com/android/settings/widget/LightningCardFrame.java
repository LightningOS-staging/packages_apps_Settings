/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.FrameLayout;

public class LightningCardFrame extends FrameLayout {

    private boolean mInflated;
    private boolean mApplying;

    public LightningCardFrame(Context context) {
        super(context);
    }

    public LightningCardFrame(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public LightningCardFrame(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mInflated = true;
    }

    public void setFramePadding(int start, int top, int end, int bottom) {
        mApplying = true;
        super.setPaddingRelative(start, top, end, bottom);
        mApplying = false;
    }

    @Override
    public void setPadding(int left, int top, int right, int bottom) {
        if (mInflated && !mApplying) {
            return;
        }
        super.setPadding(left, top, right, bottom);
    }

    @Override
    public void setPaddingRelative(int start, int top, int end, int bottom) {
        if (mInflated && !mApplying) {
            return;
        }
        super.setPaddingRelative(start, top, end, bottom);
    }

    @Override
    public void setBackground(Drawable background) {
    }

    @Override
    public void setBackgroundDrawable(Drawable background) {
    }

    @Override
    public void setBackgroundResource(int resid) {
    }
}
