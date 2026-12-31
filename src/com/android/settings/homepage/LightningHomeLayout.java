/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Context;
import android.provider.Settings;

enum LightningHomeLayout {
    BLOCKS(true),
    ROWS(true),
    BENTO(true),
    RAIL(true),
    FOLDERS(true),
    SHELVES(true),
    REACH(true),
    QUICK(true),
    HIVE(true),
    TYPE(true),
    SEARCH(true),
    INDEX(true),
    ;

    private static final String KEY = "lightning_settings_layout";

    final boolean search;

    LightningHomeLayout(boolean search) {
        this.search = search;
    }

    static LightningHomeLayout current(Context context) {
        final String value = Settings.Secure.getString(context.getContentResolver(), KEY);
        for (LightningHomeLayout layout : values()) {
            if (layout.name().equalsIgnoreCase(value)) {
                return layout;
            }
        }
        return BLOCKS;
    }
}
