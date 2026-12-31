/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toolbar;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.CollapsingToolbarLayout;

import java.util.ArrayList;
import java.util.List;

enum LightningPageStyle {
    DEFAULT,
    HORIZON,
    CHAPTERS,
    DRIFT,
    LEDGER;

    private static final String KEY = "lightning_page_style";

    static LightningPageStyle current(Context context) {
        final String value = Settings.Secure.getString(context.getContentResolver(), KEY);
        for (LightningPageStyle style : values()) {
            if (style.name().equalsIgnoreCase(value)) {
                return style;
            }
        }
        return DEFAULT;
    }

    int headerLayout() {
        switch (this) {
            case HORIZON:
            case LEDGER:
                return R.layout.lt_page_header_large;
            case CHAPTERS:
            case DRIFT:
                return R.layout.lt_page_header_bar;
            default:
                return R.layout.lt_page_header;
        }
    }

    float titleSize() {
        switch (this) {
            case HORIZON:
                return 40f;
            case LEDGER:
                return 34f;
            case CHAPTERS:
                return 24f;
            case DRIFT:
                return 19f;
            default:
                return 46f;
        }
    }

    String titleVariation() {
        switch (this) {
            case HORIZON:
                return "'wdth' 125, 'wght' 800";
            case LEDGER:
                return "'wdth' 140, 'wght' 300";
            default:
                return "'wdth' 100, 'wght' 750";
        }
    }

