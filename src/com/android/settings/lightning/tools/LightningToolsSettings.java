/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lightning.tools;

import android.app.settings.SettingsEnums;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.TwoStatePreference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;

import java.util.ArrayList;
import java.util.List;

public class LightningToolsSettings extends DashboardFragment {
    private static final String TAG = "LightningToolsSettings";
    private static final String[] SWITCHES = {
        "lightning_floating_window", "screenshot_capture_tools",
        "quick_ball_enabled", "battery_saver_home_enabled"
    };
    private static final String[] ACTION_KEYS = {
        "action_key_volume_up", "action_key_volume_down"
    };

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.lightning_tools;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        final ContentResolver resolver = getContext().getContentResolver();
        for (String key : SWITCHES) {
            final TwoStatePreference preference = findPreference(key);
            preference.setChecked(Settings.Secure.getInt(resolver, key,
                    "lightning_floating_window".equals(key) ? 1 : 0) == 1);
            preference.setOnPreferenceChangeListener((p, value) ->
                    Settings.Secure.putInt(resolver, key, (Boolean) value ? 1 : 0));
        }

        final List<CharSequence> labels = new ArrayList<>();
        final List<CharSequence> values = new ArrayList<>();
        labels.add(getString(R.string.lightning_action_key_off));
        values.add("");
        labels.add(getString(R.string.lightning_action_key_torch));
        values.add("torch");
        labels.add(getString(R.string.lightning_action_key_camera));
        values.add("camera");
        final PackageManager pm = getContext().getPackageManager();
        final List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        for (ResolveInfo app : apps) {
            labels.add(app.loadLabel(pm));
            values.add(new ComponentName(app.activityInfo.packageName, app.activityInfo.name)
                    .flattenToString());
        }

        for (String key : ACTION_KEYS) {
            final ListPreference preference = findPreference(key);
            preference.setEntries(labels.toArray(new CharSequence[0]));
            preference.setEntryValues(values.toArray(new CharSequence[0]));
            final String current = Settings.System.getString(resolver, key);
            preference.setValue(current == null ? "" : current);
            preference.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
            preference.setOnPreferenceChangeListener((Preference p, Object value) ->
                    Settings.System.putString(resolver, key, (String) value));
        }
    }
}
