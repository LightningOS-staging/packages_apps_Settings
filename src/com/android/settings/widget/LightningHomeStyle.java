/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public final class LightningHomeStyle {

    private LightningHomeStyle() {}

    static int[] position(Preference preference) {
        final PreferenceGroup parent = preference.getParent();
        int index = 0;
        int count = 1;
        if (parent != null) {
            int visible = 0;
            for (int i = 0; i < parent.getPreferenceCount(); i++) {
                final Preference sibling = parent.getPreference(i);
                if (sibling == preference) {
                    index = visible;
                }
                if (sibling.isVisible()) {
                    visible++;
                }
            }
            count = Math.max(visible, 1);
        }
        return new int[] {index, count};
    }

    static float dp(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    static void setFramePadding(View view, int start, int top, int end, int bottom) {
        if (view instanceof LightningCardFrame) {
            ((LightningCardFrame) view).setFramePadding(start, top, end, bottom);
        } else {
            view.setPaddingRelative(start, top, end, bottom);
        }
    }

    static RippleDrawable card(Context context, int color, float[] radii) {
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        LightningPalette.shape(context, shape, radii);
        return new RippleDrawable(
                ColorStateList.valueOf(context.getColor(R.color.lt_ripple)), shape, shape);
    }

    static void bindIcon(Preference preference, PreferenceViewHolder holder,
            LightningPalette.Entry entry, int shapeColor, int glyphColor) {
        final Context context = preference.getContext();
        final View frame = holder.findViewById(R.id.icon_frame);
        if (frame != null) {
            frame.setVisibility(View.VISIBLE);
        }
        final ImageView shape = (ImageView) holder.findViewById(R.id.lt_shape);
        if (shape != null) {
            shape.setImageResource(entry.shape);
            shape.setImageTintList(ColorStateList.valueOf(context.getColor(shapeColor)));
        }
        final ImageView icon = (ImageView) holder.findViewById(android.R.id.icon);
        if (icon != null) {
            if (entry.icon != 0) {
                icon.setImageResource(entry.icon);
            }
            icon.setVisibility(View.VISIBLE);
            icon.setImageTintList(entry.icon != 0
                    ? ColorStateList.valueOf(context.getColor(glyphColor)) : null);
        }
    }

    public static void bindRow(Preference preference, PreferenceViewHolder holder) {
        final View card = holder.findViewById(R.id.lt_card);
        if (card == null) {
            return;
        }
        final Context context = preference.getContext();
        final int[] position = position(preference);
        final boolean first = position[0] == 0;
        final boolean last = position[0] == position[1] - 1;
        final float outer = context.getResources().getDimension(R.dimen.lt_group_radius_outer);
        final float inner = context.getResources().getDimension(R.dimen.lt_group_radius_inner);
        final float top = first ? outer : inner;
        final float bottom = last ? outer : inner;
        card.setBackground(card(context, context.getColor(R.color.lt_surface),
                LightningPalette.radii(top, top, bottom, bottom)));
        final View item = holder.itemView;
        final int margin = context.getResources().getDimensionPixelSize(R.dimen.lt_screen_margin);
        setFramePadding(item, margin, 0, margin,
                last ? 0 : context.getResources().getDimensionPixelSize(R.dimen.lt_row_gap));
        final LightningPalette.Entry entry = LightningPalette.forHomeKey(preference.getKey());
        bindIcon(preference, holder, entry, entry.tone.container, entry.tone.onContainer);
    }

    public static void bindTile(Preference preference, PreferenceViewHolder holder,
            CharSequence liveSummary) {
        final View card = holder.findViewById(R.id.lt_card);
        if (card == null) {
            return;
        }
        final Context context = preference.getContext();
        final int index = position(preference)[0];
        final float big = dp(context, 32);
        final float small = dp(context, 12);
        final float[] radii;
        switch (index % 4) {
            case 0:
                radii = LightningPalette.radii(big, big, small, big);
                break;
            case 1:
                radii = LightningPalette.radii(big, big, big, small);
                break;
            case 2:
                radii = LightningPalette.radii(small, big, big, big);
                break;
            default:
                radii = LightningPalette.radii(big, small, big, big);
                break;
        }
        final LightningPalette.Entry entry = LightningPalette.forHomeKey(preference.getKey());
        card.setBackground(card(context, context.getColor(entry.tone.container), radii));
        final int margin = context.getResources().getDimensionPixelSize(R.dimen.lt_screen_margin);
        final int half = Math.round(dp(context, 4));
        final boolean left = index % 2 == 0;
        setFramePadding(holder.itemView, left ? margin : half, 0, left ? half : margin,
                Math.round(dp(context, 8)));
        bindIcon(preference, holder, entry, entry.tone.accent, entry.tone.onAccent);
        final int onContainer = context.getColor(entry.tone.onContainer);
        final TextView title = (TextView) holder.findViewById(android.R.id.title);
        if (title != null) {
            title.setTextColor(onContainer);
        }
        final TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        if (summary != null) {
            summary.setTextColor(onContainer);
            if (liveSummary != null && liveSummary.length() > 0) {
                summary.setText(liveSummary);
                summary.setVisibility(View.VISIBLE);
            }
        }
    }
}
