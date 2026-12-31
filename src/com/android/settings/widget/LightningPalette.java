/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;

import java.util.HashMap;
import java.util.Map;

public final class LightningPalette {

    public static final class Tone {
        public final int container;
        public final int onContainer;
        public final int accent;
        public final int onAccent;

        Tone(int container, int onContainer, int accent, int onAccent) {
            this.container = container;
            this.onContainer = onContainer;
            this.accent = accent;
            this.onAccent = onAccent;
        }
    }

    public static final class Entry {
        public final Tone tone;
        public final int shape;
        public final int icon;

        Entry(Tone tone, int shape, int icon) {
            this.tone = tone;
            this.shape = shape;
            this.icon = icon;
        }
    }

    public static final Tone NETWORK = new Tone(R.color.lt_network, R.color.lt_network_on,
            R.color.lt_network_accent, R.color.lt_network_on_accent);
    public static final Tone DEVICES = new Tone(R.color.lt_devices, R.color.lt_devices_on,
            R.color.lt_devices_accent, R.color.lt_devices_on_accent);
    public static final Tone APPS = new Tone(R.color.lt_apps, R.color.lt_apps_on,
            R.color.lt_apps_accent, R.color.lt_apps_on_accent);
    public static final Tone NOTIFICATIONS = new Tone(R.color.lt_notifications,
            R.color.lt_notifications_on, R.color.lt_notifications_accent,
            R.color.lt_notifications_on_accent);
    public static final Tone SOUND = new Tone(R.color.lt_sound, R.color.lt_sound_on,
            R.color.lt_sound_accent, R.color.lt_sound_on_accent);
    public static final Tone MODES = new Tone(R.color.lt_modes, R.color.lt_modes_on,
            R.color.lt_modes_accent, R.color.lt_modes_on_accent);
    public static final Tone DISPLAY = new Tone(R.color.lt_display, R.color.lt_display_on,
            R.color.lt_display_accent, R.color.lt_display_on_accent);
    public static final Tone WALLPAPER = new Tone(R.color.lt_wallpaper, R.color.lt_wallpaper_on,
            R.color.lt_wallpaper_accent, R.color.lt_wallpaper_on_accent);
    public static final Tone THUNDER = new Tone(R.color.lt_thunder, R.color.lt_thunder_on,
            R.color.lt_thunder_accent, R.color.lt_thunder_on_accent);
    public static final Tone STORAGE = new Tone(R.color.lt_storage, R.color.lt_storage_on,
            R.color.lt_storage_accent, R.color.lt_storage_on_accent);
    public static final Tone BATTERY = new Tone(R.color.lt_battery, R.color.lt_battery_on,
            R.color.lt_battery_accent, R.color.lt_battery_on_accent);
    public static final Tone SYSTEM = new Tone(R.color.lt_system, R.color.lt_system_on,
            R.color.lt_system_accent, R.color.lt_system_on_accent);
    public static final Tone ABOUT = new Tone(R.color.lt_about, R.color.lt_about_on,
            R.color.lt_about_accent, R.color.lt_about_on_accent);
    public static final Tone SECURITY = new Tone(R.color.lt_security, R.color.lt_security_on,
            R.color.lt_security_accent, R.color.lt_security_on_accent);
    public static final Tone LOCATION = new Tone(R.color.lt_location, R.color.lt_location_on,
            R.color.lt_location_accent, R.color.lt_location_on_accent);
    public static final Tone PASSWORDS = new Tone(R.color.lt_passwords, R.color.lt_passwords_on,
            R.color.lt_passwords_accent, R.color.lt_passwords_on_accent);
    public static final Tone ACCOUNTS = new Tone(R.color.lt_accounts, R.color.lt_accounts_on,
            R.color.lt_accounts_accent, R.color.lt_accounts_on_accent);
    public static final Tone SAFETY = new Tone(R.color.lt_safety, R.color.lt_safety_on,
            R.color.lt_safety_accent, R.color.lt_safety_on_accent);
    public static final Tone ACCESSIBILITY = new Tone(R.color.lt_accessibility,
            R.color.lt_accessibility_on, R.color.lt_accessibility_accent,
            R.color.lt_accessibility_on_accent);

    private static final Map<String, Entry> HOME = new HashMap<>();

