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

    private static final float MIN_TITLE_SP = 26f;

    private final LightningPages.Page mPage;

    private final LightningPageStyle mStyle;

    LightningPageHeaderPreference(Context context, LightningPages.Page page,
            LightningPageStyle style) {
        super(context);
        mPage = page;
        mStyle = style;
        setKey(KEY);
        setLayoutResource(style.headerLayout());
        setTitle(page.title);
        setSummary(page.summary);
        setSelectable(false);
        setPersistent(false);
        setOrder(-1);
    }

    private static void fitTitle(TextView title, float max) {
        final int width = title.getWidth() - title.getPaddingStart() - title.getPaddingEnd();
        final CharSequence text = title.getText();
        if (width <= 0 || text == null) {
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, max);
            return;
        }
        final TextPaint paint = new TextPaint(title.getPaint());
        float size = max;
        final float scaled = title.getResources().getDisplayMetrics().scaledDensity;
        while (size > Math.min(MIN_TITLE_SP, max * 0.7f)) {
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
        if (mStyle == LightningPageStyle.CHAPTERS || mStyle == LightningPageStyle.DRIFT) {
            bindBar(holder.itemView, mPage, mStyle);
            bindBlocks(holder);
            return;
        }
        if (mStyle != LightningPageStyle.DEFAULT) {
            bindLarge(holder);
            bindBlocks(holder);
            return;
        }
        final Context context = getContext();
        final int container = context.getColor(mPage.tone.container);
        final int onContainer = context.getColor(mPage.tone.onContainer);
        final int accent = context.getColor(mPage.tone.accent);
        final int onAccent = context.getColor(mPage.tone.onAccent);
        final float radius = LightningHomeStyle.dp(context, 44);

        final View card = holder.findViewById(R.id.lt_card);
        final GradientDrawable block = new GradientDrawable();
        block.setColor(container);
        LightningPalette.shape(context, block, LightningPalette.radii(0, 0, radius, radius));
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

        bindBack(holder.itemView, onContainer);

        final TextView kicker = (TextView) holder.findViewById(R.id.lt_page_kicker);
        kicker.setText(mPage.kicker);
        kicker.setTextColor(onContainer);
        final TextView title = (TextView) holder.findViewById(android.R.id.title);
        title.setTextColor(onContainer);
        fitTitleToWidth(title, mStyle.titleSize());
        final TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        summary.setTextColor(onContainer);
        bindBlocks(holder);
    }

    private static void fitTitleToWidth(TextView title, float max) {
        fitTitle(title, max);
        title.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop,
                oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                v.post(() -> fitTitle((TextView) v, max));
            }
        });
    }

    private static void bindBack(View root, int tint) {
        final Context context = root.getContext();
        final View back = root.findViewById(R.id.lt_page_back);
        final GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(context.getColor(R.color.lt_back_bg));
        back.setBackground(new RippleDrawable(
                ColorStateList.valueOf(context.getColor(R.color.lt_ripple)), circle, null));
        ((ImageView) root.findViewById(R.id.lt_page_back_icon))
                .setImageTintList(ColorStateList.valueOf(tint));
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
    }

    static void bindBar(View root, LightningPages.Page page, LightningPageStyle style) {
        final Context context = root.getContext();
        final int ink = context.getColor(R.color.lt_on_surface);
        if (style == LightningPageStyle.DRIFT) {
            final GradientDrawable capsule = new GradientDrawable();
            capsule.setColor(context.getColor(R.color.lt_surface));
            capsule.setCornerRadius(LightningHomeStyle.dp(context, 40));
            final View bar = root.findViewById(R.id.lt_page_capsule);
            bar.setBackground(capsule);
            bar.setElevation(LightningHomeStyle.dp(context, 4));
        }
        bindBack(root, ink);
        final TextView title = (TextView) root.findViewById(android.R.id.title);
        title.setText(page.title);
        title.setTextColor(ink);
        title.setFontVariationSettings(style.titleVariation());
        fitTitleToWidth(title, style.titleSize());
    }

    private void bindLarge(PreferenceViewHolder holder) {
        final Context context = getContext();
        final boolean ledger = mStyle == LightningPageStyle.LEDGER;
        final int ink = context.getColor(ledger ? mPage.tone.onAccent : R.color.lt_on_surface);
        if (ledger) {
            holder.findViewById(R.id.lt_card)
                    .setBackground(LightningPageStyle.masthead(context, mPage.tone));
        }
        bindBack(holder.itemView, ink);
        final TextView title = (TextView) holder.findViewById(android.R.id.title);
        title.setTextColor(ink);
        title.setFontVariationSettings(mStyle.titleVariation());
        fitTitleToWidth(title, mStyle.titleSize());
        final TextView summary = (TextView) holder.findViewById(android.R.id.summary);
        summary.setTextColor(ledger ? ink : context.getColor(R.color.lt_on_surface_variant));
    }

    private void bindBlocks(PreferenceViewHolder holder) {
        final View blocks = holder.findViewById(R.id.lt_page_blocks);
        if (blocks instanceof ViewGroup && getPreferenceManager() != null
                && getPreferenceManager().getPreferenceScreen() != null) {
            new LightningPageBlocks(getContext(), mPage,
                    getPreferenceManager().getPreferenceScreen(), (ViewGroup) blocks).build();
        }
    }
}