    static boolean isNight(Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    static void statusIcons(Activity activity, boolean dark) {
        final WindowInsetsController controller = activity.getWindow().getInsetsController();
        if (controller != null) {
            controller.setSystemBarsAppearance(
                    dark ? WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS : 0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
        }
    }

    static GradientDrawable masthead(Context context, LightningPalette.Tone tone) {
        final LightningPalette.Tone second = tone == LightningPalette.SOUND
                ? LightningPalette.DEVICES : LightningPalette.SOUND;
        final GradientDrawable block = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {context.getColor(tone.accent), context.getColor(second.accent)});
        LightningPalette.shape(context, block,
                LightningPalette.radii(0, 0, 0, LightningHomeStyle.dp(context, 56)));
        return block;
    }

    void toolbar(Activity activity, LightningPalette.Tone tone) {
        final View appBar = activity.findViewById(R.id.app_bar);
        final View collapsing = activity.findViewById(
                com.android.settingslib.collapsingtoolbar.R.id.collapsing_toolbar);
        if (!(appBar instanceof AppBarLayout)
                || !(collapsing instanceof CollapsingToolbarLayout)) {
            return;
        }
        final CollapsingToolbarLayout layout = (CollapsingToolbarLayout) collapsing;
        final Toolbar bar = activity.findViewById(
                com.android.settingslib.collapsingtoolbar.R.id.action_bar);
        final Context context = appBar.getContext();
        if (this == HORIZON) {
            layout.setExpandedTitleTypeface(Typeface.create(Typeface.create(
                    context.getString(R.string.lt_font_family), Typeface.NORMAL), 800, false));
        } else if (this == CHAPTERS || this == DRIFT) {
            ((AppBarLayout) appBar).setExpanded(false, false);
        }
        if (this == DRIFT && bar != null) {
            final GradientDrawable capsule = new GradientDrawable();
            capsule.setColor(context.getColor(R.color.lt_surface));
            capsule.setCornerRadius(LightningHomeStyle.dp(context, 40));
            final int side = Math.round(LightningHomeStyle.dp(context, 10));
            final int edge = Math.round(LightningHomeStyle.dp(context, 4));
            final int left = bar.getPaddingLeft();
            final int right = bar.getPaddingRight();
            bar.setBackground(new InsetDrawable(capsule, side, edge, side, edge));
            bar.setPadding(left, 0, right, 0);
        }
        if (this == LEDGER) {
            final int accent = context.getColor(tone.accent);
            final int onAccent = context.getColor(tone.onAccent);
            appBar.setBackground(masthead(context, tone));
            layout.setBackground(null);
            layout.setContentScrimColor(accent);
            layout.setStatusBarScrimColor(accent);
            layout.setExpandedTitleColor(onAccent);
            layout.setCollapsedTitleTextColor(onAccent);
            if (bar != null && bar.getNavigationIcon() != null) {
                bar.getNavigationIcon().mutate().setTint(onAccent);
            }
            if (bar != null) {
                bar.addOnLayoutChangeListener((view, l, t, r, b, oldL, oldT, oldR, oldB) -> {
                    for (int i = 0; i < bar.getMenu().size(); i++) {
                        final Drawable icon = bar.getMenu().getItem(i).getIcon();
                        if (icon != null) {
                            icon.mutate().setTint(onAccent);
                        }
                    }
                });
            }
            statusIcons(activity, isNight(context));
        }
    }

    void category(RecyclerView list, View view, LightningPalette.Tone pageTone) {
        final View bar = view.findViewById(R.id.lt_category_bar);
        final Preference item = item(list, list.getChildAdapterPosition(view));
        if (!(bar instanceof LinearLayout) || !(item instanceof PreferenceCategory)) {
            return;
        }
        final Context context = view.getContext();
        final int position = list.getChildAdapterPosition(view);
        final int group = groupIndex((PreferenceCategory) item);
        final LightningPalette.Tone tone = tone(pageTone, group);
        final boolean top = !belongsToSheet(item(list, position - 1));
        final Drawable glyph = this == CHAPTERS ? glyph((PreferenceCategory) item) : null;
        final String key = name() + System.identityHashCode(item) + group + top
                + (glyph != null);
        if (key.equals(bar.getTag(R.id.lt_shape))) {
            return;
        }
        bar.setTag(R.id.lt_shape, key);

        final TextView title = (TextView) view.findViewById(android.R.id.title);
        final View rule = view.findViewById(R.id.lt_category_rule);
        final ImageView icon = (ImageView) view.findViewById(R.id.lt_category_glyph);
        final int side = this == LEDGER ? px(context, 10)
                : context.getResources().getDimensionPixelSize(R.dimen.lt_screen_margin);
        final LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams) title.getLayoutParams();
        params.width = this == CHAPTERS ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT;
        params.weight = this == CHAPTERS ? 1 : 0;
        title.setLayoutParams(params);
        rule.setVisibility(this == LEDGER ? View.VISIBLE : View.GONE);
        icon.setVisibility(glyph != null ? View.VISIBLE : View.GONE);
        icon.setImageDrawable(glyph);
        icon.setImageTintList(ColorStateList.valueOf(context.getColor(tone.accent)));
        final LightningCardFrame frame = (LightningCardFrame) view;

        switch (this) {
            case CHAPTERS: {
                final float radius = LightningHomeStyle.dp(context, 32);
                final GradientDrawable banner = new GradientDrawable();
                banner.setColor(context.getColor(tone.container));
                LightningPalette.shape(context, banner,
                        LightningPalette.radii(radius, radius, 0, 0));
                frame.setFramePadding(side, 0, side, 0);
                bar.setBackground(banner);
                bar.setPadding(px(context, 18), px(context, 18), px(context, 18),
                        px(context, 16));
                title.setTextSize(22);
                title.setTextColor(context.getColor(tone.onContainer));
                title.setFontVariationSettings("'wdth' 116, 'wght' 800");
                break;
            }
            case DRIFT: {
                final GradientDrawable chip = new GradientDrawable();
                chip.setColor(context.getColor(tone.accent));
                chip.setCornerRadius(LightningHomeStyle.dp(context, 20));
                frame.setFramePadding(side + px(context, 4), px(context, 18), side,
                        px(context, 8));
                title.setBackground(chip);
                title.setPadding(px(context, 14), px(context, 5), px(context, 14),
                        px(context, 5));
                title.setTextSize(12.5f);
                title.setTextColor(context.getColor(tone.onAccent));
                title.setFontVariationSettings("'wght' 750");
                break;
            }
            case LEDGER: {
                final float radius = top ? LightningHomeStyle.dp(context, 28) : 0;
                final GradientDrawable sheet = new GradientDrawable();
                sheet.setColor(context.getColor(R.color.lt_surface));
                sheet.setCornerRadii(LightningPalette.radii(radius, radius, 0, 0));
                frame.setFramePadding(side, 0, side, 0);
                bar.setBackground(sheet);
                bar.setPadding(px(context, 16), px(context, 18), px(context, 16),
                        px(context, 4));
                title.setTextSize(13);
                title.setTextColor(context.getColor(tone.accent));
                title.setFontVariationSettings("'wght' 800");
                final GradientDrawable line = new GradientDrawable();
                line.setColor(context.getColor(tone.container));
                line.setCornerRadius(LightningHomeStyle.dp(context, 3));
                rule.setBackground(line);
                break;
            }
            default: {
                frame.setFramePadding(side + px(context, 10), px(context, 16), side,
                        px(context, 8));
                title.setTextSize(13);
                title.setTextColor(context.getColor(tone.accent));
                title.setFontVariationSettings("'wght' 750");
                break;
            }
        }
    }