    static {
        put("top_level_thunderbolt", THUNDER, R.drawable.lt_shape_sunny, R.drawable.ic_lt_bolt);
        put("top_level_network", NETWORK, R.drawable.lt_shape_cookie, R.drawable.ic_lt_wifi);
        put("top_level_connected_devices", DEVICES, R.drawable.lt_shape_clover,
                R.drawable.ic_lt_devices);
        put("top_level_apps", APPS, R.drawable.lt_shape_sunny, R.drawable.ic_lt_apps);
        put("top_level_notifications", NOTIFICATIONS, R.drawable.lt_shape_pill,
                R.drawable.ic_lt_notifications);
        put("top_level_sound", SOUND, R.drawable.lt_shape_cookie, R.drawable.ic_lt_volume_up);
        put("top_level_display", DISPLAY, R.drawable.lt_shape_sunny,
                R.drawable.ic_lt_brightness_6);
        put("top_level_personal_context", DEVICES, R.drawable.lt_shape_sunny,
                R.drawable.ic_device_spark_24);
        put("top_level_priority_modes", MODES, R.drawable.lt_shape_squircle,
                R.drawable.ic_lt_do_not_disturb_on);
        put("top_level_communal", DISPLAY, R.drawable.lt_shape_gem, R.drawable.ic_lt_widgets);
        put("top_level_wallpaper", WALLPAPER, R.drawable.lt_shape_clover,
                R.drawable.ic_lt_palette);
        put("top_level_storage", STORAGE, R.drawable.lt_shape_pill, R.drawable.ic_lt_storage);
        put("top_level_battery", BATTERY, R.drawable.lt_shape_squircle,
                R.drawable.ic_lt_battery_charging_full);
        put("top_level_system", SYSTEM, R.drawable.lt_shape_gem, R.drawable.ic_lt_settings);
        put("top_level_about_device", ABOUT, R.drawable.lt_shape_cookie,
                R.drawable.ic_lt_smartphone);
        put("top_level_safety_center", SECURITY, R.drawable.lt_shape_squircle,
                R.drawable.ic_lt_shield);
        put("top_level_security", SECURITY, R.drawable.lt_shape_squircle,
                R.drawable.ic_lt_shield);
        put("top_level_privacy", PASSWORDS, R.drawable.lt_shape_clover,
                R.drawable.ic_lt_privacy_tip);
        put("top_level_location", LOCATION, R.drawable.lt_shape_pill,
                R.drawable.ic_lt_location_on);
        put("top_level_accounts", PASSWORDS, R.drawable.lt_shape_gem, R.drawable.ic_lt_key);
        put("top_level_accounts_and_backup", ACCOUNTS, R.drawable.lt_shape_cookie,
                R.drawable.ic_lt_manage_accounts);
        put("top_level_supervision", ACCOUNTS, R.drawable.lt_shape_sunny,
                R.drawable.ic_lt_family_restroom);
        put("top_level_emergency", SAFETY, R.drawable.lt_shape_sunny,
                R.drawable.ic_lt_emergency);
        put("top_level_accessibility", ACCESSIBILITY, R.drawable.lt_shape_clover,
                R.drawable.ic_lt_accessibility_new);
        put("top_level_support", THUNDER, R.drawable.lt_shape_squircle, R.drawable.ic_lt_help);
    }

    private static final Entry FALLBACK = new Entry(SYSTEM, R.drawable.lt_shape_squircle, 0);

    private LightningPalette() {}

    private static void put(String key, Tone tone, int shape, int icon) {
        HOME.put(key, new Entry(tone, shape, icon));
    }

    @NonNull
    public static Entry forHomeKey(@Nullable String key) {
        final Entry entry = key != null ? HOME.get(key) : null;
        return entry != null ? entry : FALLBACK;
    }

    public static float[] radii(float topLeft, float topRight, float bottomRight,
            float bottomLeft) {
        return new float[] {topLeft, topLeft, topRight, topRight, bottomRight, bottomRight,
                bottomLeft, bottomLeft};
    }

    public static void shape(Context context, GradientDrawable drawable, float[] radii) {
        final Resources res = context.getResources();
        final float scale = res.getFloat(R.dimen.lt_ui_corner_scale);
        final float skew = res.getFloat(R.dimen.lt_ui_corner_skew);
        final float[] styled = new float[radii.length];
        for (int i = 0; i < radii.length; i++) {
            styled[i] = radii[i] * scale * (i / 2 % 2 == 1 ? skew : 1f);
        }
        drawable.setCornerRadii(styled);
        final int outline = res.getDimensionPixelSize(R.dimen.lt_ui_outline_width);
        if (outline > 0) {
            drawable.setStroke(outline, context.getColor(R.color.lt_ui_outline));
        }
    }
}
