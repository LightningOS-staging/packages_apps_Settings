/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Context;
import android.provider.Settings;

import java.util.function.Supplier;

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
    DOCK(LightningDockHome::new),
    DIAL(LightningDialHome::new),
    SPLIT(LightningSplitHome::new),
    UNFOLD(LightningUnfoldHome::new),
    WALLET(LightningWalletHome::new),
    TRANSIT(LightningTransitHome::new),
    SITEMAP(LightningSitemapHome::new),
    INLINE(LightningInlineHome::new),
    TODAY(LightningTodayHome::new),
    DECK(LightningDeckHome::new),
    SHEET(LightningSheetHome::new),
    QUAD(LightningQuadHome::new),
    PANES(LightningPanesHome::new),
    ;

    private static final String KEY = "lightning_settings_layout";

    final boolean search;
    final Supplier<LightningStageLayout> stage;

    LightningHomeLayout(boolean search) {
        this.search = search;
        this.stage = null;
    }

    LightningHomeLayout(Supplier<LightningStageLayout> stage) {
        this.search = true;
        this.stage = stage;
    }

    static LightningHomeLayout current(Context context) {
        final String value = Settings.Secure.getString(context.getContentResolver(), KEY);
        for (LightningHomeLayout layout : values()) {
            if (layout.name().equalsIgnoreCase(value)) {
                return layout;
            }
        }
        return PANES;
    }
}
