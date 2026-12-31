/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.R;

import java.util.List;

final class LightningTransitHome implements LightningStageLayout {

    private static final int[] TITLES = {R.string.lt_shelf_connect, R.string.lt_stage_style,
            R.string.lt_folder_phone, R.string.lt_stage_safety};
    private static final int[] ICONS = {R.drawable.ic_lt_wifi, R.drawable.ic_lt_palette,
            R.drawable.ic_lt_smartphone, R.drawable.ic_lt_shield};
    private static final int[] LINES = {R.color.lt_network_accent, R.color.lt_thunder_accent,
            R.color.lt_battery_accent, R.color.lt_security_accent};

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        s.header(page);
        for (int group = 0; group < TITLES.length; group++) {
            final List<Preference> items = s.group(group);
            if (!items.isEmpty()) {
                page.addView(line(s, group, items), s.full(12));
            }
        }
    }

    private View line(LightningHomeStage s, int group, List<Preference> items) {
        final int color = s.color(LINES[group]);
        final int on = s.color(R.color.lt_thunder_on_accent);
        final LinearLayout card = s.column();
        card.setPadding(s.dp(14), s.dp(16), s.dp(14), s.dp(10));
        card.setBackground(s.shape(s.color(R.color.lt_surface), 36));

        final LinearLayout badge = s.line();
        badge.setMinimumHeight(s.dp(32));
        badge.setPadding(s.dp(10), 0, s.dp(14), 0);
        badge.setBackground(s.shape(color, 16));
        badge.addView(s.image(ICONS[group], on), LightningHomeStage.size(s.dp(18), s.dp(18)));
        final TextView name = s.text(s.str(R.string.lt_stage_line, s.str(TITLES[group])), 13,
                800, on);
        name.setAllCaps(true);
        name.setPadding(s.dp(6), 0, 0, 0);
        name.setAccessibilityHeading(true);
        badge.addView(name);
        card.addView(badge, LightningHomeStage.size(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        final FrameLayout route = new FrameLayout(s.getContext());
        final View track = new View(s.getContext());
        final GradientDrawable rail = new GradientDrawable();
        rail.setColor(color);
        rail.setCornerRadius(s.dp(4));
        track.setBackground(rail);
        final FrameLayout.LayoutParams under = new FrameLayout.LayoutParams(s.dp(8),
                FrameLayout.LayoutParams.MATCH_PARENT, Gravity.START);
        under.setMargins(0, s.dp(28), 0, s.dp(28));
        under.setMarginStart(s.dp(19));
        route.addView(track, under);
        final LinearLayout stations = s.column();
        for (Preference preference : items) {
            stations.addView(station(s, preference, color), s.full(0));
        }
        route.addView(stations);
        card.addView(route, s.full(8));
        return card;
    }

    private View station(LightningHomeStage s, Preference preference, int color) {
        final LinearLayout row = s.line();
        row.setMinimumHeight(s.dp(58));
        final FrameLayout stop = new FrameLayout(s.getContext());
        if (LightningHomeStage.THUNDERBOLT.equals(preference.getKey())) {
            stop.addView(s.badge(preference, 46),
                    new FrameLayout.LayoutParams(s.dp(46), s.dp(46), Gravity.CENTER));
        } else {
            final GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(s.color(R.color.lt_surface));
            ring.setStroke(s.dp(6), color);
            final View dot = new View(s.getContext());
            dot.setBackground(ring);
            stop.addView(dot,
                    new FrameLayout.LayoutParams(s.dp(28), s.dp(28), Gravity.CENTER));
        }
        row.addView(stop, LightningHomeStage.size(s.dp(46), s.dp(46)));
        row.addView(s.texts(preference.getTitle(), s.summary(preference),
                s.color(R.color.lt_on_surface), s.color(R.color.lt_on_surface_variant)),
                s.weighted(14));
        row.addView(s.glyph(preference, s.color(s.entry(preference).tone.accent)),
                LightningHomeStage.size(s.dp(24), s.dp(24)));
        s.link(row, preference);
        return row;
    }
}
