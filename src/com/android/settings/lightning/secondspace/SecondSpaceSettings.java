/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lightning.secondspace;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.settings.SettingsEnums;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.UserInfo;
import android.os.Bundle;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.TwoStatePreference;

import com.android.internal.util.lightning.SecondSpace;
import com.android.internal.widget.LockPatternUtils;
import com.android.internal.widget.LockscreenCredential;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.password.ChooseLockSettingsHelper;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.utils.ThreadUtils;

@SearchIndexable
public class SecondSpaceSettings extends DashboardFragment {
    private static final String[] SETUP_WIZARDS = {
        "org.lineageos.setupwizard", "com.google.android.setupwizard"
    };
    private static final String TAG = "SecondSpaceSettings";
    private static final String KEY_CREATE = "second_space_create";
    private static final String KEY_SWITCH = "second_space_switch";
    private static final String KEY_SHORTCUT = "second_space_shortcut";
    private static final String KEY_CHIP = "second_space_chip";
    private static final String KEY_DELETE = "second_space_delete";
    private static final int REQUEST_CREATE = 1;
    private static final int REQUEST_DELETE = 2;
    private static final int MIN_PIN_LENGTH = 4;
    private static final long UNLOCK_TIMEOUT_MS = 30_000;
    private static final String ALIAS_TO_SPACE = ".lightning.secondspace.OpenSecondSpace";
    private static final String ALIAS_TO_MAIN = ".lightning.secondspace.OpenMainSpace";

    private LockPatternUtils mLockPatternUtils;
    private UserManager mUserManager;
    private boolean mBusy;

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.lightning_second_space;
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
        mLockPatternUtils = new LockPatternUtils(getContext());
        mUserManager = getContext().getSystemService(UserManager.class);

        findPreference(KEY_CREATE).setOnPreferenceClickListener(p -> {
            confirmLock(REQUEST_CREATE, true);
            return true;
        });
        findPreference(KEY_DELETE).setOnPreferenceClickListener(p -> {
            confirmLock(REQUEST_DELETE, false);
            return true;
        });
        findPreference(KEY_SWITCH).setOnPreferenceClickListener(p -> {
            startActivity(new Intent().setClass(getContext(), SecondSpaceSwitchActivity.class));
            return true;
        });
        findPreference(KEY_SHORTCUT).setOnPreferenceChangeListener((p, value) -> {
            setShortcuts(SecondSpace.getUser(getContext()), (Boolean) value);
            return true;
        });
        findPreference(KEY_CHIP).setOnPreferenceChangeListener((p, value) -> {
            Settings.Global.putInt(getContext().getContentResolver(), SecondSpace.CHIP,
                    (Boolean) value ? 1 : 0);
            return true;
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        update();
    }

    private void update() {
        Context context = getContext();
        if (context == null) return;
        int space = SecondSpace.getUser(context);
        boolean exists = space != UserHandle.USER_NULL;
        boolean inMain = UserHandle.myUserId() == SecondSpace.MAIN;

        Preference create = findPreference(KEY_CREATE);
        create.setVisible(!exists && inMain);
        create.setEnabled(!mBusy);
        create.setSummary(mBusy ? getString(R.string.second_space_creating) : null);

        Preference toggle = findPreference(KEY_SWITCH);
        toggle.setVisible(exists && !mBusy);
        toggle.setTitle(inMain ? R.string.second_space_switch : R.string.second_space_switch_main);

        TwoStatePreference shortcut = findPreference(KEY_SHORTCUT);
        shortcut.setVisible(exists && !mBusy && inMain);
        if (exists) shortcut.setChecked(isShortcutEnabled());

        TwoStatePreference chip = findPreference(KEY_CHIP);
        chip.setVisible(exists && !mBusy);
        chip.setChecked(Settings.Global.getInt(context.getContentResolver(),
                SecondSpace.CHIP, 1) != 0);

        findPreference(KEY_DELETE).setVisible(exists && !mBusy && inMain);
    }

    private void confirmLock(int request, boolean returnCredential) {
        int userId = UserHandle.myUserId();
        if (mLockPatternUtils.getCredentialTypeForUser(userId)
                != LockPatternUtils.CREDENTIAL_TYPE_PIN) {
            toast(R.string.second_space_needs_pin);
            return;
        }
        new ChooseLockSettingsHelper.Builder(getActivity(), this)
                .setRequestCode(request)
                .setReturnCredentials(returnCredential)
                .setTitle(getString(R.string.second_space_title))
                .show();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK) return;
        if (requestCode == REQUEST_CREATE && data != null) {
            askPin(data.getParcelableExtra(ChooseLockSettingsHelper.EXTRA_KEY_PASSWORD,
                    LockscreenCredential.class));
        } else if (requestCode == REQUEST_DELETE) {
            askDelete();
        }
    }

    private void askPin(LockscreenCredential mainPin) {
        Context context = getContext();
        EditText first = pinField(context, R.string.second_space_new_pin);
        EditText second = pinField(context, R.string.second_space_repeat_pin);
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, 0, padding, 0);
        layout.addView(first);
        layout.addView(second);

