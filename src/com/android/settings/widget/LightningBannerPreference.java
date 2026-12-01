/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class LightningBannerPreference extends Preference {

    public LightningBannerPreference(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        setLayoutResource(R.layout.lt_home_banner);
    }

    public LightningBannerPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setLayoutResource(R.layout.lt_home_banner);
    }

    public LightningBannerPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.lt_home_banner);
    }

    public LightningBannerPreference(Context context) {
        super(context);
        setLayoutResource(R.layout.lt_home_banner);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.setDividerAllowedAbove(false);
        holder.setDividerAllowedBelow(false);
        final View card = holder.findViewById(R.id.lt_card);
        if (card != null) {
            final Context context = getContext();
            final float radius = LightningHomeStyle.dp(context, 32);
            card.setBackground(LightningHomeStyle.card(context,
                    context.getColor(R.color.lt_thunder_accent),
                    LightningPalette.radii(radius, radius, radius, radius)));
        }
    }
}
