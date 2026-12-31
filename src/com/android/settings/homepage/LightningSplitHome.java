/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;

import java.util.List;

final class LightningSplitHome implements LightningStageLayout {

    private String mSelected = LightningHomeStage.NETWORK;

    @Override
    public void build(LightningHomeStage s) {
        final List<Preference> items = s.all();
        Preference current = s.find(mSelected);
        if (current == null) {
            current = items.get(0);
            mSelected = s.key(current);
        }
        final LinearLayout page = s.fixed();
        final LinearLayout top = s.line();
        final View avatar = s.avatar(52);
        avatar.setContentDescription(s.str(R.string.lt_stage_account_summary));
        s.tap(avatar, s::openAccount);
        top.addView(avatar);
        top.addView(s.search(), s.weighted(10));
        page.addView(top, s.full(0));

        final LinearLayout panes = new LinearLayout(s.getContext());
        final LinearLayout rail = s.column();
        rail.setPadding(0, s.dp(8), 0, s.dp(8));
        for (Preference preference : items) {
            rail.addView(railItem(s, preference, preference == current), s.full(0));
        }
        final ScrollView left = scroller(s, rail);
        left.setBackground(s.shape(s.color(R.color.lt_surface), 38));
        left.setClipToOutline(true);
        s.keep(left, "rail");
        panes.addView(left, LightningHomeStage.size(s.dp(76),
                LinearLayout.LayoutParams.MATCH_PARENT));

        final ScrollView right = scroller(s, detail(s, current));
        s.keep(right, "detail:" + mSelected);
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        params.setMarginStart(s.dp(10));
        panes.addView(right, params);

        final LinearLayout.LayoutParams body = s.isShort()
                ? LightningHomeStage.size(LinearLayout.LayoutParams.MATCH_PARENT, s.dp(420))
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        body.topMargin = s.dp(12);
        page.addView(panes, body);
    }

    private ScrollView scroller(LightningHomeStage s, View content) {
        final ScrollView scroller = new ScrollView(s.getContext());
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setNestedScrollingEnabled(true);
        scroller.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        return scroller;
    }

    private View railItem(LightningHomeStage s, Preference preference, boolean on) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final LinearLayout item = s.column();
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(s.dp(2), s.dp(6), s.dp(2), s.dp(6));
        final FrameLayout pill = new FrameLayout(s.getContext());
        if (on) {
            pill.setBackground(s.shape(s.color(tone.accent), 17));
        }
        pill.addView(s.glyph(preference, s.color(on ? tone.onAccent : tone.accent)),
                new FrameLayout.LayoutParams(s.dp(22), s.dp(22), Gravity.CENTER));
        item.addView(pill, LightningHomeStage.size(s.dp(52), s.dp(34)));
        final TextView name = s.single(s.shortTitle(preference), 10, 700,
                s.color(R.color.lt_on_surface));
        name.setGravity(Gravity.CENTER);
        item.addView(name, s.full(2));
        item.setContentDescription(preference.getTitle());
        item.setSelected(on);
        s.tap(item, () -> {
            mSelected = s.key(preference);
            s.scheduleRebuild();
        });
        return item;
    }

    private View detail(LightningHomeStage s, Preference preference) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final int on = s.color(tone.onContainer);
        final LinearLayout column = s.column();
        final LinearLayout head = s.column();
        head.setPadding(s.dp(18), s.dp(18), s.dp(18), s.dp(18));
        head.setBackground(s.shape(s.color(tone.container), 32, 32, 8, 8));
        head.addView(s.badge(preference, 56));
        head.addView(s.text(preference.getTitle(), 25, 750, on), s.full(10));
        final CharSequence summary = s.summary(preference);
        if (summary != null) {
            head.addView(s.text(summary, 13, 550, on));
        }
        column.addView(head, s.full(0));
        for (LightningHomeShortcuts.Shortcut shortcut
                : LightningHomeShortcuts.of(mSelected, 8)) {
            final View row = s.shortcut(preference, shortcut, 8);
            row.setMinimumHeight(s.dp(56));
            column.addView(row, s.full(3));
        }
        final View button = s.button(
                s.str(R.string.lt_stage_all_of, s.shortTitle(preference)),
                s.color(tone.accent), s.color(tone.onAccent), 8);
        button.setBackground(s.pressable(s.shape(s.color(tone.accent), 8, 8, 26, 26)));
        s.link(button, preference);
        column.addView(button, s.full(3));
        return column;
    }
}
