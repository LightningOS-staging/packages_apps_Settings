/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;

public final class LightningPageStyler {

    private LightningPageStyler() {}

    public static boolean hasPage(@Nullable String fragment) {
        return LightningPages.forFragment(fragment) != null;
    }

    public static void attach(@NonNull PreferenceFragmentCompat fragment) {
        final LightningPages.Page page = LightningPages.forFragment(fragment.getClass().getName());
        final PreferenceScreen screen = fragment.getPreferenceScreen();
        final RecyclerView list = fragment.getListView();
        if (page == null || screen == null || list == null) {
            return;
        }
        final Context context = list.getContext();
        applyCategoryLayouts(screen);
        if (screen.findPreference(LightningPageHeaderPreference.KEY) == null) {
            final LightningPageHeaderPreference header =
                    new LightningPageHeaderPreference(context, page);
            header.setOrder(headerOrder(screen));
            screen.addPreference(header);
        }
        list.setBackgroundColor(context.getColor(R.color.lt_bg));

        final Palette palette = new Palette(context, page);
        list.addOnChildAttachStateChangeListener(
                new RecyclerView.OnChildAttachStateChangeListener() {
                    @Override
                    public void onChildViewAttachedToWindow(@NonNull View view) {
                        style(list, view, palette);
                    }

                    @Override
                    public void onChildViewDetachedFromWindow(@NonNull View view) {
                    }
                });
        list.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                for (int i = 0; i < list.getChildCount(); i++) {
                    style(list, list.getChildAt(i), palette);
                }
                updateStatusArea(fragment, list, palette);
                return true;
            }
        });
    }

    private static int headerOrder(PreferenceGroup screen) {
        int lowest = 0;
        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            final int order = screen.getPreference(i).getOrder();
            if (order != Preference.DEFAULT_ORDER && order < lowest) {
                lowest = order;
            }
        }
        return Math.max(lowest, -1_000_000) - 1;
    }

    private static boolean isPlainCategory(Preference preference) {
        final Class<?> type = preference.getClass();
        return type == PreferenceCategory.class || type == VlPreferenceCategory.class;
    }

    private static void applyCategoryLayouts(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            if (preference instanceof PreferenceCategory) {
                if (!TextUtils.isEmpty(preference.getTitle())
                        && isPlainCategory(preference)) {
                    preference.setLayoutResource(R.layout.lt_page_category);
                }
                applyCategoryLayouts((PreferenceCategory) preference);
            }
        }
    }

    private static void updateStatusArea(PreferenceFragmentCompat fragment, RecyclerView list,
            Palette palette) {
        final Activity activity = fragment.getActivity();
        if (activity == null) {
            return;
        }
        final View parent = activity.findViewById(android.R.id.content);
        final View content = activity.findViewById(R.id.content_parent);
        if (parent == null || content == null) {
            return;
        }
        if (content.getBackground() == null) {
            content.setBackgroundColor(palette.background);
        }
        boolean headerVisible = false;
        if (list.getChildCount() > 0) {
            final View first = list.getChildAt(0);
            headerVisible = list.getChildAdapterPosition(first) == 0 && first.getBottom() > 0;
        }
        final int color = headerVisible ? palette.container : palette.background;
        if (!Integer.valueOf(color).equals(parent.getTag(R.id.lt_card))) {
            parent.setBackgroundColor(color);
            parent.setTag(R.id.lt_card, color);
        }
    }

    private static void style(RecyclerView list, View view, Palette palette) {
        final View diamond = view.findViewById(R.id.lt_page_diamond);
        if (diamond != null) {
            if (diamond.getBackground() == null) {
                final GradientDrawable shape = new GradientDrawable();
                shape.setCornerRadius(LightningHomeStyle.dp(view.getContext(), 3));
                shape.setColor(palette.accent);
                diamond.setBackground(shape);
            }
            return;
        }
    }

    private static final class Palette {
        final int container;
        final int accent;
        final int background;

        Palette(Context context, LightningPages.Page page) {
            container = context.getColor(page.tone.container);
            accent = context.getColor(page.tone.accent);
            background = context.getColor(R.color.lt_bg);
        }
    }
}
