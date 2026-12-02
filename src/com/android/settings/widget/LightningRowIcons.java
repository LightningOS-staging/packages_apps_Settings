/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;

import com.android.settings.R;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class LightningRowIcons {

    private static final Map<String, Integer> ICONS = new HashMap<>();

    static {
        put(R.drawable.ic_lt_star, "Default apps");
        put(R.drawable.ic_lt_content_copy, "Cloned apps");
        put(R.drawable.ic_lt_sports_esports, "Game space");
        put(R.drawable.ic_lt_backup, "Local app backup and restore");
        put(R.drawable.ic_lt_view_sidebar, "Sidebar");
        put(R.drawable.ic_lt_contacts, "Contacts storage");
        put(R.drawable.ic_lt_auto_delete, "Unused apps");
        put(R.drawable.ic_lt_battery_charging_full, "App battery usage");
        put(R.drawable.ic_lt_key, "Special app access");
        put(R.drawable.ic_lt_cloud, "Cloud media settings");
        put(R.drawable.ic_lt_apps, "App notifications", "See all apps");
        put(R.drawable.ic_lt_history, "Notification history", "See all");
        put(R.drawable.ic_lt_summarize, "Notification summaries");
        put(R.drawable.ic_lt_inbox, "Notification organizer");
        put(R.drawable.ic_lt_forum, "Conversations");
        put(R.drawable.ic_lt_bubble_chart, "Bubbles");
        put(R.drawable.ic_lt_mark_chat_read, "Notification read, reply & control");
        put(R.drawable.ic_lt_lock, "Notifications on lock screen", "Lock screen");
        put(R.drawable.ic_lt_emoji_objects, "Notification light", "Battery light");
        put(R.drawable.ic_lt_timer, "Notification cooldown", "Screen timeout", "Uptime");
        put(R.drawable.ic_lt_flash_on, "Flash notifications");
        put(R.drawable.ic_lt_crisis_alert, "Wireless emergency alerts");
        put(R.drawable.ic_lt_visibility_off, "Hide silent notifications in status bar");
        put(R.drawable.ic_lt_snooze, "Allow notification snoozing");
        put(R.drawable.ic_lt_circle_notifications, "Notification dot on app icon");
        put(R.drawable.ic_lt_vibration, "Vibration & haptics");
        put(R.drawable.ic_lt_graphic_eq, "Ringtone vibration pattern");
        put(R.drawable.ic_lt_ring_volume, "Phone ringtone");
        put(R.drawable.ic_lt_notifications_active, "Default notification sound");
        put(R.drawable.ic_lt_alarm, "Default alarm sound");
        put(R.drawable.ic_lt_tune, "Per-app volume control", "Connection preferences",
                "Battery Manager");
        put(R.drawable.ic_lt_queue_music, "Multi audio focus");
        put(R.drawable.ic_lt_speaker, "Audio will play on");
        put(R.drawable.ic_lt_play_circle, "Media");
        put(R.drawable.ic_lt_notifications_off, "Shortcut to prevent ringing");
        put(R.drawable.ic_lt_brightness_6, "Brightness level");
        put(R.drawable.ic_lt_brightness_auto, "Adaptive brightness");
        put(R.drawable.ic_lt_brightness_low, "Extra dim");
        put(R.drawable.ic_lt_format_size, "Display size & text");
        put(R.drawable.ic_lt_aspect_ratio, "Smallest width");
        put(R.drawable.ic_lt_nights_stay, "Always-on display");
        put(R.drawable.ic_lt_sensors, "Prevent accidental wake-up");
        put(R.drawable.ic_lt_screen_rotation_alt, "Face down detection");
        put(R.drawable.ic_lt_tonality, "LiveDisplay");
        put(R.drawable.ic_lt_nightlight, "Night Light");
        put(R.drawable.ic_lt_palette, "Colors");
        put(R.drawable.ic_lt_dark_mode, "Dark theme");
        put(R.drawable.ic_lt_contrast, "Color contrast");
        put(R.drawable.ic_lt_screen_rotation, "Rotation settings", "Auto-rotate screen");
        put(R.drawable.ic_lt_bar_chart, "Battery usage");
        put(R.drawable.ic_lt_energy_savings_leaf, "Battery Saver");
        put(R.drawable.ic_lt_electrical_services, "Charging control");
        put(R.drawable.ic_lt_speed, "Charging speed");
        put(R.drawable.ic_lt_query_stats, "Battery stats");
        put(R.drawable.ic_lt_info, "Battery information");
        put(R.drawable.ic_lt_satellite_alt, "Use assisted GPS");
        put(R.drawable.ic_lt_location_on, "App location permissions");
        put(R.drawable.ic_lt_travel_explore, "Location services");
        put(R.drawable.ic_lt_smartphone, "Device name", "Model");
        put(R.drawable.ic_lt_sim_card, "Phone number 1", "Phone number 2", "Phone number",
                "SIM 1 status", "SIM 2 status", "SIM status");
        put(R.drawable.ic_lt_fingerprint, "IMEI 1", "IMEI 2", "IMEI", "EID");
        put(R.drawable.ic_lt_bedtime, "Deep sleep");
        put(R.drawable.ic_lt_lan, "IP address");
        put(R.drawable.ic_lt_wifi, "Wi-Fi MAC address");
        put(R.drawable.ic_lt_router, "Device Wi-Fi MAC address");
        put(R.drawable.ic_lt_bluetooth, "Bluetooth address");
        put(R.drawable.ic_lt_gavel, "Legal information");
        put(R.drawable.ic_lt_cell_tower, "Radio info");
        put(R.drawable.ic_lt_add, "Pair new device");
        put(R.drawable.ic_lt_usb, "USB");
    }

    private LightningRowIcons() {}

    private static void put(int icon, String... titles) {
        for (String title : titles) {
            ICONS.put(normalize(title), icon);
        }
    }

    private static String normalize(CharSequence title) {
        return title.toString().replace('‑', '-').replace('‐', '-')
                .trim().toLowerCase(Locale.ROOT);
    }

    static void apply(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            if (preference instanceof PreferenceGroup) {
                if (preference instanceof PreferenceCategory) {
                    apply((PreferenceGroup) preference);
                }
                continue;
            }
            if (preference.getIcon() != null || preference.getTitle() == null) {
                continue;
            }
            final Integer icon = ICONS.get(normalize(preference.getTitle()));
            if (icon != null) {
                preference.setIcon(icon);
            }
        }
    }
}
