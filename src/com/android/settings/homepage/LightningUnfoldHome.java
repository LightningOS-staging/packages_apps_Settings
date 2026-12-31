/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.widget.LinearLayout;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

final class LightningUnfoldHome implements LightningStageLayout {

    private static final int[] TITLES = {R.string.lt_shelf_connect, R.string.lt_stage_style,
            R.string.lt_folder_phone, R.string.lt_stage_safety};

    private String mOpen = LightningHomeStage.NETWORK;

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        s.header(page);
        for (int group = 0; group < TITLES.length; group++) {
            final List<Preference> items = s.group(group);
            if (items.isEmpty()) {
                continue;
            }
            page.addView(s.label(s.str(TITLES[group])), s.full(12));
            for (int i = 0; i < items.size(); i++) {
                final float top = i == 0 ? 28 : 8;
                final float bottom = i == items.size() - 1 ? 28 : 8;
                add(s, page, items.get(i), top, bottom, i == 0 ? 6 : 3);
            }
        }
    }

    private void add(LightningHomeStage s, LinearLayout page, Preference preference,
            float top, float bottom, int margin) {
        final String key = s.key(preference);
        final boolean open = key.equals(mOpen);
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final int on = s.color(open ? tone.onContainer : R.color.lt_on_surface);
        final int variant = open ? on : s.color(R.color.lt_on_surface_variant);
        final LinearLayout card = s.column();
        card.setBackground(open ? s.shape(s.color(tone.container), 28)
                : s.shape(s.color(R.color.lt_surface), top, top, bottom, bottom));

        final LinearLayout head = s.line();
        head.setMinimumHeight(s.dp(68));
        head.setPadding(s.dp(14), s.dp(12), s.dp(14), s.dp(12));
        head.addView(s.badge(preference, 42));
        head.addView(s.texts(preference.getTitle(), s.summary(preference), on, variant),
                s.weighted(14));
        final android.view.View arrow = s.image(R.drawable.ic_lt_chevron_right, variant);
        arrow.setRotation(open ? -90 : 90);
        head.addView(arrow, LightningHomeStage.size(s.dp(24), s.dp(24)));
        s.tap(head, () -> {
            mOpen = open ? "" : key;
            s.scheduleRebuild();
        });
        head.setStateDescription(s.str(open
                ? R.string.lt_stage_expanded : R.string.lt_stage_collapsed));
        card.addView(head);

        if (open) {
            final ChipGroup chips = new ChipGroup(s.getContext());
            chips.setChipSpacing(s.dp(6));
            chips.setPadding(s.dp(14), 0, s.dp(14), s.dp(14));
            for (LightningHomeShortcuts.Shortcut shortcut : LightningHomeShortcuts.of(key, 5)) {
                final android.view.View chip = s.chip(s.str(shortcut.title), shortcut.icon,
                        s.color(R.color.lt_surface), s.color(R.color.lt_on_surface), 14);
                s.tap(chip, () -> s.open(preference, shortcut.action));
                chips.addView(chip);
            }
            final android.view.View all = s.chip(s.str(R.string.lt_stage_open_all),
                    R.drawable.ic_lt_arrow_forward, s.color(tone.accent),
                    s.color(tone.onAccent), 20);
            s.link(all, preference);
            chips.addView(all);
            card.addView(chips);
        }
        page.addView(card, s.full(open ? margin + 4 : margin));
    }
}