        new AlertDialog.Builder(context)
                .setTitle(R.string.second_space_pin_title)
                .setMessage(R.string.second_space_pin_message)
                .setView(layout)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    String pin = first.getText().toString();
                    int error = checkPin(pin, second.getText().toString(), mainPin);
                    if (error != 0) {
                        toast(error);
                        askPin(mainPin);
                    } else {
                        create(LockscreenCredential.createPin(pin));
                    }
                })
                .show();
    }

    private static EditText pinField(Context context, int hint) {
        EditText field = new EditText(context);
        field.setHint(hint);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        return field;
    }

    private int checkPin(String pin, String repeat, LockscreenCredential mainPin) {
        if (pin.length() < MIN_PIN_LENGTH) return R.string.second_space_pin_short;
        if (!pin.equals(repeat)) return R.string.second_space_pin_mismatch;
        try (LockscreenCredential candidate = LockscreenCredential.createPin(pin)) {
            if (candidate.equals(mainPin)) return R.string.second_space_pin_same;
        }
        return 0;
    }

    private void create(LockscreenCredential pin) {
        mBusy = true;
        update();
        Context context = getContext().getApplicationContext();
        String name = getString(R.string.second_space_title);
        ThreadUtils.postOnBackgroundThread(() -> {
            boolean created = createSpace(context, name, pin);
            pin.zeroize();
            ThreadUtils.postOnMainThread(() -> {
                mBusy = false;
                if (!isAdded()) return;
                if (created) {
                    setShortcuts(SecondSpace.getUser(getContext()), true);
                } else {
                    toast(R.string.second_space_failed);
                }
                update();
            });
        });
    }

    private boolean createSpace(Context context, String name, LockscreenCredential pin) {
        UserInfo user = mUserManager.createUser(name, UserManager.USER_TYPE_FULL_SECONDARY, 0);
        if (user == null) return false;
        try {
            if (!ActivityManager.getService().startUserInBackground(user.id)) {
                throw new IllegalStateException("User did not start");
            }
            long deadline = SystemClock.elapsedRealtime() + UNLOCK_TIMEOUT_MS;
            while (!mUserManager.isUserUnlocked(user.id)) {
                if (SystemClock.elapsedRealtime() > deadline) {
                    throw new IllegalStateException("User did not unlock");
                }
                SystemClock.sleep(200);
            }
            if (!mLockPatternUtils.setLockCredential(
                    pin, LockscreenCredential.createNone(), user.id)) {
                throw new IllegalStateException("PIN was not set");
            }
            Settings.Secure.putIntForUser(context.getContentResolver(),
                    Settings.Secure.USER_SETUP_COMPLETE, 1, user.id);
            skipSetupWizard(context, user.getUserHandle());
            Settings.Global.putInt(context.getContentResolver(), SecondSpace.USER, user.id);
            return true;
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "Could not create the space", e);
            mUserManager.removeUser(user.id);
            return false;
        }
    }

    private void skipSetupWizard(Context context, UserHandle user) {
        PackageManager pm = context.createContextAsUser(user, 0).getPackageManager();
        for (String name : SETUP_WIZARDS) {
            try {
                pm.setApplicationEnabledSetting(
                        name, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, 0);
            } catch (IllegalArgumentException e) {
                Log.d(TAG, name + " is not installed");
            }
        }
    }

    private void askDelete() {
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.second_space_delete_title)
                .setMessage(R.string.second_space_delete_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.second_space_delete_confirm, (dialog, which) -> {
                    int space = SecondSpace.getUser(getContext());
                    if (space == UserHandle.USER_NULL) return;
                    if (!mUserManager.removeUser(space)) {
                        toast(R.string.second_space_failed);
                        return;
                    }
                    setAlias(SecondSpace.MAIN, ALIAS_TO_SPACE, false);
                    Settings.Global.putInt(getContext().getContentResolver(), SecondSpace.USER,
                            UserHandle.USER_NULL);
                    update();
                })
                .show();
    }

    private void setShortcuts(int space, boolean enabled) {
        setAlias(SecondSpace.MAIN, ALIAS_TO_SPACE, enabled);
        setAlias(space, ALIAS_TO_MAIN, enabled);
    }

    private void setAlias(int userId, String alias, boolean enabled) {
        Context context = getContext().createContextAsUser(UserHandle.of(userId), 0);
        context.getPackageManager().setComponentEnabledSetting(
                new ComponentName(context.getPackageName(), "com.android.settings" + alias),
                enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }

    private boolean isShortcutEnabled() {
        return getContext().getPackageManager().getComponentEnabledSetting(
                new ComponentName(getContext().getPackageName(),
                        "com.android.settings" + ALIAS_TO_SPACE))
                == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    private void toast(int message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.lightning_second_space) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return !UserManager.isHeadlessSystemUserMode();
                }
            };
}
