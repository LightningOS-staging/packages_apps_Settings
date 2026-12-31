/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lightning.secondspace;

import android.app.Activity;
import android.app.ActivityManager;
import android.os.Bundle;
import android.os.UserHandle;

import com.android.internal.util.lightning.SecondSpace;

public class SecondSpaceSwitchActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int peer = SecondSpace.getPeer(this, ActivityManager.getCurrentUser());
        if (peer != UserHandle.USER_NULL) {
            getSystemService(ActivityManager.class).switchUser(UserHandle.of(peer));
        }
        finish();
    }
}
