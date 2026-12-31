/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.VectorDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceScreen;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;
import com.android.settings.SettingsActivity;

import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class LightningPageStyler {

    private static final int[][] SWITCH_STATES = {
            {android.R.attr.state_checked}, {}};

    private static final Set<Preference> HIDDEN =
            Collections.newSetFromMap(new WeakHashMap<>());

    private static final Map<Object, Boolean> MULTICOLOR =
            new WeakHashMap<>();

    private static final String CHEVRON = "lt_chevron";
    private static final String UPDATE_CHIP = "lt_update_chip";
    private static final String STATUS_SCRIM = "lt_page_status_scrim";

    private static final String[] SKIPPED_ROWS = {"Footer", "Illustration", "TopIntro",
            "MainSwitch", "Banner", "Spacer", "LayoutPreference", "Header", "LightningBlock"};

    private LightningPageStyler() {}

    public static boolean hasPage(@Nullable String fragment) {
        return LightningPages.forFragment(fragment) != null;
    }

    public static void attach(@NonNull PreferenceFragmentCompat fragment) {
        final String name = fragment.getClass().getName();
        final LightningPages.Page registered = LightningPages.forFragment(name);
        final PreferenceScreen screen = fragment.getPreferenceScreen();
        final RecyclerView list = fragment.getListView();
        if (screen == null || list == null || isExcluded(name)) {
            return;
        }
        final boolean subPage = registered == null;
        final LightningPages.Page page = subPage ? LightningPages.subPage() : registered;
        if (!subPage) {
            LightningPages.setLastPage(page);
        }
        final Context context = list.getContext();
        if (!subPage) {
            LightningPageBlocks.prepare(screen, page);
        }
        final LightningPageStyle style = page.id.equals("tb_home") || page.id.equals("about")
                ? LightningPageStyle.DEFAULT : LightningPageStyle.current(context);
        applyCategoryLayouts(screen, style == LightningPageStyle.DEFAULT
                ? R.layout.lt_page_category : R.layout.lt_page_category_styled);
        LightningRowIcons.apply(screen);
        if (subPage) {
            tintToolbar(fragment, context);
            if (style != LightningPageStyle.DEFAULT && fragment.getActivity() != null) {
                style.toolbar(fragment.getActivity(), page.tone);
            }
            ((ViewGroup) list.getParent()).setClipChildren(true);
        } else if (screen.findPreference(LightningPageHeaderPreference.KEY) == null) {
            final LightningPageHeaderPreference header =
                    new LightningPageHeaderPreference(context, page, style);
            header.setOrder(headerOrder(screen));
            screen.addPreference(header);
        }
        list.setBackgroundColor(context.getColor(R.color.lt_bg));
        if (!subPage) {
            takeOverInsets(fragment);
        }

        final Palette palette = new Palette(context, page, style);
        final View capsule = !subPage && style == LightningPageStyle.DRIFT
                ? addCapsule(list, page) : null;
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
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent,
                    @NonNull RecyclerView.State state) {
                for (int i = 0; i < parent.getChildCount(); i++) {
                    style(parent, parent.getChildAt(i), palette);
                }
            }
        });
        list.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                for (int i = 0; i < list.getChildCount(); i++) {
                    style(list, list.getChildAt(i), palette);
                }
                hideEmptyCategories(screen);
                LightningRowIcons.apply(screen);
                if (subPage) {
                    return true;
                }
                updateStatusArea(fragment, list, palette);
                if (capsule != null) {
                    updateCapsule(fragment, list, capsule);
                }
                LightningPageBlocks.maintain(screen, page);
                if (LightningPageBlocks.hidesSwitchBar(page)) {
                    hideSwitchBar(fragment);
                }
                return true;
            }
        });
    }

    private static View addCapsule(RecyclerView list, LightningPages.Page page) {
        if (!(list.getParent() instanceof FrameLayout)) {
            return null;
        }
        final ViewGroup parent = (ViewGroup) list.getParent();
        final View capsule = LayoutInflater.from(list.getContext())
                .inflate(R.layout.lt_page_header_bar, parent, false);
        LightningPageHeaderPreference.bindBar(capsule, page, LightningPageStyle.DRIFT);
        capsule.setVisibility(View.INVISIBLE);
        parent.addView(capsule);
        return capsule;
    }

    private static void updateCapsule(PreferenceFragmentCompat fragment, RecyclerView list,
            View capsule) {
        final WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(list);
        final Activity activity = fragment.getActivity();
        if (activity == null || insets == null) {
            return;
        }
        final int[] location = new int[2];
        list.getLocationInWindow(location);
        final int status = Math.max(0,
                insets.getInsets(WindowInsetsCompat.Type.statusBars()).top - location[1]);
        boolean scrolled = list.canScrollVertically(-1);
        for (int i = 0; i < list.getChildCount(); i++) {
            final View child = list.getChildAt(i);
            final View card = child.findViewById(R.id.lt_card);
            if (card != null && child.findViewById(R.id.lt_page_back) != null) {
                scrolled = child.getTop() + card.getBottom() <= status;
            }
        }
        capsule.setTranslationY(status);
        final int visibility = scrolled ? View.VISIBLE : View.INVISIBLE;
        if (capsule.getVisibility() != visibility) {
            capsule.setVisibility(visibility);
        }
    }

    private static boolean isExcluded(String name) {
        return name.equals("com.android.settings.homepage.TopLevelSettings");
    }

    private static void tintToolbar(PreferenceFragmentCompat fragment, Context context) {
        final Activity activity = fragment.getActivity();
        if (activity == null) {
            return;
        }
        final int background = context.getColor(R.color.lt_bg);
        final View appBar = activity.findViewById(R.id.app_bar);
        if (appBar != null) {
            appBar.setBackgroundColor(background);
        }
        final View collapsing = activity.findViewById(
                com.android.settingslib.collapsingtoolbar.R.id.collapsing_toolbar);
        if (collapsing instanceof CollapsingToolbarLayout) {
            final CollapsingToolbarLayout toolbar = (CollapsingToolbarLayout) collapsing;
            toolbar.setBackgroundColor(background);
            toolbar.setContentScrimColor(background);
            toolbar.setStatusBarScrimColor(background);
        }
        final View content = activity.findViewById(R.id.content_parent);
        if (content != null) {
            content.setBackgroundColor(background);
        }
    }

    private static void hideEmptyCategories(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            if (!(preference instanceof PreferenceCategory)) {
                continue;
            }
            final PreferenceCategory category = (PreferenceCategory) preference;
            hideEmptyCategories(category);
            boolean visibleChild = false;
            for (int j = 0; j < category.getPreferenceCount(); j++) {
                if (category.getPreference(j).isVisible()) {
                    visibleChild = true;
                    break;
                }
            }
            if (!visibleChild && category.isVisible()) {
                HIDDEN.add(category);
                category.setVisible(false);
            } else if (visibleChild && !category.isVisible() && HIDDEN.remove(category)) {
                category.setVisible(true);
            }
        }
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

    private static void applyCategoryLayouts(PreferenceGroup group, int layout) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            if (preference instanceof PreferenceCategory) {
                if (!TextUtils.isEmpty(preference.getTitle())
                        && isPlainCategory(preference)) {
                    preference.setLayoutResource(layout);
                }
                applyCategoryLayouts((PreferenceCategory) preference, layout);
            }
        }
    }

    private static void hideSwitchBar(PreferenceFragmentCompat fragment) {
        final Activity activity = fragment.getActivity();
        final View bar = activity != null ? activity.findViewById(R.id.switch_bar) : null;
        if (bar != null && bar.getVisibility() != View.GONE) {
            bar.setVisibility(View.GONE);
        }
    }

    private static void takeOverInsets(PreferenceFragmentCompat fragment) {
        final Activity activity = fragment.getActivity();
        final View root = activity instanceof SettingsActivity
                ? activity.findViewById(android.R.id.content) : null;
        if (root == null) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            view.invalidate();
            return WindowInsetsCompat.CONSUMED;
        });
        root.requestApplyInsets();
    }

    private static void updateStatusArea(PreferenceFragmentCompat fragment, RecyclerView list,
            Palette palette) {
        final Activity activity = fragment.getActivity();
        if (activity == null) {
            return;
        }
        final ViewGroup root = activity.findViewById(android.R.id.content);
        final View content = activity.findViewById(R.id.content_parent);
        if (root == null || content == null) {
            return;
        }
        if (content.getBackground() == null) {
            content.setBackgroundColor(palette.background);
        }
        final WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(root);
        if (!(activity instanceof SettingsActivity) || insets == null) {
            return;
        }
        final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                | WindowInsetsCompat.Type.displayCutout());
        final int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
        final int status = insets.getInsets(WindowInsetsCompat.Type.statusBars()
                | WindowInsetsCompat.Type.captionBar()).top;
        final View switchBar = activity.findViewById(R.id.switch_bar);
        final ViewGroup pinned = fragment.getView() != null
                ? fragment.getView().findViewById(R.id.pinned_header) : null;
        final boolean barOnTop = switchBar != null && switchBar.getVisibility() == View.VISIBLE
                || pinned != null && pinned.getVisibility() == View.VISIBLE
                        && pinned.getChildCount() > 0;
        root.setPadding(bars.left, barOnTop ? status : 0, bars.right, ime);

        final int bottom = ime > 0 ? 0 : bars.bottom;
        if (list.getPaddingBottom() != bottom) {
            list.setClipToPadding(false);
            list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(),
                    bottom);
        }

        boolean behindHeader = false;
        boolean headerShown = false;
        for (int i = 0; i < list.getChildCount(); i++) {
            final View child = list.getChildAt(i);
            if (child.findViewById(R.id.lt_page_back) == null) {
                continue;
            }
            final View card = child.findViewById(R.id.lt_card);
            final int top = Math.round(LightningHomeStyle.dp(card.getContext(), 14))
                    + (barOnTop ? 0 : status);
            if (card.getPaddingTop() != top) {
                card.setPadding(card.getPaddingLeft(), top, card.getPaddingRight(),
                        card.getPaddingBottom());
            }
            behindHeader = !barOnTop && child.getTop() + card.getBottom() > status;
            headerShown = behindHeader;
        }
        if (palette.style == LightningPageStyle.LEDGER) {
            final boolean night = LightningPageStyle.isNight(activity);
            LightningPageStyle.statusIcons(activity, headerShown == night);
        }

        View scrim = root.findViewWithTag(STATUS_SCRIM);
        if (scrim == null) {
            scrim = new View(activity);
            scrim.setTag(STATUS_SCRIM);
            root.addView(scrim, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, status));
        }
        if (scrim.getLayoutParams().height != status) {
            scrim.getLayoutParams().height = status;
            scrim.requestLayout();
        }
        scrim.setTranslationY(-root.getPaddingTop());
        scrim.setBackgroundColor(behindHeader ? palette.header : palette.background);
        scrim.setVisibility(barOnTop || list.canScrollVertically(-1)
                ? View.VISIBLE : View.INVISIBLE);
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
        if (view.findViewById(R.id.lt_page_back) != null) {
            return;
        }
        styleMainSwitch(view);
        if (palette.style == LightningPageStyle.DEFAULT) {
            styleRow(list, view, palette);
        } else {
            palette.style.category(list, view, palette.tone);
            palette.style.row(list, view, palette.tone, findSlider(view) != null
                    || view.findViewById(com.android.internal.R.id.seekbar) != null);
        }
        styleChevron(list, view, palette);
        if (palette.pageId.equals("system")) {
            styleUpdateChip(list, view, palette);
        }
        final View iconView = view.findViewById(android.R.id.icon);
        if (iconView instanceof ImageView && iconView.getVisibility() == View.VISIBLE) {
            final ImageView icon = (ImageView) iconView;
            if (palette.style != LightningPageStyle.DEFAULT && icon.getDrawable() != null
                    && LightningPageStyle.isGlyph(icon.getDrawable())) {
                palette.style.icon(list, view, icon, palette.tone);
            } else {
                icon.setRotation(0);
                styleIcon(icon, list.getChildAdapterPosition(view), palette);
            }
        }
        View switchView = view.findViewById(R.id.switchWidget);
        if (!(switchView instanceof MaterialSwitch)) {
            switchView = view.findViewById(android.R.id.switch_widget);
        }
        if (switchView instanceof MaterialSwitch) {
            styleSwitch((MaterialSwitch) switchView, palette);
        }
        final View seekBar = view.findViewById(com.android.internal.R.id.seekbar);
        if (seekBar instanceof SeekBar && seekBar.getTag(R.id.lt_shape) == null) {
            final SeekBar bar = (SeekBar) seekBar;
            bar.setProgressTintList(ColorStateList.valueOf(palette.accent));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(palette.containerHigh));
            bar.setThumbTintList(ColorStateList.valueOf(palette.accent));
            bar.setTag(R.id.lt_shape, Boolean.TRUE);
        }
        final Slider slider = findSlider(view);
        if (slider != null && slider.getTag(R.id.lt_shape) == null) {
            slider.setTrackActiveTintList(ColorStateList.valueOf(palette.accent));
            slider.setTrackInactiveTintList(ColorStateList.valueOf(palette.containerHigh));
            slider.setThumbTintList(ColorStateList.valueOf(palette.accent));
            slider.setTag(R.id.lt_shape, Boolean.TRUE);
        }
    }

    private static void styleMainSwitch(View view) {
        final View bar = view.findViewById(
                com.android.settingslib.widget.mainswitch.R.id.settingslib_main_switch_bar);
        if (bar == null) {
            return;
        }
        final View frame = bar.findViewById(com.android.settingslib.widget.mainswitch.R.id.frame);
        if (frame == null || !(frame.getParent() instanceof View)) {
            return;
        }
        final View wrapper = (View) frame.getParent();
        if (wrapper.getBackground() != null) {
            wrapper.setBackground(null);
        }
        final int inner = Math.round(LightningHomeStyle.dp(view.getContext(), 14));
        if (frame.getPaddingStart() != inner) {
            frame.setPaddingRelative(inner, frame.getPaddingTop(), frame.getPaddingEnd(),
                    frame.getPaddingBottom());
        }
    }

    static boolean isCardRow(@Nullable Preference preference) {
        if (preference == null || preference instanceof PreferenceCategory
                || preference instanceof LightningPageHeaderPreference) {
            return false;
        }
        final String name = preference.getClass().getSimpleName();
        for (String skip : SKIPPED_ROWS) {
            if (name.contains(skip)) {
                return false;
            }
        }
        return true;
    }

    private static void styleRow(RecyclerView list, View view, Palette palette) {
        if (view instanceof LightningCardFrame
                || !(list.getAdapter() instanceof PreferenceGroupAdapter)) {
            return;
        }
        final PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) list.getAdapter();
        final int position = list.getChildAdapterPosition(view);
        if (position < 0 || position >= adapter.getItemCount()
                || !isCardRow(adapter.getItem(position))) {
            return;
        }
        final Context context = view.getContext();
        final int side = context.getResources().getDimensionPixelSize(R.dimen.lt_screen_margin);
        final int inner = Math.round(LightningHomeStyle.dp(context, 14));
        final ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            final ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
            if (margins.getMarginStart() != side || margins.getMarginEnd() != side) {
                margins.setMarginStart(side);
                margins.setMarginEnd(side);
                view.setLayoutParams(margins);
            }
        }
        final boolean plainRow = view.getClass().getSimpleName().equals("DrawableStateLinearLayout")
                || (view instanceof LinearLayout
                        && view.findViewById(android.R.id.icon_frame) != null);
        if (plainRow && (view.getPaddingStart() != inner || view.getPaddingEnd() != inner)) {
            view.setPaddingRelative(inner, view.getPaddingTop(), inner, view.getPaddingBottom());
        }
    }

    private static void styleChevron(RecyclerView list, View view, Palette palette) {
        if (!(list.getAdapter() instanceof PreferenceGroupAdapter)) {
            return;
        }
        final int position = list.getChildAdapterPosition(view);
        final PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) list.getAdapter();
        if (position < 0 || position >= adapter.getItemCount()) {
            return;
        }
        final Preference preference = adapter.getItem(position);
        final View frameView = view.findViewById(android.R.id.widget_frame);
        if (!isCardRow(preference) || !(frameView instanceof ViewGroup)) {
            return;
        }
        final ViewGroup frame = (ViewGroup) frameView;
        View chevron = null;
        boolean otherWidget = false;
        for (int i = 0; i < frame.getChildCount(); i++) {
            final View child = frame.getChildAt(i);
            if (CHEVRON.equals(child.getTag())) {
                chevron = child;
            } else if (child.getVisibility() != View.GONE) {
                otherWidget = true;
            }
        }
        final boolean wanted = !otherWidget
                && (preference.getFragment() != null || preference.getIntent() != null);
        if (wanted && chevron == null) {
            final ImageView arrow = new ImageView(view.getContext());
            arrow.setImageResource(R.drawable.ic_lt_chevron_right);
            arrow.setImageTintList(ColorStateList.valueOf(palette.onVariant));
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            arrow.setTag(CHEVRON);
            final int size = Math.round(LightningHomeStyle.dp(view.getContext(), 22));
            frame.addView(arrow, new ViewGroup.LayoutParams(size, size));
        } else if (!wanted && chevron != null) {
            frame.removeView(chevron);
        }
        if (wanted && frame.getVisibility() != View.VISIBLE) {
            frame.setVisibility(View.VISIBLE);
        }
    }

    private static void styleUpdateChip(RecyclerView list, View view, Palette palette) {
        if (!(list.getAdapter() instanceof PreferenceGroupAdapter)) {
            return;
        }
        final int position = list.getChildAdapterPosition(view);
        final PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) list.getAdapter();
        if (position < 0 || position >= adapter.getItemCount()) {
            return;
        }
        final Preference preference = adapter.getItem(position);
        final View frameView = view.findViewById(android.R.id.widget_frame);
        final CharSequence summary = preference.getSummary();
        if (!(frameView instanceof ViewGroup) || summary == null
                || !summary.toString().toLowerCase(Locale.ROOT).contains("up to date")) {
            return;
        }
        final ViewGroup frame = (ViewGroup) frameView;
        for (int i = 0; i < frame.getChildCount(); i++) {
            final View child = frame.getChildAt(i);
            if (CHEVRON.equals(child.getTag())) {
                frame.removeView(child);
                i--;
            } else if (UPDATE_CHIP.equals(child.getTag())) {
                return;
            }
        }
        final Context context = view.getContext();
        final TextView chip = new TextView(context);
        chip.setText(R.string.lt_block_up_to_date);
        chip.setTag(UPDATE_CHIP);
        chip.setTextSize(13);
        chip.setTypeface(Typeface.create(context.getString(R.string.lt_font_family), Typeface.NORMAL));
        chip.setFontVariationSettings("'wght' 750");
        chip.setTextColor(palette.onAccent);
        chip.setGravity(Gravity.CENTER);
        final int pad = Math.round(LightningHomeStyle.dp(context, 12));
        chip.setPadding(pad, 0, pad, 0);
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(palette.accent);
        shape.setCornerRadius(LightningHomeStyle.dp(context, 15));
        chip.setBackground(shape);
        frame.addView(chip, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                Math.round(LightningHomeStyle.dp(context, 30))));
        frame.setVisibility(View.VISIBLE);
    }

    private static void styleIcon(ImageView icon, int position, Palette palette) {
        final Drawable drawable = icon.getDrawable();
        if (drawable == null || drawable instanceof BitmapDrawable
                || drawable instanceof AdaptiveIconDrawable || isMulticolor(drawable)) {
            if (icon.getTag(R.id.lt_shape) != null) {
                icon.setBackground(null);
                icon.setImageTintList(null);
                icon.setPadding(0, 0, 0, 0);
                icon.setTag(R.id.lt_shape, null);
            }
            if (drawable instanceof VectorDrawable) {
                icon.setImageTintList(null);
            }
            return;
        }
        final int radiusDp = position % 2 == 0 ? 14 : 20;
        if (Integer.valueOf(radiusDp).equals(icon.getTag(R.id.lt_shape))) {
            return;
        }
        final Context context = icon.getContext();
        final GradientDrawable chip = new GradientDrawable();
        chip.setCornerRadius(LightningHomeStyle.dp(context, radiusDp)
                * context.getResources().getFloat(R.dimen.lt_ui_corner_scale));
        chip.setColor(palette.container);
        icon.setBackground(chip);
        icon.setImageTintList(ColorStateList.valueOf(palette.onContainer));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        final int size = Math.round(LightningHomeStyle.dp(context, 40));
        final int pad = Math.round(LightningHomeStyle.dp(context, 9.5f));
        final ViewGroup.LayoutParams params = icon.getLayoutParams();
        if (params != null && (params.width != size || params.height != size)) {
            params.width = size;
            params.height = size;
            icon.setLayoutParams(params);
        }
        icon.setMaxWidth(size);
        icon.setMaxHeight(size);
        icon.setPadding(pad, pad, pad, pad);
        icon.setTag(R.id.lt_shape, radiusDp);
    }

    static boolean isMulticolor(Drawable drawable) {
        final Drawable.ConstantState state = drawable.getConstantState();
        final Object key = state != null ? state : drawable;
        final Boolean cached = MULTICOLOR.get(key);
        if (cached != null) {
            return cached;
        }
        final int size = 48;
        final Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        try {
            final Drawable copy = state != null ? state.newDrawable().mutate() : drawable;
            if (copy instanceof VectorDrawable) {
                copy.setTintList(null);
            }
            final Rect bounds = copy.copyBounds();
            copy.setBounds(0, 0, size, size);
            copy.draw(new Canvas(bitmap));
            copy.setBounds(bounds);
        } catch (RuntimeException e) {
            bitmap.recycle();
            MULTICOLOR.put(key, false);
            return false;
        }
        final Map<Integer, Integer> counts = new HashMap<>();
        int opaque = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                final int pixel = bitmap.getPixel(x, y);
                if (Color.alpha(pixel) == 255) {
                    opaque++;
                    counts.merge(pixel & 0xF0F0F0, 1, Integer::sum);
                }
            }
        }
        bitmap.recycle();
        int major = 0;
        for (int count : counts.values()) {
            if (opaque > 0 && count * 50 >= opaque) {
                major++;
            }
        }
        final boolean result = major > 1;
        MULTICOLOR.put(key, result);
        return result;
    }

    @Nullable
    private static Slider findSlider(View view) {
        if (view instanceof Slider) {
            return (Slider) view;
        }
        if (view instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                final Slider found = findSlider(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void styleSwitch(MaterialSwitch view, Palette palette) {
        if (view.getTag(R.id.lt_shape) != null) {
            return;
        }
        view.setTrackTintList(new ColorStateList(SWITCH_STATES,
                new int[] {palette.accent, palette.containerHigh}));
        view.setTrackDecorationTintList(new ColorStateList(SWITCH_STATES,
                new int[] {palette.accent, palette.outline}));
        view.setThumbTintList(new ColorStateList(SWITCH_STATES,
                new int[] {palette.onAccent, palette.outline}));
        view.setThumbIconTintList(new ColorStateList(SWITCH_STATES,
                new int[] {palette.accent, palette.containerHigh}));
        view.setTag(R.id.lt_shape, Boolean.TRUE);
    }

    private static final class Palette {
        final String pageId;
        final int container;
        final int onContainer;
        final int accent;
        final int onAccent;
        final int background;
        final int onVariant;
        final int containerHigh;
        final int outline;
        final int header;
        final LightningPageStyle style;
        final LightningPalette.Tone tone;

        Palette(Context context, LightningPages.Page page, LightningPageStyle pageStyle) {
            style = pageStyle;
            tone = page.tone;
            pageId = page.id;
            container = context.getColor(page.tone.container);
            onContainer = context.getColor(page.tone.onContainer);
            accent = context.getColor(page.tone.accent);
            onAccent = context.getColor(page.tone.onAccent);
            background = context.getColor(R.color.lt_bg);
            onVariant = context.getColor(R.color.lt_on_surface_variant);
            containerHigh = context.getColor(R.color.lt_container_high);
            outline = context.getColor(R.color.lt_outline);
            header = style == LightningPageStyle.DEFAULT ? container
                    : style == LightningPageStyle.LEDGER ? accent : background;
        }
    }
}
