/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import com.android.settings.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class LightningHomeShortcuts {

    static final class Shortcut {
        final int icon;
        final int title;
        final String action;

        private Shortcut(int icon, int title, String action) {
            this.icon = icon;
            this.title = title;
            this.action = action;
        }
    }

    private static final Map<String, List<Shortcut>> SHORTCUTS = new HashMap<>();

    static {
        put(LightningHomeStage.NETWORK,
                of(R.drawable.ic_lt_wifi, R.string.wifi_settings,
                        "android.settings.WIFI_SETTINGS"),
                of(R.drawable.ic_lt_signal_cellular_alt, R.string.lt_stage_mobile_data,
                        "android.settings.NETWORK_OPERATOR_SETTINGS"),
                of(R.drawable.ic_lt_wifi_tethering, R.string.tether_settings_title_all,
                        "android.settings.TETHER_SETTINGS"),
                of(R.drawable.ic_lt_sim_card, R.string.sim_category_title,
                        "android.settings.MANAGE_ALL_SIM_PROFILES_SETTINGS"),
                of(R.drawable.ic_lt_key, R.string.vpn_settings_title,
                        "android.settings.VPN_SETTINGS"));
        put(LightningHomeStage.DEVICES,
                of(R.drawable.ic_lt_bluetooth, R.string.bluetooth_settings_title,
                        "android.settings.BLUETOOTH_SETTINGS"),
                of(R.drawable.ic_lt_add, R.string.bluetooth_pairing_pref_title,
                        "android.settings.BLUETOOTH_PAIRING_SETTINGS"),
                of(R.drawable.ic_lt_cast, R.string.lt_stage_cast,
                        "android.settings.CAST_SETTINGS"),
                of(R.drawable.ic_lt_usb, R.string.usb_pref, null),
                of(R.drawable.ic_lt_tune, R.string.connected_device_connections_title, null));
        put(LightningHomeStage.APPS,
                of(R.drawable.ic_lt_apps, R.string.lt_stage_all_apps,
                        "android.settings.MANAGE_ALL_APPLICATIONS_SETTINGS"),
                of(R.drawable.ic_lt_star, R.string.app_default_dashboard_title,
                        "android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
                of(R.drawable.ic_lt_key, R.string.special_access, null),
                of(R.drawable.ic_lt_auto_delete, R.string.unused_apps, null));
        put(LightningHomeStage.DISPLAY,
                of(R.drawable.ic_lt_brightness_6, R.string.brightness, null),
                of(R.drawable.ic_lt_dark_mode, R.string.dark_ui_mode,
                        "android.settings.DARK_THEME_SETTINGS"),
                of(R.drawable.ic_lt_nightlight, R.string.night_display_title,
                        "android.settings.NIGHT_DISPLAY_SETTINGS"),
                of(R.drawable.ic_lt_format_size, R.string.screen_zoom_title, null),
                of(R.drawable.ic_lt_timer, R.string.screen_timeout, null));
        put(LightningHomeStage.SOUND,
                of(R.drawable.ic_lt_music_note, R.string.media_volume_option_title, null),
                of(R.drawable.ic_lt_ring_volume, R.string.ringtone_title, null),
                of(R.drawable.ic_lt_notifications_active,
                        R.string.notification_ringtone_title, null),
                of(R.drawable.ic_lt_vibration,
                        R.string.accessibility_vibration_settings_title, null));
        put(LightningHomeStage.BATTERY,
                of(R.drawable.ic_lt_bar_chart, R.string.advanced_battery_title,
                        "android.intent.action.POWER_USAGE_SUMMARY"),
                of(R.drawable.ic_lt_energy_savings_leaf, R.string.battery_saver,
                        "android.settings.BATTERY_SAVER_SETTINGS"),
                of(R.drawable.ic_lt_electrical_services, R.string.lt_stage_charging_control,
                        null));
        put(LightningHomeStage.WALLPAPER,
                of(R.drawable.ic_lt_palette, R.string.wallpaper_settings_title, null));
        put(LightningHomeStage.THUNDERBOLT,
                of(R.drawable.ic_lt_palette, R.string.lt_stage_themes, null),
                of(R.drawable.ic_lt_lock, R.string.lt_stage_lock_screen, null),
                of(R.drawable.ic_lt_tune, R.string.lt_stage_quick_settings, null));
        put(LightningHomeStage.STORAGE,
                of(R.drawable.ic_lt_storage, R.string.storage_settings,
                        "android.settings.INTERNAL_STORAGE_SETTINGS"),
                of(R.drawable.ic_lt_apps, R.string.storage_apps, null));
        final Shortcut[] security = {
                of(R.drawable.ic_lt_lock, R.string.unlock_set_unlock_launch_picker_title, null),
                of(R.drawable.ic_lt_fingerprint,
                        R.string.security_settings_fingerprint_preference_title, null),
        };
        put(LightningHomeStage.SECURITY, security);
        put(LightningHomeStage.SAFETY_CENTER, security);
        put(LightningHomeStage.SYSTEM,
                of(R.drawable.ic_lt_travel_explore, R.string.language_settings,
                        "android.settings.LOCALE_SETTINGS"),
                of(R.drawable.ic_lt_touch_app, R.string.gesture_preference_title, null),
                of(R.drawable.ic_lt_history, R.string.date_and_time,
                        "android.settings.DATE_SETTINGS"),
                of(R.drawable.ic_lt_cloud, R.string.system_update_settings_list_item_title,
                        "android.settings.SYSTEM_UPDATE_SETTINGS"),
                of(R.drawable.ic_lt_build, R.string.reset_dashboard_title, null));
        put(LightningHomeStage.ABOUT,
                of(R.drawable.ic_lt_smartphone,
                        R.string.my_device_info_device_name_preference_title,
                        "android.settings.DEVICE_INFO_SETTINGS"));
        put(LightningHomeStage.NOTIFICATIONS,
                of(R.drawable.ic_lt_history, R.string.notification_history_title,
                        "android.settings.NOTIFICATION_HISTORY"),
                of(R.drawable.ic_lt_bubble_chart, R.string.notification_bubbles_title, null));
        put(LightningHomeStage.MODES,
                of(R.drawable.ic_lt_do_not_disturb_on, R.string.zen_mode_settings_title,
                        "android.settings.ZEN_MODE_SETTINGS"));
        put(LightningHomeStage.PRIVACY,
                of(R.drawable.ic_lt_dashboard, R.string.lt_stage_privacy_dashboard, null),
                of(R.drawable.ic_lt_verified_user, R.string.app_permissions, null));
        put(LightningHomeStage.LOCATION,
                of(R.drawable.ic_lt_location_on, R.string.location_settings_title,
                        "android.settings.LOCATION_SOURCE_SETTINGS"));
        put(LightningHomeStage.EMERGENCY,
                of(R.drawable.ic_lt_sos, R.string.emergency_settings_preference_title, null));
        final Shortcut[] accounts = {
                of(R.drawable.ic_lt_key, R.string.autofill_app, null),
                of(R.drawable.ic_lt_person, R.string.add_account_label,
                        "android.settings.ADD_ACCOUNT_SETTINGS"),
        };
        put(LightningHomeStage.ACCOUNTS, accounts);
        put(LightningHomeStage.ACCOUNTS_BACKUP, accounts);
        put(LightningHomeStage.ACCESSIBILITY,
                of(R.drawable.ic_lt_search, R.string.accessibility_screen_magnification_title,
                        null),
                of(R.drawable.ic_lt_summarize, R.string.accessibility_captioning_title,
                        "android.settings.CAPTIONING_SETTINGS"),
                of(R.drawable.ic_lt_touch_app,
                        R.string.accessibility_long_press_timeout_preference_title, null));
    }

    private static Shortcut of(int icon, int title, String action) {
        return new Shortcut(icon, title, action);
    }

    private static void put(String key, Shortcut... shortcuts) {
        SHORTCUTS.put(key, Arrays.asList(shortcuts));
    }

    static List<Shortcut> of(String key, int limit) {
        final List<Shortcut> shortcuts = SHORTCUTS.getOrDefault(key, Collections.emptyList());
        return shortcuts.subList(0, Math.min(limit, shortcuts.size()));
    }

    private LightningHomeShortcuts() {}
}
