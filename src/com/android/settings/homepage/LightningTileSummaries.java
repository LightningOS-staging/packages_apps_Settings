/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MAX;
import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MIN;
import static com.android.settingslib.display.BrightnessUtils.convertLinearToGammaFloat;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.display.BrightnessInfo;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.text.TextUtils;
import android.util.Log;
import android.view.Display;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.android.settings.R;
import com.android.settings.widget.HomeTilePreference;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class LightningTileSummaries {

    private static final String TAG = "LightningTileSummaries";
    private static final long DAY = 24L * 60 * 60 * 1000;

    private final PreferenceFragmentCompat mFragment;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ExecutorService mExecutor;

    LightningTileSummaries(PreferenceFragmentCompat fragment) {
        mFragment = fragment;
    }

    void refresh() {
        final Context context = mFragment.getContext();
        if (context == null) {
            return;
        }
        set("top_level_network", network(context));
        set("top_level_connected_devices", devices(context));
        set("top_level_display", display(context));
        if (mExecutor == null) {
            mExecutor = Executors.newSingleThreadExecutor();
        }
        final Context app = context.getApplicationContext();
        mExecutor.execute(() -> {
            final String apps = apps(app);
            final String sound = sound(app);
            mHandler.post(() -> {
                set("top_level_apps", apps);
                set("top_level_sound", sound);
            });
        });
    }

    void release() {
        if (mExecutor != null) {
            mExecutor.shutdownNow();
            mExecutor = null;
        }
        mHandler.removeCallbacksAndMessages(null);
    }

    private void set(String key, CharSequence summary) {
        final Preference preference = mFragment.findPreference(key);
        if (preference instanceof HomeTilePreference) {
            ((HomeTilePreference) preference).setLiveSummary(summary);
        }
    }

    private static String join(Context context, String first, String second) {
        if (TextUtils.isEmpty(first)) {
            return second;
        }
        if (TextUtils.isEmpty(second)) {
            return first;
        }
        return context.getString(R.string.lt_tile_summary_join, first, second);
    }

    private static String network(Context context) {
        String ssid = null;
        final WifiManager wifi = context.getSystemService(WifiManager.class);
        if (wifi != null && wifi.isWifiEnabled()) {
            final WifiInfo info = wifi.getConnectionInfo();
            if (info != null && info.getNetworkId() != -1) {
                ssid = info.getSSID();
                if (WifiManager.UNKNOWN_SSID.equals(ssid)) {
                    ssid = null;
                } else if (ssid != null && ssid.length() > 1 && ssid.startsWith("\"")
                        && ssid.endsWith("\"")) {
                    ssid = ssid.substring(1, ssid.length() - 1);
                }
            }
        }
        String carrier = null;
        final SubscriptionManager subscriptions =
                context.getSystemService(SubscriptionManager.class);
        if (subscriptions != null) {
            try {
                final SubscriptionInfo info = subscriptions.getActiveSubscriptionInfo(
                        SubscriptionManager.getDefaultDataSubscriptionId());
                if (info != null && info.getDisplayName() != null) {
                    carrier = info.getDisplayName().toString();
                }
            } catch (SecurityException e) {
                Log.w(TAG, "Unable to read the mobile network", e);
            }
        }
        return join(context, ssid, carrier);
    }

    private static String devices(Context context) {
        final BluetoothManager manager = context.getSystemService(BluetoothManager.class);
        final BluetoothAdapter adapter = manager != null ? manager.getAdapter() : null;
        if (adapter != null && adapter.isEnabled()) {
            try {
                final Set<BluetoothDevice> devices = adapter.getBondedDevices();
                if (devices != null) {
                    for (BluetoothDevice device : devices) {
                        if (device.isConnected()) {
                            return device.getAlias();
                        }
                    }
                }
            } catch (SecurityException e) {
                Log.w(TAG, "Unable to read Bluetooth devices", e);
            }
        }
        final Intent battery = context.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                == BatteryManager.BATTERY_PLUGGED_USB) {
            return context.getString(R.string.lt_tile_usb_charging);
        }
        return null;
    }

    private static String display(Context context) {
        final Display display = context.getDisplay();
        final BrightnessInfo info = display != null ? display.getBrightnessInfo() : null;
        if (info == null) {
            return null;
        }
        final int gamma = convertLinearToGammaFloat(info.brightness, info.brightnessMinimum,
                info.brightnessMaximum);
        final double fraction = Math.max(0d, Math.min(1d,
                (gamma - GAMMA_SPACE_MIN) / (double) (GAMMA_SPACE_MAX - GAMMA_SPACE_MIN)));
        return context.getString(R.string.lt_tile_brightness, (int) Math.round(fraction * 100));
    }

    private static String apps(Context context) {
        final PackageManager pm = context.getPackageManager();
        final Intent launcher = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER);
        final List<ResolveInfo> activities = pm.queryIntentActivities(launcher, 0);
        final Set<String> packages = new HashSet<>();
        for (ResolveInfo info : activities) {
            packages.add(info.activityInfo.packageName);
        }
        String recent = null;
        final UsageStatsManager usage = context.getSystemService(UsageStatsManager.class);
        if (usage != null) {
            final long now = System.currentTimeMillis();
            final List<UsageStats> stats = usage.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY, now - DAY, now);
            long latest = 0;
            String latestPackage = null;
            if (stats != null) {
                for (UsageStats stat : stats) {
                    final String name = stat.getPackageName();
                    if (stat.getLastTimeUsed() > latest && packages.contains(name)
                            && !context.getPackageName().equals(name)) {
                        latest = stat.getLastTimeUsed();
                        latestPackage = name;
                    }
                }
            }
            if (latestPackage != null) {
                try {
                    final ApplicationInfo info = pm.getApplicationInfo(latestPackage, 0);
                    recent = pm.getApplicationLabel(info).toString();
                } catch (PackageManager.NameNotFoundException e) {
                    Log.w(TAG, "Recent app is gone", e);
                }
            }
        }
        final String count = context.getResources().getQuantityString(R.plurals.lt_tile_apps,
                packages.size(), packages.size());
        return join(context, count, recent);
    }

    private static String sound(Context context) {
        final AudioManager audio = context.getSystemService(AudioManager.class);
        if (audio == null) {
            return null;
        }
        final String mode;
        switch (audio.getRingerMode()) {
            case AudioManager.RINGER_MODE_SILENT:
                mode = context.getString(R.string.lt_tile_sound_muted);
                break;
            case AudioManager.RINGER_MODE_VIBRATE:
                mode = context.getString(R.string.lt_tile_sound_vibrate);
                break;
            default:
                final int max = audio.getStreamMaxVolume(AudioManager.STREAM_RING);
                final int volume = audio.getStreamVolume(AudioManager.STREAM_RING);
                mode = context.getString(R.string.lt_tile_sound_ring,
                        max > 0 ? Math.round(volume * 100f / max) : 0);
                break;
        }
        String tone = null;
        try {
            final Uri uri = RingtoneManager.getActualDefaultRingtoneUri(context,
                    RingtoneManager.TYPE_RINGTONE);
            if (uri != null) {
                final Ringtone ringtone = RingtoneManager.getRingtone(context, uri);
                if (ringtone != null) {
                    tone = ringtone.getTitle(context);
                }
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to read the ringtone", e);
        }
        return join(context, mode, tone);
    }
}
