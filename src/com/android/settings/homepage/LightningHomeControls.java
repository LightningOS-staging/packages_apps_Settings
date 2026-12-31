/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MAX;
import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MIN;
import static com.android.settingslib.display.BrightnessUtils.convertGammaToLinearFloat;
import static com.android.settingslib.display.BrightnessUtils.convertLinearToGammaFloat;
import static com.android.settingslib.fuelgauge.BatterySaverLogging.SAVER_ENABLED_UNKNOWN;

import android.app.UiModeManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.res.Configuration;
import android.hardware.display.BrightnessInfo;
import android.hardware.display.ColorDisplayManager;
import android.hardware.display.DisplayManager;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.TetheringManager;
import android.net.wifi.WifiManager;
import android.os.PowerManager;
import android.os.UserHandle;
import android.os.UserManager;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.Display;

import com.android.settings.R;
import com.android.settingslib.fuelgauge.BatterySaverUtils;

import java.util.function.IntConsumer;
import java.util.function.Predicate;

import lineageos.health.HealthInterface;

final class LightningHomeControls {

    private static final String TAG = "LightningHomeControls";

    static final class Toggle {
        final int title;
        final int icon;
        final boolean on;
        private final Predicate<Boolean> mAction;

        private Toggle(int title, int icon, boolean on, Predicate<Boolean> action) {
            this.title = title;
            this.icon = icon;
            this.on = on;
            mAction = action;
        }

        boolean set(boolean enabled) {
            try {
                return mAction.test(enabled);
            } catch (RuntimeException e) {
                Log.w(TAG, "Unable to change the setting", e);
                return false;
            }
        }
    }

    static final class Slider {
        final int title;
        final int min;
        final int max;
        final int value;
        final boolean enabled;
        private final IntConsumer mAction;

        private Slider(int title, int min, int max, int value, boolean enabled,
                IntConsumer action) {
            this.title = title;
            this.min = min;
            this.max = max;
            this.value = value;
            this.enabled = enabled;
            mAction = action;
        }

        void set(int progress) {
            try {
                mAction.accept(progress);
            } catch (RuntimeException e) {
                Log.w(TAG, "Unable to change the level", e);
            }
        }
    }

    private final Context mContext;

    LightningHomeControls(Context context) {
        mContext = context;
    }

    private boolean restricted(String... restrictions) {
        final UserManager users = mContext.getSystemService(UserManager.class);
        for (String restriction : restrictions) {
            if (users.hasUserRestriction(restriction)) {
                return true;
            }
        }
        return false;
    }

    Toggle wifi() {
        final WifiManager wifi = mContext.getSystemService(WifiManager.class);
        if (wifi == null) {
            return null;
        }
        return new Toggle(R.string.lt_card_wifi_small, R.drawable.ic_lt_wifi,
                wifi.isWifiEnabled(), on -> !restricted(UserManager.DISALLOW_CHANGE_WIFI_STATE,
                        UserManager.DISALLOW_CONFIG_WIFI) && wifi.setWifiEnabled(on));
    }

    Toggle mobileData() {
        final TelephonyManager telephony = mContext.getSystemService(TelephonyManager.class);
        final int subscription = SubscriptionManager.getDefaultDataSubscriptionId();
        if (telephony == null || !SubscriptionManager.isValidSubscriptionId(subscription)) {
            return null;
        }
        final TelephonyManager data = telephony.createForSubscriptionId(subscription);
        return new Toggle(R.string.lt_stage_data, R.drawable.ic_lt_signal_cellular_alt,
                data.isDataEnabled(), on -> {
                    if (restricted(UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS)) {
                        return false;
                    }
                    data.setDataEnabled(on);
                    return true;
                });
    }

    Toggle hotspot() {
        final WifiManager wifi = mContext.getSystemService(WifiManager.class);
        final TetheringManager tethering = mContext.getSystemService(TetheringManager.class);
        if (wifi == null || tethering == null) {
            return null;
        }
        return new Toggle(R.string.lt_stage_hotspot, R.drawable.ic_lt_wifi_tethering,
                wifi.isWifiApEnabled(), on -> {
                    if (restricted(UserManager.DISALLOW_CONFIG_TETHERING)) {
                        return false;
                    }
                    if (on) {
                        tethering.startTethering(new TetheringManager.TetheringRequest.Builder(
                                TetheringManager.TETHERING_WIFI).build(),
                                mContext.getMainExecutor(),
                                new TetheringManager.StartTetheringCallback() {});
                    } else {
                        tethering.stopTethering(TetheringManager.TETHERING_WIFI);
                    }
                    return true;
                });
    }

