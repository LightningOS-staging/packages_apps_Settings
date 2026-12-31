/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.widget.LightningPalette;
import com.android.settings.R;

import java.util.List;

final class LightningSitemapHome implements LightningStageLayout {

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        s.header(page);
        s.banner(page);
        final LinearLayout columns = new LinearLayout(s.getContext());
        columns.setBaselineAligned(false);
        final LinearLayout[] column = {s.column(), s.column()};
        final int[] height = {0, 0};
        for (Preference preference
                : LightningHomeStage.without(s.all(), LightningHomeStage.THUNDERBOLT)) {
            final List<LightningHomeShortcuts.Shortcut> shortcuts =
                    LightningHomeShortcuts.of(s.key(preference), 4);
            final int side = height[0] <= height[1] ? 0 : 1;
            column[side].addView(card(s, preference, shortcuts), s.full(8));
            height[side] += 90 + 40 * shortcuts.size();
        }
        columns.addView(column[0], s.weighted(0));
        columns.addView(column[1], s.weighted(8));
        page.addView(columns, s.full(4));
    }

    private View card(LightningHomeStage s, Preference preference,
            List<LightningHomeShortcuts.Shortcut> shortcuts) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final LinearLayout card = s.column();
        card.setPadding(s.dp(6), s.dp(6), s.dp(6), s.dp(6));
        card.setBackground(s.shape(s.color(R.color.lt_surface), 28));
        final LinearLayout head = s.column();
        head.setPadding(s.dp(12), s.dp(12), s.dp(12), s.dp(12));
        head.setBackground(s.pressable(s.shape(s.color(tone.container), 22)));
        head.addView(s.glyph(preference, s.color(tone.accent)),
                LightningHomeStage.size(s.dp(26), s.dp(26)));
        head.addView(s.text(s.shortTitle(preference), 16, 750, s.color(tone.onContainer)),
                s.full(6));
        head.setContentDescription(preference.getTitle());
        s.link(head, preference);
        card.addView(head);
        for (LightningHomeShortcuts.Shortcut shortcut : shortcuts) {
            final TextView link = s.text(s.str(shortcut.title), 13, 600,
                    s.color(R.color.lt_on_surface));
            link.setGravity(Gravity.CENTER_VERTICAL);
            link.setMinHeight(s.dp(40));
            link.setPadding(s.dp(10), s.dp(8), s.dp(10), s.dp(8));
            link.setBackground(s.pressable(s.shape(0, 14)));
            s.tap(link, () -> s.open(preference, shortcut.action));
            card.addView(link, s.full(0));
        }
        return card;
    }
}