    void row(RecyclerView list, View view, LightningPalette.Tone pageTone, boolean slider) {
        final int position = list.getChildAdapterPosition(view);
        final Preference item = item(list, position);
        if (view instanceof LightningCardFrame || item == null
                || !LightningPageStyler.isCardRow(item)) {
            return;
        }
        final Context context = view.getContext();
        final PreferenceGroup parent = item.getParent();
        final Preference before = item(list, position - 1);
        final Preference after = item(list, position + 1);
        final boolean first;
        final boolean last;
        if (this == LEDGER) {
            first = !belongsToSheet(before);
            last = !belongsToSheet(after);
        } else {
            first = !sameGroup(before, parent) && !(this == CHAPTERS && before == parent
                    && !TextUtils.isEmpty(parent.getTitle()));
            last = !sameGroup(after, parent);
        }

        final ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            final ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
            final int side = this == LEDGER ? px(context, 10)
                    : context.getResources().getDimensionPixelSize(R.dimen.lt_screen_margin);
            final int bottom = this == HORIZON ? px(context, 3)
                    : this == DRIFT ? px(context, 8)
                    : this == CHAPTERS && last ? px(context, 14) : 0;
            if (margins.getMarginStart() != side || margins.getMarginEnd() != side
                    || margins.topMargin != 0 || margins.bottomMargin != bottom) {
                margins.setMarginStart(side);
                margins.setMarginEnd(side);
                margins.topMargin = 0;
                margins.bottomMargin = bottom;
                view.setLayoutParams(margins);
            }
        }
        final int start = px(context, this == DRIFT ? (slider ? 18 : 10)
                : this == CHAPTERS ? 18 : 14);
        final int end = px(context, 16);
        if (view.getPaddingStart() != start || view.getPaddingEnd() != end) {
            view.setPaddingRelative(start, view.getPaddingTop(), end, view.getPaddingBottom());
        }

