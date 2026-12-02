/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;

import com.lightning.thunderbolt.ThunderboltPages;

import java.util.HashMap;
import java.util.Map;

public final class LightningPages {

    public interface Extension {
        void prepare(PreferenceScreen screen, Page page);

        void maintain(PreferenceScreen screen, Page page);

        void build(Context context, Page page, PreferenceScreen screen, ViewGroup container);
    }

    public static final class Page {
        public final String id;
        public final LightningPalette.Tone tone;
        public final int shape;
        public final int icon;
        public final int title;
        public final int summary;
        public final int kicker;
        @Nullable
        public final Extension extension;

        Page(String id, LightningPalette.Tone tone, int shape, int icon, int title,
                int summary, int kicker) {
            this(id, tone, shape, icon, title, summary, kicker, null);
        }

        public Page(String id, LightningPalette.Tone tone, int shape, int icon, int title,
                int summary, int kicker, @Nullable Extension extension) {
            this.id = id;
            this.kicker = kicker;
            this.extension = extension;
            this.tone = tone;
            this.shape = shape;
            this.icon = icon;
            this.title = title;
            this.summary = summary;
        }
    }

    private static final Map<String, Page> PAGES = new HashMap<>();
    private static final Map<LightningPalette.Tone, String> ID = new HashMap<>();

    static {
        ID.put(LightningPalette.NETWORK, "network");
        ID.put(LightningPalette.DEVICES, "devices");
        ID.put(LightningPalette.APPS, "apps");
        ID.put(LightningPalette.NOTIFICATIONS, "notifications");
        ID.put(LightningPalette.SOUND, "sound");
        ID.put(LightningPalette.MODES, "modes");
        ID.put(LightningPalette.DISPLAY, "display");
        ID.put(LightningPalette.STORAGE, "storage");
        ID.put(LightningPalette.BATTERY, "battery");
        ID.put(LightningPalette.SYSTEM, "system");
        ID.put(LightningPalette.SECURITY, "security");
        ID.put(LightningPalette.LOCATION, "location");
        ID.put(LightningPalette.PASSWORDS, "passwords");
        ID.put(LightningPalette.ACCOUNTS, "accounts");
        ID.put(LightningPalette.SAFETY, "safety");
        ID.put(LightningPalette.ACCESSIBILITY, "accessibility");
    }

