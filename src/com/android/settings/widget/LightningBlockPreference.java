/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class LightningBlockPreference extends Preference {

    private final LightningPages.Page mPage;
    private final String mBlock;

    public LightningBlockPreference(Context context, LightningPages.Page page, String block) {
        super(context);
        mPage = page;
        mBlock = block;
        setLayoutResource(R.layout.lt_page_block);
        setSelectable(false);
        setPersistent(false);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.setDividerAllowedAbove(false);
        holder.setDividerAllowedBelow(false);
        final View blocks = holder.findViewById(R.id.lt_page_blocks);
        if (blocks instanceof ViewGroup && getPreferenceManager() != null
                && getPreferenceManager().getPreferenceScreen() != null) {
            new LightningPageBlocks(getContext(), mPage,
                    getPreferenceManager().getPreferenceScreen(), (ViewGroup) blocks)
                    .buildSingle(mBlock);
        }
    }
}
