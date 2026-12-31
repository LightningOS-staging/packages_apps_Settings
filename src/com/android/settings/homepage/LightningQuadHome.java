/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;

import java.util.List;

final class LightningQuadHome implements LightningStageLayout {

    private static final int[] TITLES = {R.string.lt_shelf_connect, R.string.lt_stage_style,
            R.string.lt_folder_phone, R.string.lt_stage_safety};

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        page.setPadding(s.dp(16), s.dp(18), s.dp(16), s.dp(12));
        s.header(page);

        final LinearLayout grid = s.column();
        final LinearLayout top = new LinearLayout(s.getContext());
        final LinearLayout bottom = new LinearLayout(s.getContext());
        top.setBaselineAligned(false);
        bottom.setBaselineAligned(false);
        add(s, top, LightningHomeStage.STYLE, R.color.lt_wallpaper,
                R.color.lt_wallpaper_on, true, new float[] {36, 12, 12, 12});
        add(s, top, LightningHomeStage.CONNECT, R.color.lt_network, R.color.lt_network_on,
                true, new float[] {12, 36, 12, 12});
        add(s, bottom, LightningHomeStage.PHONE, R.color.lt_battery, R.color.lt_battery_on,
                false, new float[] {12, 12, 12, 36});
        add(s, bottom, LightningHomeStage.SAFETY, R.color.lt_security,
                R.color.lt_security_on, false, new float[] {12, 12, 36, 12});
        grid.addView(top, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        final LinearLayout.LayoutParams lower = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.12f);
        lower.topMargin = s.dp(6);
        grid.addView(bottom, lower);

        final FrameLayout frame = new FrameLayout(s.getContext());
        frame.addView(grid, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        final Preference thunderbolt = s.find(LightningHomeStage.THUNDERBOLT);
        if (thunderbolt != null) {
            final FrameLayout button = new FrameLayout(s.getContext());
            button.setBackground(s.pressable(s.shape(s.color(R.color.lt_surface), 36)));
            button.addView(s.badge(thunderbolt, 62),
                    new FrameLayout.LayoutParams(s.dp(62), s.dp(62), Gravity.CENTER));
            button.setElevation(s.dp(4));
            button.setContentDescription(thunderbolt.getTitle());
            s.link(button, thunderbolt);
            frame.addView(button, new FrameLayout.LayoutParams(s.dp(72), s.dp(72),
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL));
            frame.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) ->
                    button.setTranslationY(top.getBottom() + s.dp(3) - s.dp(36)));
        }
        frame.setMinimumHeight(s.dp(500));
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.topMargin = s.dp(12);
        page.addView(frame, params);
    }

    private void add(LightningHomeStage s, LinearLayout row, int group, int fill, int on,
            boolean upper, float[] radii) {
        final LinearLayout quad = s.column();
        quad.setPadding(s.dp(8), s.dp(upper ? 12 : 34), s.dp(8), s.dp(upper ? 34 : 12));
        quad.setBackground(s.shape(s.color(fill), radii[0], radii[1], radii[2], radii[3]));
        final TextView heading = s.text(s.str(TITLES[group]), 19, 800, s.color(on));
        heading.setPadding(s.dp(6), 0, s.dp(6), s.dp(4));
        heading.setAccessibilityHeading(true);
        quad.addView(heading);
        final List<Preference> items = LightningHomeStage.without(s.group(group),
                LightningHomeStage.THUNDERBOLT);
        for (Preference preference : items) {
            quad.addView(item(s, preference, s.color(on)), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        params.setMarginStart(row.getChildCount() == 0 ? 0 : s.dp(6));
        row.addView(quad, params);
    }

    private View item(LightningHomeStage s, Preference preference, int on) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final LinearLayout item = s.line();
        item.setMinimumHeight(s.dp(44));
        item.setPadding(s.dp(4), 0, s.dp(4), 0);
        item.setBackground(s.pressable(s.shape(0, 14)));
        final FrameLayout icon = new FrameLayout(s.getContext());
        icon.setBackground(s.shape(s.color(tone.accent), 11));
        icon.addView(s.glyph(preference, s.color(tone.onAccent)),
                new FrameLayout.LayoutParams(s.dp(18), s.dp(18), Gravity.CENTER));
        item.addView(icon, LightningHomeStage.size(s.dp(30), s.dp(30)));
        item.addView(s.single(s.shortTitle(preference), 13, 700, on), s.weighted(8));
        item.setContentDescription(preference.getTitle());
        s.link(item, preference);
        return item;
    }
}