    static {
        put("com.android.settings.network.NetworkDashboardFragment", LightningPalette.NETWORK,
                R.drawable.lt_shape_cookie, R.drawable.ic_lt_wifi,
                R.string.lt_page_network_title, R.string.lt_page_network_sub);
        put("com.android.settings.connecteddevice.ConnectedDeviceDashboardFragment",
                LightningPalette.DEVICES, R.drawable.lt_shape_clover, R.drawable.ic_lt_devices,
                R.string.lt_page_devices_title, R.string.lt_page_devices_sub);
        put("com.android.settings.applications.AppDashboardFragment", LightningPalette.APPS,
                R.drawable.lt_shape_sunny, R.drawable.ic_lt_apps,
                R.string.lt_page_apps_title, R.string.lt_page_apps_sub);
        put("com.android.settings.notification.ConfigureNotificationSettings",
                LightningPalette.NOTIFICATIONS, R.drawable.lt_shape_pill,
                R.drawable.ic_lt_notifications, R.string.lt_page_notifications_title,
                R.string.lt_page_notifications_sub);
        put("com.android.settings.notification.SoundSettings", LightningPalette.SOUND,
                R.drawable.lt_shape_cookie, R.drawable.ic_lt_volume_up,
                R.string.lt_page_sound_title, R.string.lt_page_sound_sub);
        put("com.android.settings.notification.modes.ZenModesListFragment",
                LightningPalette.MODES, R.drawable.lt_shape_squircle,
                R.drawable.ic_lt_do_not_disturb_on, R.string.lt_page_modes_title,
                R.string.lt_page_modes_sub);
        put("com.android.settings.DisplaySettings", LightningPalette.DISPLAY,
                R.drawable.lt_shape_sunny, R.drawable.ic_lt_brightness_6,
                R.string.lt_page_display_title, R.string.lt_page_display_sub);
        put("com.android.settings.deviceinfo.StorageDashboardFragment", LightningPalette.STORAGE,
                R.drawable.lt_shape_pill, R.drawable.ic_lt_storage,
                R.string.lt_page_storage_title, R.string.lt_page_storage_sub);
        put("com.android.settings.fuelgauge.batteryusage.PowerUsageSummary",
                LightningPalette.BATTERY, R.drawable.lt_shape_squircle,
                R.drawable.ic_lt_battery_charging_full, R.string.lt_page_battery_title,
                R.string.lt_page_battery_sub);
        put("com.android.settings.system.SystemDashboardFragment", LightningPalette.SYSTEM,
                R.drawable.lt_shape_gem, R.drawable.ic_lt_settings,
                R.string.lt_page_system_title, R.string.lt_page_system_sub);
        put("com.android.settings.security.SecuritySettings", LightningPalette.SECURITY,
                R.drawable.lt_shape_squircle, R.drawable.ic_lt_shield,
                R.string.lt_page_security_title, R.string.lt_page_security_sub);
        put("com.android.settings.location.LocationSettings", LightningPalette.LOCATION,
                R.drawable.lt_shape_pill, R.drawable.ic_lt_location_on,
                R.string.lt_page_location_title, R.string.lt_page_location_sub);
        put("com.android.settings.accounts.AccountDashboardFragment",
                LightningPalette.PASSWORDS, R.drawable.lt_shape_gem, R.drawable.ic_lt_key,
                R.string.lt_page_passwords_title, R.string.lt_page_passwords_sub);
        put("com.android.settings.backup.AccountsAndBackupDashboardFragment",
                LightningPalette.ACCOUNTS, R.drawable.lt_shape_cookie,
                R.drawable.ic_lt_manage_accounts, R.string.lt_page_accounts_title,
                R.string.lt_page_accounts_sub);
        put("com.android.settings.emergency.EmergencyDashboardFragment", LightningPalette.SAFETY,
                R.drawable.lt_shape_sunny, R.drawable.ic_lt_emergency,
                R.string.lt_page_safety_title, R.string.lt_page_safety_sub);
        put("com.android.settings.accessibility.AccessibilitySettings",
                LightningPalette.ACCESSIBILITY, R.drawable.lt_shape_clover,
                R.drawable.ic_lt_accessibility_new, R.string.lt_page_accessibility_title,
                R.string.lt_page_accessibility_sub);
    }

    static {
        put("about", "com.android.settings.deviceinfo.aboutphone.LightningAboutFragment",
                LightningPalette.ABOUT, R.drawable.lt_shape_cookie, R.drawable.ic_lt_smartphone,
                R.string.lt_about_title, R.string.lt_about_sub, R.string.lt_about_kicker);
        put("moreinfo", "com.android.settings.deviceinfo.aboutphone.MyDeviceInfoFragment",
                LightningPalette.ABOUT, R.drawable.lt_shape_clover, R.drawable.ic_lt_info,
                R.string.lt_moreinfo_title, R.string.lt_moreinfo_sub,
                R.string.lt_moreinfo_kicker);
    }

    static {
        ThunderboltPages.registerAll();
    }

    private static LightningPalette.Tone sLastTone = LightningPalette.SYSTEM;

    private LightningPages() {}

    static void setLastPage(Page page) {
        sLastTone = page.tone;
    }

    static Page subPage() {
        return new Page("sub", sLastTone, R.drawable.lt_shape_squircle, 0, 0, 0,
                R.string.lt_page_kicker);
    }

    private static void put(String fragment, LightningPalette.Tone tone, int shape, int icon,
            int title, int summary) {
        final String id = ID.get(tone);
        PAGES.put(fragment, new Page(id != null ? id : "", tone, shape, icon, title, summary,
                R.string.lt_page_kicker));
    }

    private static void put(String id, String fragment, LightningPalette.Tone tone, int shape,
            int icon, int title, int summary, int kicker) {
        PAGES.put(fragment, new Page(id, tone, shape, icon, title, summary, kicker));
    }

    public static void register(String fragment, Page page) {
        PAGES.put(fragment, page);
    }

    @Nullable
    public static Page forFragment(@Nullable String fragment) {
        return fragment != null ? PAGES.get(fragment) : null;
    }
}
