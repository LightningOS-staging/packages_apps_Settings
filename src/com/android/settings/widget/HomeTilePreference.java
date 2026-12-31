/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;

import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class HomeTilePreference extends HomepagePreference {

    private CharSequence mLiveSummary;

    public HomeTilePreference(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        setLayoutResource(R.layout.lt_home_tile);
    }

    public HomeTilePreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setLayoutResource(R.layout.lt_home_tile);
    }

    public HomeTilePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.lt_home_tile);
    }

    public HomeTilePreference(Context context) {
        super(context);
        setLayoutResource(R.layout.lt_home_tile);
    }

    public void setLiveSummary(CharSequence summary) {
        if (!TextUtils.equals(mLiveSummary, summary)) {
            mLiveSummary = summary;
            notifyChanged();
        }
    }

    public CharSequence getLiveSummary() {
        return mLiveSummary;
    }

    @Override
    protected void bindLightningStyle(PreferenceViewHolder holder) {
        LightningHomeStyle.bindTile(this, holder, mLiveSummary);
    }
}
