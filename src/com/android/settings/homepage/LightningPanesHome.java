/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.lightning.panes.LightningPanesActivity;

import java.util.ArrayList;
import java.util.List;

final class LightningPanesHome implements LightningStageLayout {

    private static final class Row {
        final Preference preference;
        final int icon;
        final int color;
        final CharSequence title;
        final CharSequence summary;
        final Runnable action;

        Row(Preference preference, int icon, int color, CharSequence title,
                CharSequence summary, Runnable action) {
            this.preference = preference;
            this.icon = icon;
            this.color = color;
            this.title = title;
            this.summary = summary;
            this.action = action;
        }
    }

    private final List<String> mUsed = new ArrayList<>();

    @Override
    public void build(LightningHomeStage s) {
        mUsed.clear();
        s.setBackgroundColor(s.color(R.color.lightning_panes_bg));
        final LinearLayout page = s.page();
        page.setPadding(0, s.dp(54), 0, s.dp(30));

        final TextView title = text(s, s.str(R.string.lightning_panes_title), 34, 300,
                R.color.lightning_panes_fg);
        title.setGravity(Gravity.CENTER);
        title.setAccessibilityHeading(true);
        title.setPadding(s.dp(24), 0, s.dp(24), s.dp(22));
        page.addView(title, s.full(0));

        final FrameLayout bar = new FrameLayout(s.getContext());
        bar.setPadding(s.dp(24), 0, s.dp(24), s.dp(10));
        final View search = s.image(R.drawable.ic_lightning_panes_search,
                s.color(R.color.lightning_panes_fg));
        search.setContentDescription(s.str(R.string.lightning_panes_search));
        search.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        s.tap(search, () -> s.getContext().startActivity(
                new Intent(android.provider.Settings.ACTION_APP_SEARCH_SETTINGS)
                        .setPackage(s.str(R.string.config_settingsintelligence_package_name))));
        bar.addView(search, new FrameLayout.LayoutParams(s.dp(22), s.dp(22), Gravity.END));
        page.addView(bar, s.full(0));

        card(s, page,
                row(s, first(s, LightningHomeStage.ACCOUNTS, LightningHomeStage.ACCOUNTS_BACKUP),
                        R.drawable.ic_lightning_panes_person, 0xff5b8def,
                        R.string.lightning_panes_account, R.string.lightning_panes_account_sum));
        card(s, page,
                pane(s, LightningHomeStage.NETWORK, "conn", R.drawable.ic_lightning_panes_wifi,
                        0xff3d7bfd, R.string.lightning_panes_connections,
                        R.string.lightning_panes_connections_sum),
                row(s, s.find(LightningHomeStage.DEVICES), R.drawable.ic_lightning_panes_link,
                        0xff3d7bfd, R.string.lightning_panes_devices,
                        R.string.lightning_panes_devices_sum));
        card(s, page,
                row(s, s.find(LightningHomeStage.MODES), R.drawable.ic_lightning_panes_modes,
                        0xff7b5cff, R.string.lightning_panes_modes,
                        R.string.lightning_panes_modes_sum),
                pane(s, LightningHomeStage.SOUND, "sound", R.drawable.ic_lightning_panes_sound,
                        0xff8b5cf6, R.string.lightning_panes_sound,
                        R.string.lightning_panes_sound_sum),
                row(s, s.find(LightningHomeStage.NOTIFICATIONS),
                        R.drawable.ic_lightning_panes_bell, 0xfff26b4e,
                        R.string.lightning_panes_notifications,
                        R.string.lightning_panes_notifications_sum));
        card(s, page,
                pane(s, LightningHomeStage.DISPLAY, "disp", R.drawable.ic_lightning_panes_sun,
                        0xff3fae5a, R.string.lightning_panes_display,
                        R.string.lightning_panes_display_sum),
                row(s, s.find(LightningHomeStage.BATTERY), R.drawable.ic_lightning_panes_battery,
                        0xff2f9e8f, R.string.lightning_panes_battery,
                        R.string.lightning_panes_battery_sum));
        card(s, page,
                row(s, s.find(LightningHomeStage.WALLPAPER), R.drawable.ic_lightning_panes_image,
                        0xffd9568f, R.string.lightning_panes_wallpaper,
                        R.string.lightning_panes_wallpaper_sum),
                launcher(s));
        card(s, page,
                row(s, first(s, LightningHomeStage.SAFETY_CENTER, LightningHomeStage.SECURITY),
                        R.drawable.ic_lightning_panes_shield, 0xff3b7fd6,
                        R.string.lightning_panes_security, R.string.lightning_panes_security_sum),
                row(s, s.find(LightningHomeStage.LOCATION), R.drawable.ic_lightning_panes_pin,
                        0xff3fae5a, R.string.lightning_panes_location,
                        R.string.lightning_panes_location_sum),
                row(s, s.find(LightningHomeStage.EMERGENCY), R.drawable.ic_lightning_panes_heart,
                        0xffe5533d, R.string.lightning_panes_safety,
                        R.string.lightning_panes_safety_sum));
        card(s, page,
                row(s, s.find(LightningHomeStage.SYSTEM), R.drawable.ic_lightning_panes_gear,
                        0xff8a93a6, R.string.lightning_panes_general,
                        R.string.lightning_panes_general_sum),
                row(s, s.find(LightningHomeStage.ABOUT), R.drawable.ic_lightning_panes_info,
                        0xff8a93a6, R.string.lightning_panes_about,
                        R.string.lightning_panes_about_sum));

        final List<Row> rest = new ArrayList<>();
        for (Preference preference : s.all()) {
            if (!mUsed.contains(s.key(preference))) {
                rest.add(new Row(preference, 0, 0xff8a93a6, preference.getTitle(),
                        s.summary(preference), () -> s.open(preference)));
            }
        }
        card(s, page, rest.toArray(new Row[0]));
    }