        if (Boolean.TRUE.equals(view.getTag(R.id.preference_highlighted))
                || view.getTag(R.id.active_background_animator) != null) {
            return;
        }
        final String key = name() + first + last + slider;
        final Drawable current = view.getBackground();
        if (current instanceof RowShape && ((RowShape) current).mKey.equals(key)) {
            return;
        }
        final float[] radii;
        if (this == DRIFT) {
            final float radius = LightningHomeStyle.dp(context, slider ? 28 : 34);
            radii = LightningPalette.radii(radius, radius, radius, radius);
        } else {
            final float outer = LightningHomeStyle.dp(context,
                    this == HORIZON ? 26 : this == CHAPTERS ? 32 : 28);
            final float inner = this == HORIZON ? LightningHomeStyle.dp(context, 7) : 0;
            final float top = first ? outer : inner;
            final float bottom = last ? outer : inner;
            radii = LightningPalette.radii(top, top, bottom, bottom);
        }
        final GradientDrawable surface = new GradientDrawable();
        surface.setColor(context.getColor(R.color.lt_surface));
        LightningPalette.shape(context, surface, radii);
        Drawable content = surface;
        if (this == CHAPTERS && !first && before != parent) {
            final GradientDrawable line = new GradientDrawable();
            line.setColor((context.getColor(R.color.lt_outline) & 0x00ffffff) | 0x38000000);
            final LayerDrawable layers = new LayerDrawable(new Drawable[] {line, surface});
            layers.setLayerInsetTop(1, px(context, 1));
            content = layers;
        }
        view.setBackground(new RowShape(context.getColor(R.color.lt_ripple), content, key));
    }

    void icon(RecyclerView list, View view, ImageView icon, LightningPalette.Tone pageTone) {
        final Preference item = item(list, list.getChildAdapterPosition(view));
        final Drawable drawable = icon.getDrawable();
        if (item == null || drawable == null) {
            return;
        }
        final Context context = icon.getContext();
        if (this == CHAPTERS) {
            View frame = view.findViewById(androidx.preference.R.id.icon_frame);
            if (frame == null) {
                frame = view.findViewById(android.R.id.icon_frame);
            }
            final View target = frame != null ? frame : icon;
            if (target.getVisibility() != View.GONE) {
                target.setVisibility(View.GONE);
            }
            return;
        }
        final PreferenceGroup parent = item.getParent();
        final int group = parent instanceof PreferenceCategory
                ? groupIndex((PreferenceCategory) parent) : 0;
        final boolean round = this != DRIFT || item.getOrder() % 2 == 0;
        final String key = name() + group + round;
        if (key.equals(icon.getTag(R.id.lt_shape))) {
            return;
        }
        final LightningPalette.Tone tone = tone(pageTone, group);
        final int size = px(context, this == LEDGER ? 26 : this == DRIFT ? 46 : 40);
        final int pad = px(context, this == LEDGER ? 2 : this == DRIFT ? 12 : 9);
        if (this == LEDGER) {
            icon.setBackground(null);
            icon.setImageTintList(ColorStateList.valueOf(context.getColor(tone.accent)));
        } else {
            final GradientDrawable chip = new GradientDrawable();
            chip.setColor(context.getColor(tone.container));
            chip.setCornerRadius(round ? size / 2f : LightningHomeStyle.dp(context, 16));
            icon.setBackground(chip);
            icon.setImageTintList(ColorStateList.valueOf(context.getColor(tone.onContainer)));
        }
        icon.setRotation(round ? 0 : -6);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        final ViewGroup.LayoutParams params = icon.getLayoutParams();
        if (params != null && (params.width != size || params.height != size)) {
            params.width = size;
            params.height = size;
            icon.setLayoutParams(params);
        }
        icon.setMaxWidth(size);
        icon.setMaxHeight(size);
        icon.setPadding(pad, pad, pad, pad);
        icon.setTag(R.id.lt_shape, key);
    }

    static boolean isGlyph(Drawable drawable) {
        return !(drawable instanceof BitmapDrawable || drawable instanceof AdaptiveIconDrawable
                || LightningPageStyler.isMulticolor(drawable));
    }

    private static Drawable glyph(PreferenceCategory category) {
        for (int i = 0; i < category.getPreferenceCount(); i++) {
            final Preference child = category.getPreference(i);
            final Drawable icon = child.isVisible() ? child.getIcon() : null;
            if (icon != null && icon.getConstantState() != null && isGlyph(icon)) {
                final Drawable copy = icon.getConstantState().newDrawable().mutate();
                copy.setAlpha(140);
                return copy;
            }
        }
        return null;
    }

    private static LightningPalette.Tone tone(LightningPalette.Tone page, int group) {
        final List<LightningPalette.Tone> tones = new ArrayList<>();
        tones.add(page);
        for (LightningPalette.Tone tone : new LightningPalette.Tone[] {LightningPalette.SOUND,
                LightningPalette.DEVICES, LightningPalette.BATTERY, LightningPalette.APPS}) {
            if (tone != page) {
                tones.add(tone);
            }
        }
        return tones.get(group % 4);
    }

    private static int groupIndex(PreferenceCategory category) {
        final PreferenceGroup parent = category.getParent();
        int index = 0;
        for (int i = 0; parent != null && i < parent.getPreferenceCount(); i++) {
            final Preference sibling = parent.getPreference(i);
            if (sibling == category) {
                break;
            }
            if (sibling instanceof PreferenceCategory && sibling.isVisible()) {
                index++;
            }
        }
        return index;
    }

    private static Preference item(RecyclerView list, int position) {
        if (!(list.getAdapter() instanceof PreferenceGroupAdapter)) {
            return null;
        }
        final PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) list.getAdapter();
        return position >= 0 && position < adapter.getItemCount()
                ? adapter.getItem(position) : null;
    }

    private static boolean sameGroup(Preference other, PreferenceGroup parent) {
        return other != null && other.getParent() == parent
                && LightningPageStyler.isCardRow(other);
    }

    private static boolean belongsToSheet(Preference preference) {
        return preference instanceof PreferenceCategory
                ? !TextUtils.isEmpty(preference.getTitle())
                : LightningPageStyler.isCardRow(preference);
    }

    private static int px(Context context, float dp) {
        return Math.round(LightningHomeStyle.dp(context, dp));
    }

    private static final class RowShape extends RippleDrawable {
        private final String mKey;

        RowShape(int ripple, Drawable content, String key) {
            super(ColorStateList.valueOf(ripple), content, null);
            mKey = key;
        }
    }
}
