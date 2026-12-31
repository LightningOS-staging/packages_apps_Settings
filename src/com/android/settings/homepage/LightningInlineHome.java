/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;

import java.util.List;

final class LightningInlineHome implements LightningStageLayout {

    private LightningHomeControls mControls;

    @Override
    public void build(LightningHomeStage s) {
        if (mControls == null) {
            mControls = new LightningHomeControls(s.getContext());
        }
        final LinearLayout page = s.page();
        s.header(page);
        s.banner(page);

        Preference preference = s.find(LightningHomeStage.NETWORK);
        if (preference != null) {
            final LinearLayout card = card(s, page, preference, null);
            pills(s, card, preference, mControls.wifi(), mControls.mobileData(),
                    mControls.hotspot());
        }
        preference = s.find(LightningHomeStage.DEVICES);
        if (preference != null) {
            card(s, page, preference, toggle(s, preference, mControls.bluetooth()));
        }
        preference = s.find(LightningHomeStage.DISPLAY);
        if (preference != null) {
            final LinearLayout card = card(s, page, preference, null);
            slider(s, card, preference, mControls.brightness());
            pills(s, card, preference, mControls.darkTheme(), mControls.nightLight());
        }
        preference = s.find(LightningHomeStage.SOUND);
        if (preference != null) {
            slider(s, card(s, page, preference, null), preference, mControls.mediaVolume());
        }
        preference = s.find(LightningHomeStage.BATTERY);
        if (preference != null) {
            pills(s, card(s, page, preference, null), preference, mControls.batterySaver(),
                    mControls.chargingControl());
        }
        preference = s.find(LightningHomeStage.NOTIFICATIONS);
        if (preference != null) {
            card(s, page, preference, null);
        }
        preference = s.find(LightningHomeStage.LOCATION);
        if (preference != null) {
            card(s, page, preference, toggle(s, preference, mControls.location()));
        }
        final List<Preference> rest = LightningHomeStage.without(
                s.ordered(LightningHomeStage.WALLPAPER, LightningHomeStage.APPS,
                        LightningHomeStage.MODES, LightningHomeStage.STORAGE,
                        LightningHomeStage.SYSTEM, LightningHomeStage.ABOUT),
                LightningHomeStage.THUNDERBOLT, LightningHomeStage.NETWORK,
                LightningHomeStage.DEVICES, LightningHomeStage.DISPLAY,
                LightningHomeStage.SOUND, LightningHomeStage.BATTERY,
                LightningHomeStage.NOTIFICATIONS, LightningHomeStage.LOCATION);
        s.rows(page, rest, s.str(R.string.lt_stage_everything_else));
    }

    private LinearLayout card(LightningHomeStage s, LinearLayout page, Preference preference,
            View side) {
        final LinearLayout card = s.column();
        card.setPadding(s.dp(14), s.dp(12), s.dp(14), s.dp(12));
        card.setBackground(s.shape(s.color(R.color.lt_surface), 30));
        final LinearLayout top = s.line();
        final LinearLayout head = s.line();
        head.setMinimumHeight(s.dp(48));
        head.addView(s.badge(preference, 44));
        head.addView(s.texts(preference.getTitle(), s.summary(preference),
                s.color(R.color.lt_on_surface), s.color(R.color.lt_on_surface_variant)),
                s.weighted(12));
        s.link(head, preference);
        top.addView(head, s.weighted(0));
        if (side != null) {
            top.addView(side);
        }
        card.addView(top);
        page.addView(card, s.full(12));
        return card;
    }

    private View toggle(LightningHomeStage s, Preference preference,
            LightningHomeControls.Toggle control) {
        if (control == null) {
            return null;
        }
        final Switch view = new Switch(s.getContext());
        view.setChecked(control.on);
        view.setContentDescription(s.str(control.title));
        view.setMinimumHeight(s.dp(48));
        view.setOnCheckedChangeListener((button, checked) -> {
            if (!control.set(checked)) {
                button.post(s::scheduleRebuild);
                s.open(preference);
            }
        });
        return view;
    }

    private void slider(LightningHomeStage s, LinearLayout card, Preference preference,
            LightningHomeControls.Slider control) {
        if (control == null) {
            return;
        }
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final SeekBar bar = new SeekBar(s.getContext());
        bar.setMin(control.min);
        bar.setMax(control.max);
        bar.setProgress(control.value);
        bar.setEnabled(control.enabled);
        bar.setProgressTintList(ColorStateList.valueOf(s.color(tone.accent)));
        bar.setThumbTintList(ColorStateList.valueOf(s.color(tone.accent)));
        bar.setTag(R.id.lightning_slider_accent, s.color(tone.accent));
        bar.setContentDescription(s.str(control.title));
        bar.setMinimumHeight(s.dp(48));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    control.set(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        card.addView(bar, s.full(8));
    }

    private void pills(LightningHomeStage s, LinearLayout card, Preference preference,
            LightningHomeControls.Toggle... controls) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final LinearLayout row = new LinearLayout(s.getContext());
        for (LightningHomeControls.Toggle control : controls) {
            if (control == null) {
                continue;
            }
            final int tint = s.color(control.on ? tone.onAccent : R.color.lt_on_surface);
            final LinearLayout pill = s.line();
            pill.setGravity(Gravity.CENTER);
            pill.setMinimumHeight(s.dp(48));
            pill.setPadding(s.dp(8), 0, s.dp(8), 0);
            pill.setBackground(s.pressable(s.shape(
                    s.color(control.on ? tone.accent : R.color.lt_container_high),
                    control.on ? 14 : 22)));
            pill.addView(s.image(control.icon, tint),
                    LightningHomeStage.size(s.dp(19), s.dp(19)));
            final android.widget.TextView label = s.single(s.str(control.title), 13, 700, tint);
            label.setPadding(s.dp(6), 0, 0, 0);
            pill.addView(label);
            pill.setSelected(control.on);
            s.tap(pill, () -> {
                if (control.set(!control.on)) {
                    s.scheduleRebuild();
                } else {
                    s.open(preference);
                }
            });
            row.addView(pill, s.weighted(row.getChildCount() == 0 ? 0 : 6));
        }
        if (row.getChildCount() > 0) {
            card.addView(row, s.full(10));
        }
    }
}
