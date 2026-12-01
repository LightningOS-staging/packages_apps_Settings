/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class LightningGroupCategory extends PreferenceCategory {

    public LightningGroupCategory(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    public LightningGroupCategory(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public LightningGroupCategory(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LightningGroupCategory(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayoutResource(TextUtils.isEmpty(getTitle())
                ? R.layout.lt_home_group_empty : R.layout.lt_home_group_label);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.setDividerAllowedAbove(false);
        holder.setDividerAllowedBelow(false);
        final View title = holder.findViewById(android.R.id.title);
        if (title != null) {
            title.setVisibility(View.VISIBLE);
        }
        final ViewGroup.LayoutParams params = holder.itemView.getLayoutParams();
        if (params != null && TextUtils.isEmpty(getTitle())) {
            params.height = 0;
            holder.itemView.setLayoutParams(params);
        }
    }
}
