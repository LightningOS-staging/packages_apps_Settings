/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

public class LightningPageHeaderPreference extends Preference {

    public static final String KEY = "lt_page_header";

    private static final float MAX_TITLE_SP = 46f;
    private static final float MIN_TITLE_SP = 26f;

    private final LightningPages.Page mPage;

    public LightningPageHeaderPreference(Context context, LightningPages.Page page) {
        super(context);
        mPage = page;
        setKey(KEY);
        setLayoutResource(R.layout.lt_page_header);
        setTitle(page.title);
        setSummary(page.summary);
        setSelectable(false);
        setPersistent(false);
        setOrder(-1);
    }

    private static void fitTitle(TextView title) {
        final int width = title.getWidth() - title.getPaddingStart() - title.getPaddingEnd();
        final CharSequence text = title.getText();
        if (width <= 0 || text == null) {
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, MAX_TITLE_SP);
            return;
        }
        final TextPaint paint = new TextPaint(title.getPaint());
        float size = MAX_TITLE_SP;
        final float scaled = title.getResources().getDisplayMetrics().scaledDensity;
        while (size > MIN_TITLE_SP) {
            paint.setTextSize(size * scaled);
            if (paint.measureText(text, 0, text.length()) <= width) {
                break;
            }
            size -= 1f;
        }
        if (Math.abs(title.getTextSize() - size * scaled) > 0.5f) {
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.setDividerAllowedAbove(false);
        holder.setDividerAllowedBelow(false);
        final Context context = getContext();
        final int container = context.getColor(mPage.tone.container);
        final int onContainer = context.getColor(mPage.tone.onContainer);
        final int accent = context.getColor(mPage.tone.accent);
        final int onAccent = context.getColor(mPage.tone.onAccent);
        final float radius = LightningHomeStyle.dp(context, 44);

        final View card = holder.findViewById(R.id.lt_card);
        final GradientDrawable block = new GradientDrawable();
        block.setColor(container);
        block.setCornerRadii(LightningPalette.radii(0, 0, radius, radius));
        card.setBackground(block);
        card.setClipToOutline(true);

        final ImageView backdrop = (ImageView) holder.findViewById(R.id.lt_page_backdrop);
        backdrop.setImageResource(mPage.shape);
        backdrop.setImageTintList(ColorStateList.valueOf(accent));
        final ImageView shape = (ImageView) holder.findViewById(R.id.lt_page_shape);
        shape.setImageResource(mPage.shape);
        shape.setImageTintList(ColorStateList.valueOf(accent));
        final ImageView icon = (ImageView) holder.findViewById(R.id.lt_page_icon);
        icon.setImageResource(mPage.icon);
        icon.setImageTintList(ColorStateList.valueOf(onAccent));

        final View back = holder.findViewById(R.id.lt_page_back);
        final GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(context.getColor(R.color.lt_back_bg));
        back.setBackground(new RippleDrawable(
                ColorStateList.valueOf(context.getColor(R.color.lt_ripple)), circle, null));
        ((ImageView) holder.findViewById(R.id.lt_page_back_icon))
                .setImageTintList(ColorStateList.valueOf(onContainer));
        back.setOnClickListener(v -> {
            Context current = v.getContext();
            while (current instanceof ContextWrapper && !(current instanceof Activity)) {
                current = ((ContextWrapper) current).getBaseContext();
            }
            if (current instanceof ComponentActivity) {
                ((ComponentActivity) current).getOnBackPressedDispatcher().onBackPressed();
            } else if (current instanceof Activity) {
                ((Activity) current).finish();
            }
        });

        final TextView kicker = (TextView) holder.findViewById(R.id.lt_page_kicker);
        kicker.setText(mPage.kicker);
        kicker.setTextColor(onContainer);
        final TextView title = (TextView) holder.findViewById(android.R.id.title);
        title.setTextColor(onContainer);
        fitTitle(title);
        title.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop,
                oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                v.post(() -> fitTitle((TextView) v));
            }
        });
        final TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        summary.setTextColor(onContainer);

        final View blocks = holder.findViewById(R.id.lt_page_blocks);
        if (blocks instanceof ViewGroup && getPreferenceManager() != null
                && getPreferenceManager().getPreferenceScreen() != null) {
            new LightningPageBlocks(context, mPage,
                    getPreferenceManager().getPreferenceScreen(), (ViewGroup) blocks).build();
        }
    }
}
