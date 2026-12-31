/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.app.settings.SettingsEnums;
import android.app.usage.StorageStatsManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.os.storage.StorageManager;
import android.os.storage.VolumeInfo;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.widget.LightningPalette;
import com.android.settings.widget.LightningWaveDrawable;
import com.android.settingslib.fuelgauge.BatteryStatus;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class LightningStatusCards {

    private static final String TAG = "LightningStatusCards";

    private final FragmentActivity mActivity;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ExecutorService mExecutor;
    private View mAbout;
    private View mWifi;
    private View mBattery;
    private View mStorage;
    private View mBluetooth;
    private LightningWaveDrawable mWave;

    LightningStatusCards(FragmentActivity activity) {
        mActivity = activity;
    }

    void init() {
        mAbout = mActivity.findViewById(R.id.lt_card_about);
        mWifi = mActivity.findViewById(R.id.lt_card_wifi);
        mBattery = mActivity.findViewById(R.id.lt_card_battery);
        mStorage = mActivity.findViewById(R.id.lt_card_storage);
        mBluetooth = mActivity.findViewById(R.id.lt_card_bluetooth);
        if (mAbout == null || mWifi == null || mBattery == null || mStorage == null
                || mBluetooth == null) {
            return;
        }
        final float big = dp(32);
        final float small = dp(12);

        style(mAbout, R.color.lt_about, R.color.lt_about_on, R.color.lt_chip_scrim,
                new float[] {big, small, small, big}, R.drawable.ic_lt_smartphone);
        mAbout.getLayoutParams().width = Math.round(dp(210));
        style(mWifi, R.color.lt_network_accent, R.color.lt_network_on_accent, 0,
                new float[] {small, small, small, small}, R.drawable.ic_lt_wifi);
        style(mBattery, R.color.lt_battery, R.color.lt_battery_on, R.color.lt_chip_scrim,
                new float[] {small, small, small, small}, R.drawable.ic_lt_battery_charging_full);
        style(mStorage, R.color.lt_storage, R.color.lt_storage_on, R.color.lt_chip_scrim,
                new float[] {small, small, small, small}, R.drawable.ic_lt_storage);
        style(mBluetooth, R.color.lt_devices, R.color.lt_devices_on, R.color.lt_chip_scrim,
                new float[] {small, big, big, small}, R.drawable.ic_lt_bluetooth);

        final TextView batteryBig = mBattery.findViewById(R.id.lt_card_big);
        final TextView storageBig = mStorage.findViewById(R.id.lt_card_big);
        batteryBig.setTextSize(30);
        storageBig.setTextSize(30);
        batteryBig.setMaxLines(1);
        storageBig.setMaxLines(1);

        final ImageView wave = mBattery.findViewById(R.id.lt_card_wave);
        mWave = new LightningWaveDrawable(dp(4), dp(8),
                mActivity.getColor(R.color.lt_wave_track),
                mActivity.getColor(R.color.lt_battery_accent));
        wave.setImageDrawable(mWave);
        wave.setVisibility(View.VISIBLE);

        mAbout.setOnClickListener(v -> launch(
                "com.android.settings.deviceinfo.aboutphone.LightningAboutFragment",
                R.string.about_settings, null));
        mWifi.setOnClickListener(v -> mActivity.startActivity(
                new Intent(Settings.ACTION_WIFI_SETTINGS)
                        .setPackage(mActivity.getPackageName())));
        mBattery.setOnClickListener(v -> launch(
                "com.android.settings.fuelgauge.batteryusage.PowerUsageSummary",
                R.string.power_usage_summary_title, null));
        mStorage.setOnClickListener(v -> {
            final Bundle args = new Bundle();
            args.putString(VolumeInfo.EXTRA_VOLUME_ID, VolumeInfo.ID_PRIVATE_INTERNAL);
            launch("com.android.settings.deviceinfo.StorageDashboardFragment",
                    R.string.storage_settings, args);
        });
        mBluetooth.setOnClickListener(v -> launch(
                "com.android.settings.connecteddevice.ConnectedDeviceDashboardFragment",
                R.string.connected_devices_dashboard_title, null));

        bindAbout();
    }

    void refresh() {
        if (mAbout == null) {
            return;
        }
        bindWifi();
        bindBattery();
        bindBluetooth();
        bindStorage();
    }

    CharSequence glance() {
        if (mAbout == null) {
            return null;
        }
        return mActivity.getString(R.string.lt_tile_summary_join,
                ((TextView) mBattery.findViewById(R.id.lt_card_big)).getText(),
                ((TextView) mWifi.findViewById(R.id.lt_card_big)).getText());
    }

    void release() {
        if (mExecutor != null) {
            mExecutor.shutdownNow();
            mExecutor = null;
        }
        mHandler.removeCallbacksAndMessages(null);
    }

    private void style(View card, int bgRes, int fgRes, int chipRes, float[] radii,
            int iconRes) {
        final int fg = mActivity.getColor(fgRes);
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(mActivity.getColor(bgRes));
        LightningPalette.shape(mActivity, shape, LightningPalette.radii(
                radii[0], radii[1], radii[2], radii[3]));
        card.setBackground(new RippleDrawable(
                ColorStateList.valueOf(mActivity.getColor(R.color.lt_ripple)), shape, shape));
        card.setClipToOutline(true);

        final ImageView icon = card.findViewById(R.id.lt_card_icon);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(fg));

        final TextView chip = card.findViewById(R.id.lt_card_chip);
        final GradientDrawable chipShape = new GradientDrawable();
        chipShape.setCornerRadius(dp(12) * mActivity.getResources()
                .getFloat(R.dimen.lt_ui_corner_scale));
        chipShape.setColor(chipRes != 0 ? mActivity.getColor(chipRes) : 0x38FFFFFF);
        chip.setBackground(chipShape);
        chip.setTextColor(fg);
        ((TextView) card.findViewById(R.id.lt_card_big)).setTextColor(fg);
        ((TextView) card.findViewById(R.id.lt_card_small)).setTextColor(fg);
    }

    private void setTexts(View card, CharSequence chip, CharSequence big, CharSequence small) {
        final TextView chipView = card.findViewById(R.id.lt_card_chip);
        chipView.setText(chip);
        chipView.setVisibility(TextUtils.isEmpty(chip) ? View.GONE : View.VISIBLE);
        ((TextView) card.findViewById(R.id.lt_card_big)).setText(big);
        ((TextView) card.findViewById(R.id.lt_card_small)).setText(small);
        card.setContentDescription(TextUtils.concat(big, ", ", small));
    }

    private void bindAbout() {
        final String version = SystemProperties.get("ro.lightning.version.base", "");
        final String chip = TextUtils.isEmpty(version)
                ? mActivity.getString(R.string.lt_home_kicker)
                : mActivity.getString(R.string.lt_card_about_chip, version);
        String name = Settings.Global.getString(mActivity.getContentResolver(),
                Settings.Global.DEVICE_NAME);
        if (TextUtils.isEmpty(name)) {
            name = SystemProperties.get("ro.lightning.device.name", "");
        }
        if (TextUtils.isEmpty(name)) {
            name = Build.MODEL;
        }
        setTexts(mAbout, chip, name, mActivity.getString(R.string.lt_card_about_small,
                Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY, patchDate()));
    }

    private String patchDate() {
        final String raw = Build.VERSION.SECURITY_PATCH;
        if (TextUtils.isEmpty(raw)) {
            return "";
        }
        try {
            final Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw);
            if (date != null) {
                final Locale locale = Locale.getDefault();
                return new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "dMMM"),
                        locale).format(date);
            }
        } catch (ParseException e) {
            Log.w(TAG, "Unable to parse the security patch date", e);
        }
        return raw;
    }

    private void bindWifi() {
        final WifiManager wifi = mActivity.getSystemService(WifiManager.class);
        final boolean enabled = wifi != null && wifi.isWifiEnabled();
        String ssid = null;
        if (enabled) {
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
        final ImageView icon = mWifi.findViewById(R.id.lt_card_icon);
        icon.setImageResource(enabled ? R.drawable.ic_lt_wifi : R.drawable.ic_lt_wifi_off);
        final String big = !enabled ? mActivity.getString(R.string.lt_card_off)
                : TextUtils.isEmpty(ssid)
                        ? mActivity.getString(R.string.lt_card_wifi_disconnected) : ssid;
        setTexts(mWifi, mActivity.getString(enabled ? R.string.lt_card_on : R.string.lt_card_off),
                big, mActivity.getString(R.string.lt_card_wifi_small));
    }

    private void bindBattery() {
        final Intent intent = mActivity.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) {
            return;
        }
        final int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        final int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        final int percent = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : 0;
        final boolean plugged = BatteryStatus.isPluggedIn(intent);
        final boolean charged = BatteryStatus.isCharged(intent);
        final String chip;
        final String small;
        if (plugged && charged) {
            chip = mActivity.getString(R.string.lt_card_battery_full);
            small = mActivity.getString(R.string.lt_card_battery_charged);
        } else if (plugged) {
            chip = mActivity.getString(R.string.lt_card_battery_charging);
            final int speed = BatteryStatus.getChargingSpeed(mActivity, intent);
            small = mActivity.getString(speed == BatteryStatus.CHARGING_SLOWLY
                    ? R.string.lt_card_battery_charging_slowly
                    : speed == BatteryStatus.CHARGING_FAST
                            ? R.string.lt_card_battery_charging_rapidly
                            : R.string.lt_card_battery_charging);
        } else {
            chip = mActivity.getString(R.string.lt_card_battery_discharging);
            small = mActivity.getString(R.string.lt_card_battery_on_battery);
        }
        final ImageView icon = mBattery.findViewById(R.id.lt_card_icon);
        icon.setImageResource(plugged ? R.drawable.ic_lt_battery_charging_full
                : R.drawable.ic_lt_battery_full);
        setTexts(mBattery, chip, percent + "%", small);
        mWave.setFraction(percent / 100f);
    }

    private void bindBluetooth() {
        final BluetoothManager manager = mActivity.getSystemService(BluetoothManager.class);
        final BluetoothAdapter adapter = manager != null ? manager.getAdapter() : null;
        final boolean enabled = adapter != null && adapter.isEnabled();
        String connected = null;
        if (enabled) {
            try {
                final Set<BluetoothDevice> devices = adapter.getBondedDevices();
                if (devices != null) {
                    for (BluetoothDevice device : devices) {
                        if (device.isConnected()) {
                            connected = device.getAlias();
                            break;
                        }
                    }
                }
            } catch (SecurityException e) {
                Log.w(TAG, "Unable to read Bluetooth devices", e);
            }
        }
        final String small = !enabled ? mActivity.getString(R.string.lt_card_bluetooth_off)
                : TextUtils.isEmpty(connected)
                        ? mActivity.getString(R.string.lt_card_bluetooth_disconnected)
                        : connected;
        setTexts(mBluetooth, mActivity.getString(enabled ? R.string.lt_card_on
                : R.string.lt_card_off),
                mActivity.getString(R.string.lt_card_bluetooth_title), small);
    }

    private void bindStorage() {
        if (mExecutor == null) {
            mExecutor = Executors.newSingleThreadExecutor();
        }
        final Context context = mActivity.getApplicationContext();
        mExecutor.execute(() -> {
            final StorageStatsManager stats = context.getSystemService(StorageStatsManager.class);
            long total;
            long free;
            try {
                total = stats.getTotalBytes(StorageManager.UUID_DEFAULT);
                free = stats.getFreeBytes(StorageManager.UUID_DEFAULT);
            } catch (IOException e) {
                Log.w(TAG, "Unable to read storage stats", e);
                return;
            }
            final long used = Math.max(0, total - free);
            final int percent = total > 0 ? Math.round(used * 100f / total) : 0;
            final String usedText = Formatter.formatShortFileSize(context, used);
            final String totalText = Formatter.formatShortFileSize(context, total);
            mHandler.post(() -> setTexts(mStorage, percent + "%", usedText,
                    mActivity.getString(R.string.lt_card_storage_small, totalText)));
        });
    }

    private void launch(String fragment, int titleRes, Bundle args) {
        final SubSettingLauncher launcher = new SubSettingLauncher(mActivity)
                .setDestination(fragment)
                .setTitleRes(titleRes)
                .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE);
        if (args != null) {
            launcher.setArguments(args);
        }
        launcher.launch();
    }

    private float dp(float value) {
        return value * mActivity.getResources().getDisplayMetrics().density;
    }
}