    Toggle bluetooth() {
        final BluetoothManager manager = mContext.getSystemService(BluetoothManager.class);
        final BluetoothAdapter adapter = manager != null ? manager.getAdapter() : null;
        if (adapter == null) {
            return null;
        }
        return new Toggle(R.string.lt_card_bluetooth_title, R.drawable.ic_lt_bluetooth,
                adapter.isEnabled(), on -> !restricted(UserManager.DISALLOW_BLUETOOTH,
                        UserManager.DISALLOW_CONFIG_BLUETOOTH)
                        && (on ? adapter.enable() : adapter.disable()));
    }

    Toggle darkTheme() {
        final UiModeManager modes = mContext.getSystemService(UiModeManager.class);
        final boolean night = (mContext.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return new Toggle(R.string.lt_chip_dark_theme, R.drawable.ic_lt_dark_mode, night,
                on -> modes.setNightModeActivated(on));
    }

    Toggle nightLight() {
        if (!ColorDisplayManager.isNightDisplayAvailable(mContext)) {
            return null;
        }
        final ColorDisplayManager display =
                mContext.getSystemService(ColorDisplayManager.class);
        return new Toggle(R.string.night_display_title, R.drawable.ic_lt_nightlight,
                display.isNightDisplayActivated(), display::setNightDisplayActivated);
    }

    Toggle batterySaver() {
        final PowerManager power = mContext.getSystemService(PowerManager.class);
        return new Toggle(R.string.lt_stage_saver, R.drawable.ic_lt_energy_savings_leaf,
                power.isPowerSaveMode(), on -> BatterySaverUtils.setPowerSaveMode(
                        mContext, on, true, SAVER_ENABLED_UNKNOWN));
    }

    Toggle chargingControl() {
        if (!HealthInterface.isChargingControlSupported(mContext)) {
            return null;
        }
        final HealthInterface health = HealthInterface.getInstance(mContext);
        return new Toggle(R.string.lt_stage_charging_control,
                R.drawable.ic_lt_electrical_services, health.getEnabled(), health::setEnabled);
    }

    Toggle location() {
        final LocationManager location = mContext.getSystemService(LocationManager.class);
        if (location == null) {
            return null;
        }
        return new Toggle(R.string.location_settings_title, R.drawable.ic_lt_location_on,
                location.isLocationEnabled(), on -> {
                    if (restricted(UserManager.DISALLOW_CONFIG_LOCATION,
                            UserManager.DISALLOW_SHARE_LOCATION)) {
                        return false;
                    }
                    location.setLocationEnabledForUser(on,
                            UserHandle.of(UserHandle.myUserId()));
                    return true;
                });
    }

    Slider brightness() {
        final Display display = mContext.getDisplay();
        final DisplayManager manager = mContext.getSystemService(DisplayManager.class);
        final BrightnessInfo info = display != null ? display.getBrightnessInfo() : null;
        if (info == null) {
            return null;
        }
        final float min = info.brightnessMinimum;
        final float max = info.brightnessMaximum;
        return new Slider(R.string.brightness, GAMMA_SPACE_MIN, GAMMA_SPACE_MAX,
                convertLinearToGammaFloat(info.brightness, min, max),
                !restricted(UserManager.DISALLOW_CONFIG_BRIGHTNESS),
                value -> manager.setBrightness(display.getDisplayId(),
                        convertGammaToLinearFloat(value, min, max)));
    }

    Slider mediaVolume() {
        final AudioManager audio = mContext.getSystemService(AudioManager.class);
        if (audio == null) {
            return null;
        }
        return new Slider(R.string.media_volume_option_title,
                audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                !restricted(UserManager.DISALLOW_ADJUST_VOLUME),
                value -> audio.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0));
    }
}
