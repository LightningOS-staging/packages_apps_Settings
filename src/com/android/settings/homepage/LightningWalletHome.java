/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.view.View;
import android.widget.LinearLayout;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

final class LightningWalletHome implements LightningStageLayout {

    private String mOpen = LightningHomeStage.THUNDERBOLT;

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        s.header(page);
        final List<Preference> items = s.ordered(LightningHomeStage.NETWORK,
                LightningHomeStage.THUNDERBOLT, LightningHomeStage.WALLPAPER,
                LightningHomeStage.DISPLAY, LightningHomeStage.SOUND,
                LightningHomeStage.NOTIFICATIONS, LightningHomeStage.MODES,
                LightningHomeStage.APPS, LightningHomeStage.BATTERY,
                LightningHomeStage.STORAGE, LightningHomeStage.SAFETY_CENTER,
                LightningHomeStage.SECURITY, LightningHomeStage.PRIVACY,
                LightningHomeStage.LOCATION, LightningHomeStage.EMERGENCY,
                LightningHomeStage.ACCESSIBILITY, LightningHomeStage.SYSTEM,
                LightningHomeStage.ABOUT, LightningHomeStage.DEVICES);
        for (int i = 0; i < items.size(); i++) {
            add(s, page, items.get(i), i == 0 ? 12 : -18);
        }
    }

    private void add(LightningHomeStage s, LinearLayout page, Preference preference,
            int margin) {
        final String key = s.key(preference);
        final boolean open = key.equals(mOpen);
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final int on = s.color(tone.onContainer);
        final LinearLayout card = s.column();
        card.setPadding(s.dp(16), 0, s.dp(16), s.dp(18));
        card.setBackground(s.shape(s.color(tone.container), 28));
        card.setElevation(s.dp(2));

        final LinearLayout head = s.line();
        head.setMinimumHeight(s.dp(68));
        head.addView(s.glyph(preference, s.color(tone.accent)),
                LightningHomeStage.size(s.dp(26), s.dp(26)));
        head.addView(s.text(preference.getTitle(), 16, 750, on), s.weighted(12));
        final View arrow = s.image(R.drawable.ic_lt_chevron_right, on);
        arrow.setRotation(open ? -90 : 90);
        head.addView(arrow, LightningHomeStage.size(s.dp(22), s.dp(22)));
        s.tap(head, () -> {
            mOpen = open ? "" : key;
            s.scheduleRebuild();
        });
        head.setStateDescription(s.str(open
                ? R.string.lt_stage_expanded : R.string.lt_stage_collapsed));
        card.addView(head);

        if (open) {
            final CharSequence summary = s.summary(preference);
            if (summary != null) {
                card.addView(s.text(summary, 14, 600, on), s.full(0));
            }
            final ChipGroup chips = new ChipGroup(s.getContext());
            chips.setChipSpacing(s.dp(6));
            for (LightningHomeShortcuts.Shortcut shortcut : LightningHomeShortcuts.of(key, 4)) {
                final View chip = s.chip(s.str(shortcut.title), 0,
                        s.color(R.color.lt_surface), s.color(R.color.lt_on_surface), 12);
                s.tap(chip, () -> s.open(preference, shortcut.action));
                chips.addView(chip);
            }
            final View button = s.chip(s.str(R.string.lt_stage_open), 0, s.color(tone.accent),
                    s.color(tone.onAccent), 19);
            s.link(button, preference);
            chips.addView(button);
            final LinearLayout.LayoutParams params = s.full(12);
            params.bottomMargin = s.dp(10);
            card.addView(chips, params);
        }
        page.addView(card, s.full(margin));
    }
}
