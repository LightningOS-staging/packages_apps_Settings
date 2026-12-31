/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Intent;
import android.os.BatteryManager;
import android.os.Environment;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;
import android.text.format.Formatter;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;
import com.android.settingslib.display.BrightnessUtils;

import java.util.ArrayList;
import java.util.List;

final class LightningSheetHome implements LightningStageLayout {

    private static final int[] TITLES = {R.string.lt_shelf_connect, R.string.lt_stage_style,
            R.string.lt_folder_phone, R.string.lt_stage_safety};

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        page.setPadding(s.dp(16), s.dp(18), s.dp(16), 0);
        final Intent battery = s.batteryIntent();
        final boolean plugged = battery != null
                && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        page.addView(s.title(s.str(R.string.lt_stage_percent, s.batteryPercent()),
                s.str(plugged ? R.string.lt_card_battery_charging
                        : R.string.lt_card_battery_on_battery)), s.full(0));

        final LinearLayout cards = new LinearLayout(s.getContext());
        final Preference network = s.find(LightningHomeStage.NETWORK);
        if (network != null) {
            final CharSequence live = s.summary(network);
            quick(s, cards, network, TextUtils.isEmpty(live) ? s.shortTitle(network) : live,
                    s.str(R.string.lt_short_network));
        }
        final Preference storage = s.find(LightningHomeStage.STORAGE);
        if (storage != null) {
            quick(s, cards, storage, Formatter.formatShortFileSize(s.getContext(),
                    Environment.getDataDirectory().getUsableSpace()),
                    s.str(R.string.lt_stage_free));
        }
        final Preference display = s.find(LightningHomeStage.DISPLAY);
        if (display != null) {
            final LightningHomeControls.Slider level =
                    new LightningHomeControls(s.getContext()).brightness();
            quick(s, cards, display, level == null ? s.shortTitle(display)
                    : s.str(R.string.lt_stage_percent, Math.round(
                            level.value * 100f / BrightnessUtils.GAMMA_SPACE_MAX)),
                    s.str(R.string.lt_stage_brightness));
        }
        page.addView(cards, s.full(12));
        s.banner(page);

        final LinearLayout sheet = s.column();
        sheet.setPadding(s.dp(12), s.dp(10), s.dp(12), s.dp(32));
        sheet.setBackground(s.shape(s.color(R.color.lt_container), 40, 40, 0, 0));
        final View handle = new View(s.getContext());
        handle.setBackground(s.shape(s.color(R.color.lt_outline), 3));
        final LinearLayout.LayoutParams grip = LightningHomeStage.size(s.dp(44), s.dp(5));
        grip.gravity = Gravity.CENTER_HORIZONTAL;
        sheet.addView(handle, grip);
        sheet.addView(s.search(), s.full(10));
        sheet.addView(s.account(), s.full(10));
        for (int group = 0; group < TITLES.length; group++) {
            final List<Preference> items = LightningHomeStage.without(s.group(group),
                    LightningHomeStage.THUNDERBOLT);
            if (items.isEmpty()) {
                continue;
            }
            sheet.addView(s.label(s.str(TITLES[group])), s.full(10));
            for (int i = 0; i < items.size(); i += 2) {
                final LinearLayout row = new LinearLayout(s.getContext());
                row.setBaselineAligned(false);
                row.addView(cell(s, items.get(i)), new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1));
                if (i + 1 < items.size()) {
                    final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.MATCH_PARENT, 1);
                    params.setMarginStart(s.dp(4));
                    row.addView(cell(s, items.get(i + 1)), params);
                }
                sheet.addView(row, s.full(4));
            }
        }
        sheet.addView(new Space(s.getContext()), new LinearLayout.LayoutParams(0, 0, 1));
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.topMargin = s.dp(20);
        params.leftMargin = -s.dp(16);
        params.rightMargin = -s.dp(16);
        page.addView(sheet, params);
    }

    private void quick(LightningHomeStage s, LinearLayout cards, Preference preference,
            CharSequence value, CharSequence label) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final int on = s.color(tone.onContainer);
        final LinearLayout card = s.column();
        card.setMinimumHeight(s.dp(118));
        card.setPadding(s.dp(14), s.dp(14), s.dp(14), s.dp(14));
        card.setBackground(s.pressable(s.shape(s.color(tone.container), 30)));
        card.addView(s.glyph(preference, s.color(tone.accent)),
                LightningHomeStage.size(s.dp(26), s.dp(26)));
        card.addView(new Space(s.getContext()),
                new LinearLayout.LayoutParams(0, s.dp(12), 1));
        card.addView(s.single(value, 17, 760, on));
        final TextView small = s.single(label, 12, 600, on);
        card.addView(small);
        s.link(card, preference);
        cards.addView(card, s.weighted(cards.getChildCount() == 0 ? 0 : 8));
    }

    private View cell(LightningHomeStage s, Preference preference) {
        final LinearLayout cell = s.line();
        cell.setMinimumHeight(s.dp(60));
        cell.setPadding(s.dp(10), s.dp(8), s.dp(10), s.dp(8));
        cell.setBackground(s.pressable(s.shape(s.color(R.color.lt_surface), 20)));
        cell.addView(s.badge(preference, 38));
        cell.addView(s.text(s.shortTitle(preference), 13.5f, 700,
                s.color(R.color.lt_on_surface)), s.weighted(10));
        cell.setContentDescription(preference.getTitle());
        s.link(cell, preference);
        return cell;
    }
}
