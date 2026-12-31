/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Environment;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;
import com.android.settings.widget.HomeTilePreference;
import com.android.settings.widget.LightningBannerPreference;
import com.android.settings.widget.LightningPalette;
import com.android.settings.widget.LightningWaveDrawable;
import com.google.android.material.chip.ChipGroup;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class LightningHomeCanvas extends LinearLayout {

    private static final String NETWORK = "top_level_network";
    private static final String DEVICES = "top_level_connected_devices";
    private static final String APPS = "top_level_apps";
    private static final String DISPLAY = "top_level_display";
    private static final String SOUND = "top_level_sound";
    private static final String BATTERY = "top_level_battery";
    private static final String STORAGE = "top_level_storage";
    private static final String WALLPAPER = "top_level_wallpaper";
    private static final String THUNDERBOLT = "top_level_thunderbolt";
    private static final String SYSTEM = "top_level_system";
    private static final String ABOUT = "top_level_about_device";
    private static final String SECURITY = "top_level_security";
    private static final String SAFETY_CENTER = "top_level_safety_center";
    private static final String PRIVACY = "top_level_privacy";
    private static final String LOCATION = "top_level_location";
    private static final String NOTIFICATIONS = "top_level_notifications";
    private static final String MODES = "top_level_priority_modes";

    private final LightningHomeLayout mLayout;
    private final List<Preference> mItems = new ArrayList<>();
    private final Runnable mRebuild = this::rebuild;
    private PreferenceGroupAdapter mAdapter;
    private boolean mAnimate = true;

    private final RecyclerView.AdapterDataObserver mObserver =
            new RecyclerView.AdapterDataObserver() {
                @Override
                public void onChanged() {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeChanged(int positionStart, int itemCount) {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeInserted(int positionStart, int itemCount) {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeRemoved(int positionStart, int itemCount) {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeMoved(int fromPosition, int toPosition, int itemCount) {
                    scheduleRebuild();
                }
            };

    LightningHomeCanvas(Context context, LightningHomeLayout layout) {
        super(context);
        mLayout = layout;
        setOrientation(VERTICAL);
        setPadding(dp(16), dp(8), dp(16), dp(16));
        setClipToPadding(false);
        setClipChildren(false);
    }

    void bind(PreferenceGroupAdapter adapter) {
        unbind();
        mAdapter = adapter;
        adapter.registerAdapterDataObserver(mObserver);
        rebuild();
    }

    void unbind() {
        removeCallbacks(mRebuild);
        if (mAdapter != null) {
            mAdapter.unregisterAdapterDataObserver(mObserver);
            mAdapter = null;
        }
    }

    private void scheduleRebuild() {
        removeCallbacks(mRebuild);
        post(mRebuild);
    }

    private void rebuild() {
        if (mAdapter == null) {
            return;
        }
        mItems.clear();
        for (int i = 0; i < mAdapter.getItemCount(); i++) {
            final Preference preference = mAdapter.getItem(i);
            if (preference != null && !(preference instanceof PreferenceGroup)) {
                mItems.add(preference);
            }
        }
        removeAllViews();
        if (mItems.isEmpty()) {
            return;
        }
        switch (mLayout) {
            case BENTO:
                buildBento();
                break;
            case RAIL:
                buildRail();
                break;
            case FOLDERS:
                buildFolders();
                break;
            case SHELVES:
                buildShelves();
                break;
            case REACH:
                buildReach();
                break;
            case QUICK:
                buildQuick();
                break;
            case HIVE:
                buildHive();
                break;
            case TYPE:
                buildType();
                break;
            case SEARCH:
                buildSearch();
                break;
            case INDEX:
                buildIndex();
                break;
            default:
                sections(mItems);
                break;
        }
        if (mAnimate) {
            mAnimate = false;
            enter();
        }
    }

    private void enter() {
        for (int i = 0; i < getChildCount(); i++) {
            final View child = getChildAt(i);
            final float alpha = child.getAlpha();
            child.setAlpha(0f);
            child.setTranslationY(dp(20));
            child.animate()
                    .alpha(alpha)
                    .translationY(0f)
                    .setStartDelay(Math.min(i, 12) * 30L)
                    .setDuration(450)
                    .setInterpolator(new PathInterpolator(0.2f, 1.2f, 0.4f, 1f))
                    .start();
        }
    }

    private void buildBento() {
        final List<View> stats = new ArrayList<>();
        final Preference battery = take(BATTERY);
        if (battery != null) {
            stats.add(stat(battery, batteryFraction()));
        }
        final Preference network = take(NETWORK);
        if (network != null) {
            stats.add(stat(network, -1f));
        }
        grid(stats, 2, 176);
        final Preference storage = take(STORAGE);
        if (storage != null) {
            add(stat(storage, storageFraction()), 176);
        }
        final List<View> tiles = new ArrayList<>();
        for (Preference preference : takeAll(DEVICES, DISPLAY, SOUND, WALLPAPER)) {
            tiles.add(tile(preference, 48));
        }
        grid(tiles, 2, 176);
        banner(take(THUNDERBOLT));
        sections(mItems);
    }

    private void buildRail() {
        final Preference battery = take(BATTERY);
        if (battery != null) {
            add(stat(battery, batteryFraction()), 190);
        }
        final List<View> pills = new ArrayList<>();
        final Preference network = take(NETWORK);
        if (network != null) {
            final WifiManager wifi = getContext().getSystemService(WifiManager.class);
            pills.add(pill(network, R.string.lt_card_wifi_small,
                    wifi != null && wifi.isWifiEnabled()));
        }
        final Preference devices = take(DEVICES);
        if (devices != null) {
            final BluetoothManager manager =
                    getContext().getSystemService(BluetoothManager.class);
            final BluetoothAdapter adapter = manager != null ? manager.getAdapter() : null;
            pills.add(pill(devices, R.string.lt_card_bluetooth_title,
                    adapter != null && adapter.isEnabled()));
        }
        grid(pills, 2, 76);
        group(takeAll(APPS, DISPLAY, SOUND, WALLPAPER), null);
        banner(take(THUNDERBOLT));
        sections(mItems);
    }

    private void buildFolders() {
        final List<Preference> connect = takeAll(NETWORK, DEVICES, APPS, SECURITY,
                SAFETY_CENTER, PRIVACY, LOCATION, "top_level_accounts",
                "top_level_accounts_and_backup", "top_level_emergency", "top_level_supervision");
        final List<Preference> look = takeAll(DISPLAY, SOUND, WALLPAPER, THUNDERBOLT,
                NOTIFICATIONS, MODES, "top_level_communal");
        folder(R.string.lt_folder_connect, connect);
        folder(R.string.lt_folder_look, look);
        folder(R.string.lt_folder_phone, mItems);
    }

    private void folder(int title, List<Preference> items) {
        if (items.isEmpty()) {
            return;
        }
        final LinearLayout folder = column();
        folder.setBackground(round(color(R.color.lt_surface), R.dimen.lt_home_panel_radius));
        folder.setPadding(dp(14), dp(18), dp(14), dp(4));
        final TextView heading = text(str(title), 18, 620, color(R.color.lt_on_surface));
        heading.setPadding(dp(6), 0, dp(6), dp(14));
        heading.setAccessibilityHeading(true);
        folder.addView(heading);
        final List<View> cells = new ArrayList<>();
        for (Preference preference : items) {
            final LightningPalette.Entry entry = entry(preference);
            cells.add(circle(preference, entry.tone.accent, entry.tone.onAccent, 60));
        }
        for (int i = 0; i < cells.size(); i += 4) {
            final LinearLayout row = row(cells, i, 4, 4);
            folder.addView(row, spaced(LayoutParams.WRAP_CONTENT, 0));
            ((MarginLayoutParams) row.getLayoutParams()).bottomMargin = dp(12);
        }
        add(folder, LayoutParams.WRAP_CONTENT);
    }

    private void buildShelves() {
        final List<Preference> connect = takeAll(NETWORK, DEVICES, SECURITY, SAFETY_CENTER,
                PRIVACY, LOCATION);
        final List<Preference> yours = takeAll(THUNDERBOLT, WALLPAPER, DISPLAY, SOUND,
                NOTIFICATIONS, MODES);
        shelf(R.string.lt_shelf_connect, connect);
        shelf(R.string.lt_shelf_yours, yours);
        shelf(R.string.lt_shelf_phone, mItems);
    }

    private void shelf(int title, List<Preference> items) {
        if (items.isEmpty()) {
            return;
        }
        label(str(title));
        final LinearLayout strip = new LinearLayout(getContext());
        strip.setPadding(dp(16), 0, dp(8), 0);
        for (Preference preference : items) {
            final LayoutParams params = new LayoutParams(dp(156), dp(176));
            params.setMarginEnd(dp(8));
            strip.addView(tile(preference, 64), params);
        }
        final HorizontalScrollView scroller = new HorizontalScrollView(getContext());
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.addView(strip);
        final LayoutParams params = spaced(LayoutParams.WRAP_CONTENT, 12);
        params.leftMargin = -dp(16);
        params.rightMargin = -dp(16);
        addView(scroller, params);
    }

    private void buildReach() {
        group(takeAll(NETWORK, DEVICES, APPS, DISPLAY, SOUND, BATTERY), null);
        sections(mItems);
    }

    private void buildQuick() {
        final List<View> cells = new ArrayList<>();
        for (Preference preference : takeAll(NETWORK, DEVICES, DISPLAY, SOUND)) {
            final LightningPalette.Entry entry = entry(preference);
            cells.add(circle(preference, entry.tone.container, entry.tone.onContainer, 64));
        }
        if (!cells.isEmpty()) {
            final LinearLayout card = row(cells, 0, 4, 4);
            card.setBackground(round(color(R.color.lt_surface), R.dimen.lt_home_panel_radius));
            card.setPadding(dp(10), dp(18), dp(10), dp(18));
            add(card, LayoutParams.WRAP_CONTENT);
        }
        banner(take(THUNDERBOLT));
        group(takeAll(APPS, WALLPAPER, BATTERY, STORAGE), str(R.string.lt_group_everything));
        sections(mItems);
    }

    private void buildHive() {
        final int margin = dp(3);
        int index = 0;
        boolean wide = true;
        while (index < mItems.size()) {
            final int count = Math.min(wide ? 3 : 2, mItems.size() - index);
            final LinearLayout row = new LinearLayout(getContext());
            row.setGravity(Gravity.CENTER_HORIZONTAL);
            row.setWeightSum(6);
            for (int i = 0; i < count; i++, index++) {
                final LayoutParams params = new LayoutParams(0, dp(120), 2);
                params.setMargins(margin, 0, margin, 0);
                row.addView(hex(mItems.get(index), index), params);
            }
            addView(row, spaced(LayoutParams.WRAP_CONTENT, 2));
            wide = !wide;
        }
    }

    private View hex(Preference preference, int index) {
        final LightningPalette.Entry entry = entry(preference);
        final FrameLayout cell = new FrameLayout(getContext());
        final ImageView shape = image(index % 2 == 0
                ? R.drawable.lt_shape_sunny : R.drawable.lt_shape_cookie,
                color(entry.tone.container));
        shape.setScaleType(ImageView.ScaleType.FIT_XY);
        cell.addView(shape, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        final LinearLayout content = column();
        content.setGravity(Gravity.CENTER);
        content.addView(glyph(preference, entry, color(entry.tone.accent)),
                new LayoutParams(dp(32), dp(32)));
        final TextView title = text(shortTitle(preference), 12, 700,
                color(entry.tone.onContainer));
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(dp(8), dp(4), dp(8), 0);
        content.addView(title);
        cell.addView(content, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        clickable(cell, preference);
        return cell;
    }

    private void buildType() {
        for (Preference preference : mItems) {
            final LinearLayout line = new LinearLayout(getContext());
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(4), dp(8), dp(4), dp(8));
            final LinearLayout texts = column();
            final TextView title = text(shortTitle(preference), 33, 760,
                    color(entry(preference).tone.accent));
            title.setFontVariationSettings("'wght' 760, 'wdth' 125");
            title.setLetterSpacing(-0.024f);
            texts.addView(title);
            texts.addView(summaryText(preference, color(R.color.lt_on_surface_variant), 2));
            line.addView(texts, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
            final ImageView arrow = image(R.drawable.ic_lt_arrow_forward,
                    color(R.color.lt_on_surface_variant));
            arrow.setRotation(-45);
            line.addView(arrow, new LayoutParams(dp(26), dp(26)));
            clickable(line, preference);
            addView(line, spaced(LayoutParams.WRAP_CONTENT, 0));
            final View divider = new View(getContext());
            divider.setBackgroundColor(color(R.color.lt_container_high));
            addView(divider, spaced(dp(1), 0));
        }
    }

    private void buildSearch() {
        final ChipGroup chips = new ChipGroup(getContext());
        chips.setChipSpacing(dp(8));
        chip(chips, DISPLAY, R.string.lt_chip_dark_theme);
        chip(chips, NETWORK, R.string.lt_chip_hotspot);
        chip(chips, BATTERY, R.string.lt_chip_battery_saver);
        chip(chips, SOUND, R.string.lt_chip_ringtone);
        chip(chips, THUNDERBOLT, R.string.lt_chip_lock_screen);
        add(chips, LayoutParams.WRAP_CONTENT);
        label(str(R.string.lt_group_all));
        final List<View> cells = new ArrayList<>();
        for (Preference preference : mItems) {
            final LightningPalette.Entry entry = entry(preference);
            final LinearLayout cell = column();
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(6), dp(8), dp(6), dp(8));
            cell.setBackground(pressable(round(color(R.color.lt_surface),
                    R.dimen.lt_home_cell_radius)));
            cell.addView(badge(preference, entry.tone.container, entry.tone.onContainer, 44));
            final TextView title = text(shortTitle(preference), 12, 700,
                    color(R.color.lt_on_surface));
            title.setGravity(Gravity.CENTER);
            title.setMaxLines(1);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(0, dp(8), 0, 0);
            cell.addView(title);
            clickable(cell, preference);
            cells.add(cell);
        }
        grid(cells, 3, 104);
    }

    private void chip(ChipGroup chips, String key, int title) {
        final Preference preference = find(key);
        if (preference == null) {
            return;
        }
        final LightningPalette.Entry entry = entry(preference);
        final LinearLayout chip = new LinearLayout(getContext());
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setMinimumHeight(dp(48));
        chip.setPadding(dp(16), 0, dp(16), 0);
        chip.setBackground(pressable(round(color(entry.tone.container),
                R.dimen.lt_home_chip_radius)));
        chip.addView(glyph(preference, entry, color(entry.tone.onContainer)),
                new LayoutParams(dp(18), dp(18)));
        final TextView label = text(str(title), 14, 700, color(entry.tone.onContainer));
        label.setPadding(dp(8), 0, 0, 0);
        chip.addView(label);
        clickable(chip, preference);
        chips.addView(chip);
    }

    private void buildIndex() {
        final Collator collator = Collator.getInstance();
        final List<Preference> sorted = new ArrayList<>(mItems);
        sorted.sort((a, b) -> collator.compare(
                shortTitle(a).toString(), shortTitle(b).toString()));
        for (Preference preference : sorted) {
            final CharSequence title = shortTitle(preference);
            final LinearLayout line = new LinearLayout(getContext());
            line.setGravity(Gravity.CENTER_VERTICAL);
            final TextView letter = text(TextUtils.isEmpty(title) ? "" : title.subSequence(0,
                    Character.charCount(Character.codePointAt(title, 0))), 26, 800,
                    color(entry(preference).tone.accent));
            letter.setGravity(Gravity.CENTER);
            letter.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            line.addView(letter, new LayoutParams(dp(30), LayoutParams.WRAP_CONTENT));
            final LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
            params.setMarginStart(dp(10));
            line.addView(rowView(preference, R.dimen.lt_home_letter_row_radius,
                    R.dimen.lt_home_letter_row_radius), params);
            add(line, LayoutParams.WRAP_CONTENT);
        }
    }

    private Preference find(String key) {
        for (Preference preference : mItems) {
            if (key.equals(preference.getKey())) {
                return preference;
            }
        }
        return null;
    }

    private Preference take(String key) {
        final Preference preference = find(key);
        if (preference != null) {
            mItems.remove(preference);
        }
        return preference;
    }

    private List<Preference> takeAll(String... keys) {
        final List<Preference> taken = new ArrayList<>();
        for (String key : Arrays.asList(keys)) {
            final Preference preference = take(key);
            if (preference != null) {
                taken.add(preference);
            }
        }
        return taken;
    }

    private void sections(List<Preference> items) {
        List<Preference> run = new ArrayList<>();
        PreferenceGroup parent = null;
        for (Preference preference : items) {
            final boolean banner = preference instanceof LightningBannerPreference;
            if (banner || preference.getParent() != parent) {
                group(run, parent instanceof PreferenceCategory ? parent.getTitle() : null);
                run = new ArrayList<>();
                parent = preference.getParent();
            }
            if (banner) {
                banner(preference);
                parent = null;
            } else {
                run.add(preference);
            }
        }
        group(run, parent instanceof PreferenceCategory ? parent.getTitle() : null);
    }

    private void group(List<Preference> items, CharSequence title) {
        if (items.isEmpty()) {
            return;
        }
        if (!TextUtils.isEmpty(title)) {
            label(title);
        }
        for (int i = 0; i < items.size(); i++) {
            addView(rowView(items.get(i),
                    i == 0 ? R.dimen.lt_group_radius_outer : R.dimen.lt_group_radius_inner,
                    i == items.size() - 1
                            ? R.dimen.lt_group_radius_outer : R.dimen.lt_group_radius_inner),
                    spaced(LayoutParams.WRAP_CONTENT, i == 0 ? 12 : 3));
        }
    }

    private void label(CharSequence title) {
        final TextView label = text(title, 12, 800, color(R.color.lt_on_surface_variant));
        label.setAllCaps(true);
        label.setLetterSpacing(0.15f);
        label.setPadding(dp(8), dp(8), dp(8), 0);
        label.setAccessibilityHeading(true);
        add(label, LayoutParams.WRAP_CONTENT);
    }

    private View rowView(Preference preference, int topRadius, int bottomRadius) {
        final LightningPalette.Entry entry = entry(preference);
        final LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(68));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(color(R.color.lt_surface));
        applyStyle(shape, topRadius, bottomRadius);
        row.setBackground(pressable(shape));
        row.addView(badge(preference, entry.tone.container, entry.tone.onContainer, 42));
        final LinearLayout texts = column();
        texts.addView(text(preference.getTitle(), 16, 620, color(R.color.lt_on_surface)));
        texts.addView(summaryText(preference, color(R.color.lt_on_surface_variant), 2));
        final LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        params.setMarginStart(dp(14));
        row.addView(texts, params);
        clickable(row, preference);
        return row;
    }

    private void banner(Preference preference) {
        if (preference == null) {
            return;
        }
        final LinearLayout banner = new LinearLayout(getContext());
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(dp(18), dp(16), dp(16), dp(16));
        banner.setBackground(pressable(round(color(R.color.lt_thunder_accent),
                R.dimen.lt_home_banner_radius)));
        banner.addView(badge(preference, R.color.lt_banner_shape, R.color.lt_banner_glyph, 56));
        final int on = color(R.color.lt_thunder_on_accent);
        final LinearLayout texts = column();
        texts.addView(text(preference.getTitle(), 19, 760, on));
        texts.addView(summaryText(preference, on, 2));
        final LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        params.setMarginStart(dp(14));
        banner.addView(texts, params);
        banner.addView(image(R.drawable.ic_lt_arrow_forward, on),
                new LayoutParams(dp(24), dp(24)));
        clickable(banner, preference);
        add(banner, LayoutParams.WRAP_CONTENT);
    }

    private View tile(Preference preference, int badgeSize) {
        final LightningPalette.Entry entry = entry(preference);
        final int on = color(entry.tone.onContainer);
        final LinearLayout tile = column();
        tile.setPadding(dp(16), dp(16), dp(16), dp(16));
        tile.setBackground(pressable(round(color(entry.tone.container),
                R.dimen.lt_home_tile_radius)));
        tile.addView(badge(preference, entry.tone.accent, entry.tone.onAccent, badgeSize));
        tile.addView(new Space(getContext()), new LayoutParams(0, 0, 1));
        final TextView title = text(shortTitle(preference), 17, 700, on);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(title);
        final TextView summary = summaryText(preference, on, 1);
        summary.setAlpha(0.8f);
        tile.addView(summary);
        clickable(tile, preference);
        return tile;
    }

    private View stat(Preference preference, float fraction) {
        final LightningPalette.Entry entry = entry(preference);
        final int on = color(entry.tone.onContainer);
        final LinearLayout stat = column();
        stat.setPadding(dp(18), dp(18), dp(18), dp(18));
        stat.setBackground(pressable(round(color(entry.tone.container),
                R.dimen.lt_home_stat_radius)));
        stat.addView(glyph(preference, entry, color(entry.tone.accent)),
                new LayoutParams(dp(28), dp(28)));
        stat.addView(new Space(getContext()), new LayoutParams(0, 0, 1));
        if (fraction >= 0f) {
            final LightningWaveDrawable wave = new LightningWaveDrawable(dp(5), dp(8),
                    color(R.color.lt_wave_track), color(entry.tone.accent));
            wave.setFraction(fraction);
            final ImageView view = new ImageView(getContext());
            view.setImageDrawable(wave);
            view.setScaleType(ImageView.ScaleType.FIT_XY);
            view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            stat.addView(view, new LayoutParams(LayoutParams.MATCH_PARENT, dp(16)));
        }
        final CharSequence summary = summary(preference);
        String value = (TextUtils.isEmpty(summary) ? shortTitle(preference) : summary).toString();
        String detail = null;
        final int split = value.indexOf(" - ");
        if (BATTERY.equals(preference.getKey()) && split > 0) {
            detail = value.substring(split + 3);
            value = value.substring(0, split);
        }
        final boolean wraps = fraction < 0f;
        final TextView big = text(wraps ? value.replace(" \u00b7 ", "\n") : value, 24, 730, on);
        big.setMaxLines(wraps ? 2 : 1);
        big.setEllipsize(TextUtils.TruncateAt.END);
        big.setAutoSizeTextTypeUniformWithConfiguration(12, wraps ? 20 : 24, 1,
                TypedValue.COMPLEX_UNIT_SP);
        stat.addView(big, new LayoutParams(LayoutParams.MATCH_PARENT, dp(wraps ? 56 : 32)));
        if (detail != null) {
            final TextView more = text(detail, 13, 600, on);
            more.setMaxLines(2);
            more.setEllipsize(TextUtils.TruncateAt.END);
            stat.addView(more);
        }
        final TextView small = text(shortTitle(preference), 13, 600, on);
        small.setAlpha(0.82f);
        stat.addView(small);
        clickable(stat, preference);
        return stat;
    }

    private View pill(Preference preference, int title, boolean on) {
        final LightningPalette.Entry entry = entry(preference);
        final int background = color(on ? entry.tone.accent : R.color.lt_container_high);
        final int foreground = color(on ? entry.tone.onAccent : R.color.lt_on_surface);
        final LinearLayout pill = new LinearLayout(getContext());
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(18), 0, dp(14), 0);
        pill.setBackground(pressable(round(background,
                on ? R.dimen.lt_home_pill_on_radius : R.dimen.lt_home_pill_radius)));
        pill.addView(glyph(preference, entry, foreground), new LayoutParams(dp(26), dp(26)));
        final LinearLayout texts = column();
        texts.setPadding(dp(12), 0, 0, 0);
        texts.addView(text(str(title), 16, 620, foreground));
        final CharSequence live = summary(preference);
        final TextView state = text(on && !TextUtils.isEmpty(live)
                ? live : str(on ? R.string.lt_card_on : R.string.lt_card_off), 12, 600,
                foreground);
        state.setMaxLines(1);
        state.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(state);
        pill.addView(texts, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        clickable(pill, preference);
        return pill;
    }

    private float batteryFraction() {
        final Intent intent = getContext().registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) {
            return 0f;
        }
        final int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        return scale > 0
                ? intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) / (float) scale : 0f;
    }

    private float storageFraction() {
        final long total = Environment.getDataDirectory().getTotalSpace();
        return total > 0
                ? 1f - Environment.getDataDirectory().getUsableSpace() / (float) total : 0f;
    }

    private View circle(Preference preference, int shapeColor, int glyphColor, int size) {
        final LinearLayout cell = column();
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.addView(badge(preference, shapeColor, glyphColor, size));
        final TextView title = text(shortTitle(preference), 12, 700,
                color(R.color.lt_on_surface));
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, dp(6), 0, 0);
        cell.addView(title);
        clickable(cell, preference);
        return cell;
    }

    private void grid(List<View> cells, int columns, int height) {
        for (int i = 0; i < cells.size(); i += columns) {
            addView(row(cells, i, columns, 8), spaced(dp(height), i == 0 ? 12 : 8));
        }
    }

    private LinearLayout row(List<View> cells, int start, int columns, int gap) {
        final LinearLayout row = new LinearLayout(getContext());
        for (int i = 0; i < columns; i++) {
            final View cell = start + i < cells.size()
                    ? cells.get(start + i) : new Space(getContext());
            final LayoutParams params = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
            params.setMarginStart(i == 0 ? 0 : dp(gap));
            row.addView(cell, params);
        }
        return row;
    }

    private void add(View view, int height) {
        addView(view, spaced(height > 0 ? dp(height) : height, 12));
    }

    private LayoutParams spaced(int height, int top) {
        final LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, height);
        params.topMargin = getChildCount() == 0 ? 0 : dp(top);
        return params;
    }

    private LinearLayout column() {
        final LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(VERTICAL);
        return column;
    }

    private void clickable(View view, Preference preference) {
        view.setClickable(true);
        view.setFocusable(true);
        view.setAlpha(preference.isEnabled() ? 1f : 0.5f);
        final StateListAnimator animator = new StateListAnimator();
        animator.addState(new int[] {android.R.attr.state_pressed}, scale(view, 0.96f));
        animator.addState(new int[0], scale(view, 1f));
        view.setStateListAnimator(animator);
        view.setOnClickListener(v -> preference.performClick());
    }

    private ObjectAnimator scale(View view, float to) {
        return ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, to),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, to)).setDuration(150);
    }

    private LightningPalette.Entry entry(Preference preference) {
        return LightningPalette.forHomeKey(preference.getKey());
    }

    private View badge(Preference preference, int shapeColor, int glyphColor, int size) {
        final LightningPalette.Entry entry = entry(preference);
        final FrameLayout badge = new FrameLayout(getContext());
        badge.addView(image(entry.shape, color(shapeColor)),
                new FrameLayout.LayoutParams(dp(size), dp(size)));
        badge.addView(glyph(preference, entry, color(glyphColor)),
                new FrameLayout.LayoutParams(dp(size / 2), dp(size / 2), Gravity.CENTER));
        badge.setLayoutParams(new LayoutParams(dp(size), dp(size)));
        return badge;
    }

    private ImageView glyph(Preference preference, LightningPalette.Entry entry, int tint) {
        if (entry.icon != 0) {
            return image(entry.icon, tint);
        }
        final ImageView view = new ImageView(getContext());
        final Drawable icon = preference.getIcon();
        if (icon != null && icon.getConstantState() != null) {
            view.setImageDrawable(icon.getConstantState().newDrawable(getResources()));
        }
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private ImageView image(int res, int tint) {
        final ImageView view = new ImageView(getContext());
        view.setImageResource(res);
        view.setImageTintList(ColorStateList.valueOf(tint));
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private TextView text(CharSequence value, float sp, int weight, int color) {
        final TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(sp);
        view.setTypeface(Typeface.create(getContext().getString(R.string.lt_font_family), Typeface.NORMAL));
        view.setFontVariationSettings("'wght' " + weight);
        view.setTextColor(color);
        return view;
    }

    private CharSequence summary(Preference preference) {
        if (preference instanceof HomeTilePreference) {
            final CharSequence live = ((HomeTilePreference) preference).getLiveSummary();
            if (!TextUtils.isEmpty(live)) {
                return live;
            }
        }
        return preference.getSummary();
    }

    private TextView summaryText(Preference preference, int color, int lines) {
        final CharSequence summary = summary(preference);
        final TextView view = text(summary, 13, 500, color);
        view.setMaxLines(lines);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setVisibility(TextUtils.isEmpty(summary) ? View.GONE : View.VISIBLE);
        return view;
    }

    private CharSequence shortTitle(Preference preference) {
        final String key = preference.getKey() != null ? preference.getKey() : "";
        switch (key) {
            case NETWORK:
                return str(R.string.lt_short_network);
            case DEVICES:
                return str(R.string.lt_short_devices);
            case APPS:
                return str(R.string.lt_short_apps);
            case DISPLAY:
                return str(R.string.lt_short_display);
            case SOUND:
                return str(R.string.lt_short_sound);
            case BATTERY:
                return str(R.string.lt_short_battery);
            case STORAGE:
                return str(R.string.lt_short_storage);
            case WALLPAPER:
                return str(R.string.lt_short_wallpaper);
            case SECURITY:
                return str(R.string.lt_short_security);
            case SYSTEM:
                return str(R.string.lt_short_system);
            case ABOUT:
                return str(R.string.lt_short_about);
            default:
                return preference.getTitle() != null ? preference.getTitle() : "";
        }
    }

    private String str(int res) {
        return getContext().getString(res);
    }

    private int color(int res) {
        return getContext().getColor(res);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable round(int color, int radius) {
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        applyStyle(shape, radius, radius);
        return shape;
    }

    private void applyStyle(GradientDrawable shape, int topRadius, int bottomRadius) {
        final float upper = getResources().getDimension(topRadius);
        final float lower = getResources().getDimension(bottomRadius);
        LightningPalette.shape(getContext(), shape,
                LightningPalette.radii(upper, upper, lower, lower));
    }

    private Drawable pressable(Drawable shape) {
        return new RippleDrawable(ColorStateList.valueOf(color(R.color.lt_ripple)), shape, shape);
    }
}
