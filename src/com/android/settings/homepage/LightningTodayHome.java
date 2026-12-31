/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Intent;
import android.os.BatteryManager;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;
import com.android.settingslib.fuelgauge.BatteryStatus;
import com.android.settingslib.utils.StringUtil;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

final class LightningTodayHome implements LightningStageLayout {

    private static final int[] TITLES = {R.string.lt_shelf_connect, R.string.lt_stage_style,
            R.string.lt_folder_phone, R.string.lt_stage_safety};

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        s.header(page, s.str(R.string.lt_stage_today), s.str(R.string.lt_home_title));
        final Preference system = s.find(LightningHomeStage.SYSTEM);
        if (system != null) {
            final String version = SystemProperties.get("ro.lightning.version.base", "");
            note(s, page, system, s.str(R.string.system_update_settings_list_item_title),
                    TextUtils.isEmpty(version) ? s.str(R.string.lt_home_kicker)
                            : s.str(R.string.lt_card_about_chip, version),
                    s.str(R.string.lt_stage_check_updates),
                    "android.settings.SYSTEM_UPDATE_SETTINGS");
        }
        final Preference battery = s.find(LightningHomeStage.BATTERY);
        if (battery != null) {
            note(s, page, battery, s.str(R.string.lt_stage_percent, s.batteryPercent()),
                    batteryDetail(s), s.str(R.string.lt_stage_battery_details),
                    "android.intent.action.POWER_USAGE_SUMMARY");
        }
        recent(s, page);
        s.banner(page);
        for (int group = 0; group < TITLES.length; group++) {
            final List<Preference> items = LightningHomeStage.without(s.group(group),
                    LightningHomeStage.THUNDERBOLT);
            if (items.isEmpty()) {
                continue;
            }
            page.addView(s.label(s.str(TITLES[group])), s.full(12));
            final ChipGroup chips = new ChipGroup(s.getContext());
            chips.setChipSpacing(s.dp(6));
            for (Preference preference : items) {
                chips.addView(chip(s, preference));
            }
            page.addView(chips, s.full(6));
        }
    }

    private CharSequence batteryDetail(LightningHomeStage s) {
        final Intent intent = s.batteryIntent();
        if (intent == null || !BatteryStatus.isPluggedIn(intent)) {
            return s.str(R.string.lt_card_battery_on_battery);
        }
        if (BatteryStatus.isCharged(intent)) {
            return s.str(R.string.lt_card_battery_charged);
        }
        final long remaining = s.getContext().getSystemService(BatteryManager.class)
                .computeChargeTimeRemaining();
        return remaining > 0 ? s.str(R.string.lt_stage_full_in,
                StringUtil.formatElapsedTime(
                        s.getContext(), remaining, false, false))
                : s.str(R.string.lt_card_battery_charging);
    }

    private void note(LightningHomeStage s, LinearLayout page, Preference preference,
            CharSequence title, CharSequence detail, CharSequence action, String intent) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final int on = s.color(tone.onContainer);
        final LinearLayout card = s.column();
        card.setPadding(s.dp(16), s.dp(16), s.dp(16), s.dp(16));
        card.setBackground(s.shape(s.color(tone.container), 32));
        final LinearLayout head = s.line();
        head.addView(s.badge(preference, 48));
        head.addView(s.texts(title, detail, on, on), s.weighted(14));
        card.addView(head);
        final View button = s.button(action, s.color(tone.accent), s.color(tone.onAccent), 24);
        s.tap(button, () -> s.open(preference, intent));
        final LinearLayout.LayoutParams params = LightningHomeStage.size(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = s.dp(12);
        params.setMarginStart(s.dp(62));
        card.addView(button, params);
        page.addView(card, s.full(12));
    }

    private void recent(LightningHomeStage s, LinearLayout page) {
        final List<String> keys = new ArrayList<>(s.recentKeys());
        for (String key : new String[] {LightningHomeStage.DISPLAY, LightningHomeStage.NETWORK,
                LightningHomeStage.SOUND, LightningHomeStage.WALLPAPER}) {
            if (keys.size() < 4 && !keys.contains(key)) {
                keys.add(key);
            }
        }
        final LinearLayout strip = new LinearLayout(s.getContext());
        strip.setPadding(s.dp(16), 0, s.dp(16), 0);
        for (String key : keys) {
            final Preference preference = s.find(key);
            if (preference != null) {
                final LinearLayout.LayoutParams params = LightningHomeStage.size(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMarginEnd(s.dp(6));
                strip.addView(chip(s, preference), params);
            }
        }
        if (strip.getChildCount() == 0) {
            return;
        }
        page.addView(s.label(s.str(R.string.lt_stage_recent)), s.full(12));
        final HorizontalScrollView scroller = new HorizontalScrollView(s.getContext());
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.addView(strip);
        s.keep(scroller, "recent");
        final LinearLayout.LayoutParams params = s.full(6);
        params.leftMargin = -s.dp(16);
        params.rightMargin = -s.dp(16);
        page.addView(scroller, params);
    }

    private View chip(LightningHomeStage s, Preference preference) {
        final LightningPalette.Entry entry = s.entry(preference);
        final View chip = s.chip(s.shortTitle(preference), entry.icon,
                s.color(entry.tone.container), s.color(entry.tone.onContainer), 14);
        s.link(chip, preference);
        return chip;
    }
}