    private Preference first(LightningHomeStage s, String key, String other) {
        final Preference preference = s.find(key);
        return preference != null ? preference : s.find(other);
    }

    private Row row(LightningHomeStage s, Preference preference, int icon, int color, int title,
            int summary) {
        if (preference == null) {
            return null;
        }
        mUsed.add(s.key(preference));
        return new Row(preference, icon, color, s.str(title), s.str(summary),
                () -> s.open(preference));
    }

    private Row pane(LightningHomeStage s, String key, String page, int icon, int color,
            int title, int summary) {
        final Preference preference = s.find(key);
        if (preference == null) {
            return null;
        }
        mUsed.add(key);
        return new Row(preference, icon, color, s.str(title), s.str(summary),
                () -> s.getContext().startActivity(
                        new Intent(s.getContext(), LightningPanesActivity.class)
                                .putExtra(LightningPanesActivity.EXTRA_PAGE, page)));
    }

    private Row launcher(LightningHomeStage s) {
        final PackageManager packages = s.getContext().getPackageManager();
        final ResolveInfo home = packages.resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0);
        if (home == null) {
            return null;
        }
        final Intent settings = new Intent(Intent.ACTION_APPLICATION_PREFERENCES)
                .setPackage(home.activityInfo.packageName);
        if (packages.resolveActivity(settings, 0) == null) {
            return null;
        }
        return new Row(null, R.drawable.ic_lightning_panes_home, 0xff7b5cff,
                s.str(R.string.lightning_panes_home),
                s.str(R.string.lightning_panes_home_sum),
                () -> s.getContext().startActivity(settings));
    }

    private static TextView text(LightningHomeStage s, CharSequence value, float sp, int weight,
            int color) {
        final TextView view = s.text(value, sp, weight, s.color(color));
        view.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        view.setFontVariationSettings("'wght' " + weight);
        return view;
    }

    private static void card(LightningHomeStage s, LinearLayout page, Row... rows) {
        final LinearLayout card = s.column();
        card.setBackground(s.getContext().getDrawable(R.drawable.lightning_panes_card));
        card.setClipToOutline(true);
        for (Row row : rows) {
            if (row == null) {
                continue;
            }
            if (card.getChildCount() > 0) {
                final View line = new View(s.getContext());
                line.setBackgroundColor(s.color(R.color.lightning_panes_line));
                final LinearLayout.LayoutParams params = LightningHomeStage.size(
                        LinearLayout.LayoutParams.MATCH_PARENT, s.dp(1));
                params.setMarginStart(s.dp(64));
                params.setMarginEnd(s.dp(16));
                card.addView(line, params);
            }
            card.addView(view(s, row), s.full(0));
        }
        if (card.getChildCount() == 0) {
            return;
        }
        final LinearLayout.LayoutParams params = s.full(0);
        params.setMargins(s.dp(10), 0, s.dp(10), s.dp(10));
        page.addView(card, params);
    }

    private static View view(LightningHomeStage s, Row row) {
        final LinearLayout line = s.line();
        line.setMinimumHeight(s.dp(66));
        line.setPadding(s.dp(16), s.dp(11), s.dp(16), s.dp(11));
        line.setBackground(s.getContext().getDrawable(R.drawable.lightning_panes_ripple));
        final FrameLayout badge = new FrameLayout(s.getContext());
        final android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setColor(row.color);
        shape.setCornerRadius(s.dp(12));
        badge.setBackground(shape);
        final View icon = row.icon != 0 ? s.image(row.icon, 0xffffffff)
                : s.glyph(row.preference, 0xffffffff);
        badge.addView(icon, new FrameLayout.LayoutParams(s.dp(20), s.dp(20), Gravity.CENTER));
        line.addView(badge, LightningHomeStage.size(s.dp(34), s.dp(34)));
        final LinearLayout texts = s.column();
        texts.addView(text(s, row.title, 16, 400, R.color.lightning_panes_fg));
        if (row.summary != null && row.summary.length() > 0) {
            final TextView summary = text(s, row.summary, 12.5f, 400,
                    R.color.lightning_panes_sub);
            summary.setPadding(0, s.dp(2), 0, 0);
            texts.addView(summary);
        }
        line.addView(texts, s.weighted(14));
        line.setAlpha(row.preference == null || row.preference.isEnabled() ? 1f : 0.5f);
        s.tap(line, row.action);
        return line;
    }
}
