/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.R;

import java.util.List;

final class LightningDockHome implements LightningStageLayout {

    private static final int[] TITLES = {R.string.lt_shelf_connect, R.string.lt_stage_style,
            R.string.lt_folder_phone, R.string.lt_stage_safety};
    private static final int[] ICONS = {R.drawable.ic_lt_wifi, R.drawable.ic_lt_palette,
            R.drawable.ic_lt_smartphone, R.drawable.ic_lt_shield};

    private int mTab = LightningHomeStage.STYLE;
    private int mShown = -1;

    @Override
    public void build(LightningHomeStage s) {
        if (s.group(mTab).isEmpty()) {
            for (int i = 0; i < TITLES.length; i++) {
                if (!s.group(i).isEmpty()) {
                    mTab = i;
                    break;
                }
            }
        }
        final LinearLayout page = s.page();
        page.addView(s.title(s.str(TITLES[mTab]), s.str(R.string.lt_home_title)), s.full(0));
        page.addView(s.account(), s.full(12));
        List<Preference> items = s.group(mTab);
        if (mTab == LightningHomeStage.STYLE) {
            s.banner(page);
            items = LightningHomeStage.without(items, LightningHomeStage.THUNDERBOLT);
        }
        s.rows(page, items, null);

        final LinearLayout foot = s.column();
        foot.setPadding(s.dp(16), s.dp(8), s.dp(16), s.dp(8));
        foot.addView(s.search(), s.full(0));
        final LinearLayout bar = s.line();
        bar.setPadding(s.dp(6), s.dp(6), s.dp(6), s.dp(6));
        bar.setBackground(s.shape(s.color(R.color.lt_container_high), 34));
        for (int i = 0; i < TITLES.length; i++) {
            if (s.group(i).isEmpty()) {
                continue;
            }
            final int tab = i;
            final boolean on = i == mTab;
            final int tint = s.color(on ? R.color.lt_thunder_on_accent : R.color.lt_on_surface);
            final LinearLayout item = s.column();
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(s.dp(56));
            item.setSelected(on);
            item.setTag(tab);
            item.addView(s.image(ICONS[i], tint), LightningHomeStage.size(s.dp(24), s.dp(24)));
            final TextView label = s.single(s.str(TITLES[i]), 12, 750, tint);
            label.setGravity(Gravity.CENTER);
            item.addView(label);
            s.tap(item, () -> {
                mTab = tab;
                s.scheduleRebuild();
            });
            SlidingPill.squashOnPress(item, () -> bar.getBackground().invalidateSelf());
            bar.addView(item, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
        final SlidingPill pill = new SlidingPill(bar.getBackground(),
                s.shape(s.color(R.color.lt_thunder_accent), 28));
        bar.setBackground(pill);
        final int tab = mTab;
        final int from = mShown;
        mShown = tab;
        bar.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b,
                    int ol, int ot, int or, int ob) {
                bar.removeOnLayoutChangeListener(this);
                final View item = bar.findViewWithTag(tab);
                final View previous = bar.findViewWithTag(from);
                pill.snapTo(previous != null ? previous : item);
                pill.slideTo(item);
                if (from != -1 && from != tab) {
                    SlidingPill.slideIn(page, tab > from);
                    final ViewGroup selected = (ViewGroup) item;
                    SlidingPill.pop(selected.getChildAt(0), selected.getChildAt(1));
                }
            }
        });
        foot.addView(bar, s.full(8));
        s.foot(foot, LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
