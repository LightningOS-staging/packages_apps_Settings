/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
import android.os.UserManager;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.android.internal.lightning.LightningMaterial;
import com.android.settings.R;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.widget.HomeTilePreference;
import com.android.settings.widget.LightningPalette;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class LightningHomeStage extends FrameLayout {

    static final String NETWORK = "top_level_network";
    static final String DEVICES = "top_level_connected_devices";
    static final String THUNDERBOLT = "top_level_thunderbolt";
    static final String WALLPAPER = "top_level_wallpaper";
    static final String DISPLAY = "top_level_display";
    static final String SOUND = "top_level_sound";
    static final String NOTIFICATIONS = "top_level_notifications";
    static final String MODES = "top_level_priority_modes";
    static final String APPS = "top_level_apps";
    static final String BATTERY = "top_level_battery";
    static final String STORAGE = "top_level_storage";
    static final String SYSTEM = "top_level_system";
    static final String ACCESSIBILITY = "top_level_accessibility";
    static final String ABOUT = "top_level_about_device";
    static final String SECURITY = "top_level_security";
    static final String SAFETY_CENTER = "top_level_safety_center";
    static final String PRIVACY = "top_level_privacy";
    static final String LOCATION = "top_level_location";
    static final String EMERGENCY = "top_level_emergency";
    static final String ACCOUNTS = "top_level_accounts";
    static final String ACCOUNTS_BACKUP = "top_level_accounts_and_backup";

    static final int CONNECT = 0;
    static final int STYLE = 1;
    static final int PHONE = 2;
    static final int SAFETY = 3;

    private static final String[][] GROUP_KEYS = {
        {NETWORK, DEVICES},
        {THUNDERBOLT, WALLPAPER, DISPLAY, SOUND, NOTIFICATIONS, MODES, "top_level_communal"},
        {APPS, BATTERY, STORAGE, SYSTEM, ACCESSIBILITY, ABOUT},
        {SAFETY_CENTER, SECURITY, PRIVACY, LOCATION, EMERGENCY, ACCOUNTS, ACCOUNTS_BACKUP,
                "top_level_supervision"},
    };

    private static final String RECENT = "lt_home_recent";

    private final LightningStageLayout mLayout;
    private final FragmentActivity mActivity;
    private final LightningMaterial mMaterial;
    private final Paint mBlob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<String, Preference> mItems = new LinkedHashMap<>();
    private final Map<String, View> mScrollers = new LinkedHashMap<>();
    private final Map<String, int[]> mOffsets = new LinkedHashMap<>();
    private final Runnable mRebuild = this::rebuild;
    private LinearLayout mColumn;
    private LinearLayout mPage;
    private View mSearch;
    private PreferenceGroupAdapter mAdapter;
    private boolean mAnimate = true;
    private boolean mTouching;
    private boolean mPending;

    private final RecyclerView.AdapterDataObserver mObserver =
            new RecyclerView.AdapterDataObserver() {
                @Override
                public void onChanged() {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeChanged(int positionStart, int itemCount) {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeInserted(int positionStart, int itemCount) {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeRemoved(int positionStart, int itemCount) {
                    scheduleRebuild();
                }

                @Override
                public void onItemRangeMoved(int fromPosition, int toPosition, int itemCount) {
                    scheduleRebuild();
                }
            };

    LightningHomeStage(FragmentActivity activity, LightningStageLayout layout) {
        super(activity);
        mActivity = activity;
        mLayout = layout;
        mMaterial = LightningMaterial.get(activity);
        setBackgroundColor(color(R.color.lt_bg));
        setWillNotDraw(false);
    }

    void bind(PreferenceGroupAdapter adapter) {
        unbind();
        mAdapter = adapter;
        adapter.registerAdapterDataObserver(mObserver);
        rebuild();
    }

    void unbind() {
        removeCallbacks(mRebuild);
        if (mAdapter != null) {
            mAdapter.unregisterAdapterDataObserver(mObserver);
            mAdapter = null;
        }
    }

    void scheduleRebuild() {
        removeCallbacks(mRebuild);
        post(mRebuild);
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus && mAdapter != null) {
            scheduleRebuild();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        final int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            mTouching = true;
        }
        final boolean handled = super.dispatchTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            mTouching = false;
            if (mPending) {
                mPending = false;
                scheduleRebuild();
            }
        }
        return handled;
    }

    private void rebuild() {
        if (mAdapter == null) {
            return;
        }
        if (mTouching) {
            mPending = true;
            return;
        }
        mItems.clear();
        for (int i = 0; i < mAdapter.getItemCount(); i++) {
            final Preference preference = mAdapter.getItem(i);
            if (preference != null && !(preference instanceof PreferenceGroup)) {
                final String key = preference.getKey();
                mItems.put(key != null ? key : "lt_item_" + i, preference);
            }
        }
        for (Map.Entry<String, View> scroller : mScrollers.entrySet()) {
            mOffsets.put(scroller.getKey(), new int[] {
                    scroller.getValue().getScrollX(), scroller.getValue().getScrollY()});
        }
        mScrollers.clear();
        if (mSearch != null && mSearch.getParent() instanceof ViewGroup) {
            ((ViewGroup) mSearch.getParent()).removeView(mSearch);
        }
        removeAllViews();
        mColumn = null;
        mPage = null;
        if (mItems.isEmpty()) {
            return;
        }
        mLayout.build(this);
        if (mAnimate && mPage != null) {
            mAnimate = false;
            enter(mPage);
        }
    }

    private void enter(ViewGroup parent) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            final View child = parent.getChildAt(i);
            final float alpha = child.getAlpha();
            child.setAlpha(0f);
            child.setTranslationY(dp(20));
            child.animate()
                    .alpha(alpha)
                    .translationY(0f)
                    .setStartDelay(Math.min(i, 12) * 30L)
                    .setDuration(450)
                    .setInterpolator(new PathInterpolator(0.2f, 1.2f, 0.4f, 1f))
                    .start();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mMaterial.isStock() || getWidth() == 0) {
            return;
        }
        final int[] colors = {android.R.color.system_accent1_400,
                android.R.color.system_accent3_400, android.R.color.system_accent2_400,
                android.R.color.system_accent1_600};
        final float[][] spots = {{0.12f, 0.12f}, {0.92f, 0.34f}, {0.2f, 0.72f}, {0.88f, 0.94f}};
        final float radius = getWidth() * 0.7f;
        for (int i = 0; i < colors.length; i++) {
            final float x = getWidth() * spots[i][0];
            final float y = getHeight() * spots[i][1];
            final int tint = color(colors[i]);
            mBlob.setShader(new RadialGradient(x, y, radius,
                    new int[] {(tint & 0x00FFFFFF) | 0x8C000000, tint & 0x00FFFFFF},
                    new float[] {0.25f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y, radius, mBlob);
        }
    }

    boolean isShort() {
        return getResources().getConfiguration().screenHeightDp < 600;
    }

    LinearLayout page() {
        final LinearLayout column = root();
        final ScrollView scroller = new ScrollView(getContext());
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setFillViewport(true);
        mPage = column();
        mPage.setPadding(dp(16), dp(18), dp(16), dp(32));
        scroller.addView(mPage, new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        column.addView(scroller, 0, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, 0, 1));
        keep(scroller, "page");
        return mPage;
    }

    LinearLayout fixed() {
        if (isShort()) {
            return page();
        }
        final LinearLayout column = root();
        mPage = column();
        mPage.setPadding(dp(16), dp(18), dp(16), dp(8));
        column.addView(mPage, 0, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, 0, 1));
        return mPage;
    }

    void foot(View view, int height) {
        final int size = height > 0 ? dp(height) : height;
        if (isShort()) {
            final LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, size);
            params.topMargin = dp(12);
            mPage.addView(view, params);
        } else {
            root().addView(view, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, size));
        }
    }

    private LinearLayout root() {
        if (mColumn == null) {
            mColumn = column();
            addView(mColumn, new LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }
        return mColumn;
    }

    void keep(View scroller, String tag) {
        mScrollers.put(tag, scroller);
        final int[] offset = mOffsets.get(tag);
        if (offset != null) {
            scroller.post(() -> scroller.scrollTo(offset[0], offset[1]));
        }
    }

    boolean hasOffset(String tag) {
        return mOffsets.containsKey(tag);
    }

    Preference find(String key) {
        return mItems.get(key);
    }

    String key(Preference preference) {
        for (Map.Entry<String, Preference> item : mItems.entrySet()) {
            if (item.getValue() == preference) {
                return item.getKey();
            }
        }
        return "";
    }

    List<Preference> group(int group) {
        final List<Preference> items = new ArrayList<>();
        for (String key : GROUP_KEYS[group]) {
            final Preference preference = mItems.get(key);
            if (preference != null) {
                items.add(preference);
            }
        }
        if (group == PHONE) {
            final List<String> known = new ArrayList<>();
            for (String[] keys : GROUP_KEYS) {
                known.addAll(Arrays.asList(keys));
            }
            for (Map.Entry<String, Preference> item : mItems.entrySet()) {
                if (!known.contains(item.getKey())) {
                    items.add(item.getValue());
                }
            }
        }
        return items;
    }

    List<Preference> all() {
        final List<Preference> items = new ArrayList<>();
        for (int i = CONNECT; i <= SAFETY; i++) {
            items.addAll(group(i));
        }
        return items;
    }

    List<Preference> ordered(String... keys) {
        final List<Preference> items = new ArrayList<>();
        for (String key : keys) {
            final Preference preference = mItems.get(key);
            if (preference != null) {
                items.add(preference);
            }
        }
        for (Preference preference : all()) {
            if (!items.contains(preference)) {
                items.add(preference);
            }
        }
        return items;
    }

    static List<Preference> without(List<Preference> items, String... keys) {
        final List<Preference> rest = new ArrayList<>(items);
        rest.removeIf(preference -> Arrays.asList(keys).contains(preference.getKey()));
        return rest;
    }

    void open(Preference preference) {
        remember(preference);
        preference.performClick();
    }

    void open(Preference preference, String action) {
        final Intent intent = action != null
                ? new Intent(action).setPackage(getContext().getPackageName()) : null;
        if (intent == null || !preference.isEnabled()
                || getContext().getPackageManager().resolveActivity(intent, 0) == null) {
            open(preference);
            return;
        }
        remember(preference);
        mActivity.startActivity(intent);
    }

    private SharedPreferences recents() {
        final UserManager users = getContext().getSystemService(UserManager.class);
        return users.isUserUnlocked()
                ? getContext().getSharedPreferences(RECENT, Context.MODE_PRIVATE) : null;
    }

    private void remember(Preference preference) {
        final SharedPreferences store = recents();
        if (store == null) {
            return;
        }
        final List<String> keys = new ArrayList<>(recentKeys());
        keys.remove(key(preference));
        keys.add(0, key(preference));
        store.edit().putString(RECENT,
                String.join(",", keys.subList(0, Math.min(keys.size(), 4)))).apply();
    }

    List<String> recentKeys() {
        final SharedPreferences store = recents();
        final String value = store != null ? store.getString(RECENT, "") : "";
        return value.isEmpty() ? Collections.emptyList() : Arrays.asList(value.split(","));
    }

    LightningPalette.Entry entry(Preference preference) {
        return LightningPalette.forHomeKey(preference.getKey());
    }

    CharSequence summary(Preference preference) {
        if (preference instanceof HomeTilePreference) {
            final CharSequence live = ((HomeTilePreference) preference).getLiveSummary();
            if (!TextUtils.isEmpty(live)) {
                return live;
            }
        }
        return preference.getSummary();
    }

    CharSequence shortTitle(Preference preference) {
        final String key = preference.getKey() != null ? preference.getKey() : "";
        switch (key) {
            case NETWORK:
                return str(R.string.lt_short_network);
            case DEVICES:
                return str(R.string.lt_short_devices);
            case APPS:
                return str(R.string.lt_short_apps);
            case DISPLAY:
                return str(R.string.lt_short_display);
            case SOUND:
                return str(R.string.lt_short_sound);
            case BATTERY:
                return str(R.string.lt_short_battery);
            case STORAGE:
                return str(R.string.lt_short_storage);
            case WALLPAPER:
                return str(R.string.lt_short_wallpaper);
            case SECURITY:
                return str(R.string.lt_short_security);
            case SYSTEM:
                return str(R.string.lt_short_system);
            case ABOUT:
                return str(R.string.lt_short_about);
            default:
                return preference.getTitle() != null ? preference.getTitle() : "";
        }
    }

    Intent batteryIntent() {
        return getContext().registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    int batteryPercent() {
        final Intent intent = batteryIntent();
        if (intent == null) {
            return 0;
        }
        final int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        return scale > 0 ? Math.round(
                intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100f / scale) : 0;
    }

    String str(int res, Object... args) {
        return getContext().getString(res, args);
    }

    int color(int res) {
        return getContext().getColor(res);
    }

    int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    int material(int color) {
        return mMaterial.color(getContext(), color, true);
    }

    private boolean accent(int color) {
        for (Preference preference : mItems.values()) {
            if (color(entry(preference).tone.accent) == color) {
                return true;
            }
        }
        return false;
    }

    GradientDrawable shape(int color, float topLeft, float topRight, float bottomRight,
            float bottomLeft) {
        final boolean tinted = accent(color);
        final GradientDrawable shape = new GradientDrawable();
        shape.setColor(tinted ? color : material(color));
        LightningPalette.shape(getContext(), shape, LightningPalette.radii(
                dp(topLeft), dp(topRight), dp(bottomRight), dp(bottomLeft)));
        if (!mMaterial.isStock() && !tinted && Color.alpha(color) != 0) {
            shape.setStroke(dp(mMaterial.rimWidthDp()), mMaterial.rimColors(getContext())[0]);
        }
        return shape;
    }

    GradientDrawable shape(int color, float radius) {
        return shape(color, radius, radius, radius, radius);
    }

    Drawable pressable(Drawable shape) {
        return new RippleDrawable(
                ColorStateList.valueOf(color(R.color.lt_ripple)), shape, shape);
    }

    void tap(View view, Runnable action) {
        view.setClickable(true);
        view.setFocusable(true);
        final StateListAnimator animator = new StateListAnimator();
        animator.addState(new int[] {android.R.attr.state_pressed}, scale(view, 0.96f));
        animator.addState(new int[0], scale(view, 1f));
        view.setStateListAnimator(animator);
        view.setOnClickListener(v -> action.run());
    }

    private ObjectAnimator scale(View view, float to) {
        return ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, to),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, to)).setDuration(150);
    }

    void link(View view, Preference preference) {
        view.setAlpha(preference.isEnabled() ? 1f : 0.5f);
        tap(view, () -> open(preference));
    }

    LinearLayout column() {
        final LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    LinearLayout line() {
        final LinearLayout line = new LinearLayout(getContext());
        line.setGravity(Gravity.CENTER_VERTICAL);
        return line;
    }

    static LinearLayout.LayoutParams size(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    LinearLayout.LayoutParams full(int top) {
        final LinearLayout.LayoutParams params = size(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(top);
        return params;
    }

    LinearLayout.LayoutParams weighted(int start) {
        final LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        params.setMarginStart(dp(start));
        return params;
    }

    TextView text(CharSequence value, float sp, int weight, int color) {
        final TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(sp);
        view.setTypeface(Typeface.create(str(R.string.lt_font_family), Typeface.NORMAL));
        view.setFontVariationSettings("'wght' " + weight);
        view.setTextColor(color);
        return view;
    }

    TextView single(CharSequence value, float sp, int weight, int color) {
        final TextView view = text(value, sp, weight, color);
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    LinearLayout texts(CharSequence title, CharSequence summary, int titleColor,
            int summaryColor) {
        final LinearLayout texts = column();
        texts.addView(text(title, 16, 620, titleColor));
        if (!TextUtils.isEmpty(summary)) {
            final TextView view = text(summary, 13, 500, summaryColor);
            view.setMaxLines(2);
            view.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(view);
        }
        return texts;
    }

    ImageView image(int res, int tint) {
        final ImageView view = new ImageView(getContext());
        view.setImageResource(res);
        view.setImageTintList(ColorStateList.valueOf(tint));
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    ImageView glyph(Preference preference, int tint) {
        final LightningPalette.Entry entry = entry(preference);
        if (entry.icon != 0) {
            return image(entry.icon, tint);
        }
        final ImageView view = new ImageView(getContext());
        final Drawable icon = preference.getIcon();
        if (icon != null && icon.getConstantState() != null) {
            view.setImageDrawable(icon.getConstantState().newDrawable(getResources()));
        }
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    View badge(Preference preference, int size, int shapeColor, int glyphColor) {
        final FrameLayout badge = new FrameLayout(getContext());
        badge.addView(image(entry(preference).shape, shapeColor),
                new LayoutParams(dp(size), dp(size)));
        badge.addView(glyph(preference, glyphColor),
                new LayoutParams(dp(size / 2), dp(size / 2), Gravity.CENTER));
        badge.setLayoutParams(size(dp(size), dp(size)));
        return badge;
    }

    View badge(Preference preference, int size) {
        final LightningPalette.Tone tone = entry(preference).tone;
        return badge(preference, size, color(tone.accent), color(tone.onAccent));
    }

    View avatar(int size) {
        final UserManager users = getContext().getSystemService(UserManager.class);
        final String name = users.getUserName();
        final FrameLayout avatar = new FrameLayout(getContext());
        avatar.addView(image(R.drawable.lt_shape_cookie, color(R.color.lt_wallpaper_accent)),
                new LayoutParams(dp(size), dp(size)));
        final TextView letter = text(TextUtils.isEmpty(name)
                        ? "" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(),
                size * 0.38f, 800, color(R.color.lt_wallpaper_on_accent));
        letter.setGravity(Gravity.CENTER);
        avatar.addView(letter, new LayoutParams(dp(size), dp(size)));
        avatar.setLayoutParams(size(dp(size), dp(size)));
        return avatar;
    }

    void openAccount() {
        Preference preference = find(ACCOUNTS);
        if (preference == null) {
            preference = find(ACCOUNTS_BACKUP);
        }
        if (preference == null) {
            preference = find(ABOUT);
        }
        if (preference != null) {
            open(preference);
        }
    }

    View account() {
        final LinearLayout row = line();
        row.setPadding(dp(12), dp(10), dp(16), dp(10));
        row.setBackground(pressable(shape(color(R.color.lt_surface), 36)));
        row.addView(avatar(48));
        row.addView(texts(getContext().getSystemService(UserManager.class).getUserName(),
                str(R.string.lt_stage_account_summary), color(R.color.lt_on_surface),
                color(R.color.lt_on_surface_variant)), weighted(14));
        row.addView(image(R.drawable.ic_lt_chevron_right,
                color(R.color.lt_on_surface_variant)), size(dp(22), dp(22)));
        tap(row, this::openAccount);
        return row;
    }

    View search() {
        if (mSearch == null) {
            final FrameLayout wrapper = new FrameLayout(getContext());
            final View bar = mActivity.getLayoutInflater()
                    .inflate(R.layout.lt_search_bar, wrapper, false);
            bar.setFocusedByDefault(false);
            bar.setBackground(pressable(shape(color(R.color.lt_container_high), 28)));
            wrapper.addView(bar);
            FeatureFactory.getFeatureFactory().getSearchFeatureProvider()
                    .initSearchToolbar(mActivity, bar, SettingsEnums.SETTINGS_HOMEPAGE);
            mSearch = wrapper;
        }
        if (mSearch.getParent() instanceof ViewGroup) {
            ((ViewGroup) mSearch.getParent()).removeView(mSearch);
        }
        return mSearch;
    }

    View title(CharSequence title, CharSequence kicker) {
        final LinearLayout column = column();
        column.setPadding(dp(4), dp(6), dp(4), 0);
        final LinearLayout top = line();
        top.addView(image(R.drawable.ic_lt_bolt, color(R.color.lt_thunder_accent)),
                size(dp(16), dp(16)));
        final TextView small = text(kicker, 12, 800, color(R.color.lt_on_surface_variant));
        small.setAllCaps(true);
        small.setLetterSpacing(0.15f);
        small.setPadding(dp(4), 0, 0, 0);
        top.addView(small);
        column.addView(top);
        final TextView big = text(title, 42, 650, color(R.color.lt_on_surface));
        big.setFontVariationSettings("'wght' 650, 'wdth' 112, 'opsz' 144");
        big.setLetterSpacing(-0.024f);
        big.setIncludeFontPadding(false);
        big.setAccessibilityHeading(true);
        column.addView(big);
        return column;
    }

    void header(LinearLayout page, CharSequence title, CharSequence kicker) {
        page.addView(title(title, kicker), full(0));
        page.addView(account(), full(12));
        page.addView(search(), full(12));
    }

    void header(LinearLayout page) {
        header(page, str(R.string.lt_home_title), str(R.string.lt_home_kicker));
    }

    View label(CharSequence title) {
        final TextView label = text(title, 12, 800, color(R.color.lt_on_surface_variant));
        label.setAllCaps(true);
        label.setLetterSpacing(0.15f);
        label.setPadding(dp(8), dp(8), dp(8), dp(2));
        label.setAccessibilityHeading(true);
        return label;
    }

    void banner(LinearLayout page) {
        final Preference preference = find(THUNDERBOLT);
        if (preference == null) {
            return;
        }
        final int on = color(R.color.lt_thunder_on_accent);
        final LinearLayout banner = line();
        banner.setPadding(dp(16), dp(14), dp(16), dp(14));
        banner.setBackground(pressable(shape(color(R.color.lt_thunder_accent), 32)));
        banner.addView(badge(preference, 48, on, color(R.color.lt_thunder_accent)));
        final LinearLayout texts = column();
        texts.addView(text(preference.getTitle(), 18, 760, on));
        texts.addView(text(str(R.string.lt_stage_thunderbolt_summary), 13, 600, on));
        banner.addView(texts, weighted(14));
        banner.addView(image(R.drawable.ic_lt_arrow_forward, on), size(dp(24), dp(24)));
        link(banner, preference);
        page.addView(banner, full(12));
    }

    View row(Preference preference, float top, float bottom) {
        final LinearLayout row = line();
        row.setMinimumHeight(dp(68));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.setBackground(pressable(shape(color(R.color.lt_surface), top, top, bottom, bottom)));
        row.addView(badge(preference, 42));
        row.addView(texts(preference.getTitle(), summary(preference),
                color(R.color.lt_on_surface), color(R.color.lt_on_surface_variant)),
                weighted(14));
        link(row, preference);
        return row;
    }

    void rows(LinearLayout page, List<Preference> items, CharSequence title) {
        if (items.isEmpty()) {
            return;
        }
        if (title != null) {
            page.addView(label(title), full(12));
        }
        for (int i = 0; i < items.size(); i++) {
            page.addView(row(items.get(i), i == 0 ? 28 : 8, i == items.size() - 1 ? 28 : 8),
                    full(i > 0 ? 3 : title != null ? 6 : 12));
        }
    }

    View chip(CharSequence title, int icon, int background, int foreground, float radius) {
        final LinearLayout chip = line();
        chip.setMinimumHeight(dp(40));
        chip.setPadding(dp(12), 0, dp(14), 0);
        chip.setBackground(pressable(shape(background, radius)));
        if (icon != 0) {
            final LinearLayout.LayoutParams params = size(dp(17), dp(17));
            params.setMarginEnd(dp(6));
            chip.addView(image(icon, foreground), params);
        }
        chip.addView(single(title, 13, 650, foreground));
        return chip;
    }

    View button(CharSequence title, int background, int foreground, float radius) {
        final TextView button = single(title, 14, 750, foreground);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(48));
        button.setPadding(dp(18), dp(4), dp(18), dp(4));
        button.setBackground(pressable(shape(background, radius)));
        return button;
    }

    View shortcut(Preference preference, LightningHomeShortcuts.Shortcut shortcut,
            float radius) {
        final LinearLayout row = line();
        row.setMinimumHeight(dp(44));
        row.setPadding(dp(14), dp(4), dp(14), dp(4));
        row.setBackground(pressable(shape(color(R.color.lt_surface), radius)));
        row.addView(image(shortcut.icon, color(entry(preference).tone.accent)),
                size(dp(19), dp(19)));
        row.addView(single(str(shortcut.title), 14, 620, color(R.color.lt_on_surface)),
                weighted(10));
        tap(row, () -> open(preference, shortcut.action));
        return row;
    }
}
