/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget;

import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MAX;
import static com.android.settingslib.display.BrightnessUtils.GAMMA_SPACE_MIN;
import static com.android.settingslib.display.BrightnessUtils.convertGammaToLinearFloat;
import static com.android.settingslib.display.BrightnessUtils.convertLinearToGammaFloat;

import android.app.NotificationManager;
import android.app.UiModeManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.hardware.display.BrightnessInfo;
import android.hardware.display.DisplayManager;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.text.format.Formatter;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;

import com.android.internal.widget.LockPatternUtils;
import com.android.settings.R;
import com.android.settingslib.fuelgauge.BatteryStatus;
import com.android.settingslib.widget.UsageProgressBarPreference;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class LightningPageBlocks {

    private static final String TAG = "LightningPageBlocks";
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long REFRESH_DELAY = 700;
    static final String BLOCK_BRIGHTNESS = "brightness";
    static final String BLOCK_APPEARANCE = "appearance";
    static final String BLOCK_VOLUME = "volume";
    static final String BLOCK_LINKS = "links";

    private final Context mContext;
    private final LightningPages.Page mPage;
    private final PreferenceScreen mScreen;
    private final ViewGroup mContainer;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final float mDensity;
    private final int mContainerColor;
    private final int mOnContainer;
    private final int mAccent;
    private final int mOnAccent;
    private final int mSurface;
    private final int mContainerLow;
    private final int mContainerHigh;
    private final int mOnSurface;
    private final int mOnVariant;
    private final int mOutline;
    private final Typeface mFont;

    LightningPageBlocks(Context context, LightningPages.Page page, PreferenceScreen screen,
            ViewGroup container) {
        mContext = context;
        mPage = page;
        mScreen = screen;
        mContainer = container;
        mDensity = context.getResources().getDisplayMetrics().density;
        mContainerColor = context.getColor(page.tone.container);
        mOnContainer = context.getColor(page.tone.onContainer);
        mAccent = context.getColor(page.tone.accent);
        mOnAccent = context.getColor(page.tone.onAccent);
        mSurface = context.getColor(R.color.lt_surface);
        mContainerLow = context.getColor(R.color.lt_container);
        mContainerHigh = context.getColor(R.color.lt_container_high);
        mOnSurface = context.getColor(R.color.lt_on_surface);
        mOnVariant = context.getColor(R.color.lt_on_surface_variant);
        mOutline = context.getColor(R.color.lt_outline);
        mFont = Typeface.create(context.getString(R.string.lt_font_family), Typeface.NORMAL);
    }

    static void prepare(PreferenceScreen screen, LightningPages.Page page) {
        if (page.extension != null) {
            page.extension.prepare(screen, page);
            return;
        }
        if (page.id.equals("battery") || page.id.equals("storage")) {
            hideProgressHeaders(screen);
            hide(screen, "battery_header");
        }
        if (page.id.equals("display")) {
            hide(screen, "brightness");
            hide(screen, "dark_ui_mode");
            insertBlock(screen, "category_brightness", page, BLOCK_BRIGHTNESS);
            insertBlock(screen, "category_key_appearance", page, BLOCK_APPEARANCE);
        }
        if (page.id.equals("apps")) {
            final Preference recent = screen.findPreference("recent_apps_category");
            if (recent != null) {
                recent.setTitle(null);
            }
        }
        if (page.id.equals("moreinfo")) {
            hide(screen, "lightning_logo");
            hide(screen, "build_number");
            hide(screen, "legal_container");
            hide(screen, "radio_info_settings");
            appendBlock(screen, page, BLOCK_LINKS);
        }
        if (page.id.equals("sound")) {
            for (String key : VOLUME_KEYS) {
                hide(screen, key);
            }
            insertBlock(screen, "volume_controls_category", page, BLOCK_VOLUME);
        }
        if (page.id.equals("security")) {
            addSecurityRows(screen);
        }
    }

    private static void hideProgressHeaders(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            if (preference instanceof UsageProgressBarPreference) {
                preference.setVisible(false);
            } else if (preference instanceof PreferenceGroup) {
                hideProgressHeaders((PreferenceGroup) preference);
            }
        }
    }

    private static void insertBlock(PreferenceScreen screen, String categoryKey,
            LightningPages.Page page, String block) {
        final Preference category = screen.findPreference(categoryKey);
        final String key = "lt_block_" + block;
        if (category instanceof PreferenceGroup && screen.findPreference(key) == null) {
            final LightningBlockPreference preference =
                    new LightningBlockPreference(category.getContext(), page, block);
            preference.setKey(key);
            preference.setOrder(-1);
            ((PreferenceGroup) category).addPreference(preference);
        }
    }

    private static final String[] VOLUME_KEYS = {"media_volume", "call_volume",
            "separate_ring_volume", "ring_volume", "notification_volume", "alarm_volume"};

    private static void appendBlock(PreferenceScreen screen, LightningPages.Page page,
            String block) {
        final String key = "lt_block_" + block;
        if (screen.findPreference(key) != null) {
            return;
        }
        int highest = 0;
        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            final int order = screen.getPreference(i).getOrder();
            if (order != Preference.DEFAULT_ORDER && order > highest) {
                highest = order;
            }
        }
        final LightningBlockPreference preference =
                new LightningBlockPreference(screen.getContext(), page, block);
        preference.setKey(key);
        preference.setOrder(Math.min(highest, 1_000_000) + 1);
        screen.addPreference(preference);
    }

    private static void addSecurityRows(PreferenceScreen screen) {
        if (screen.findPreference("lt_privacy_category") != null) {
            return;
        }
        final Context context = screen.getContext();
        final PreferenceCategory privacy = new PreferenceCategory(context);
        privacy.setKey("lt_privacy_category");
        privacy.setTitle(R.string.lt_page_privacy_category);
        privacy.setOrder(1_000_001);
        screen.addPreference(privacy);
        final Preference controls = new Preference(context);
        controls.setKey("lt_privacy_controls");
        controls.setTitle(R.string.lt_page_privacy_controls);
        controls.setSummary(R.string.lt_page_privacy_controls_summary);
        controls.setIcon(R.drawable.ic_lt_tune);
        controls.setFragment("com.android.settings.privacy.PrivacyControlsFragment");
        privacy.addPreference(controls);
        final Preference dashboard = new Preference(context);
        dashboard.setKey("lt_privacy_dashboard");
        dashboard.setTitle(R.string.lt_page_privacy_dashboard);
        dashboard.setSummary(R.string.lt_page_privacy_dashboard_summary);
        dashboard.setIcon(R.drawable.ic_lt_dashboard);
        dashboard.setIntent(new Intent("android.intent.action.REVIEW_PERMISSION_USAGE"));
        privacy.addPreference(dashboard);
        final PreferenceCategory other = new PreferenceCategory(context);
        other.setKey("lt_other_category");
        other.setTitle(R.string.lt_page_other_category);
        other.setOrder(1_000_002);
        screen.addPreference(other);
        final Preference more = new Preference(context);
        more.setKey("lt_more_security");
        more.setTitle(R.string.lt_page_more_security);
        more.setSummary(R.string.lt_page_more_security_summary);
        more.setIcon(R.drawable.ic_lt_more_horiz);
        more.setIntent(new Intent("android.intent.action.SAFETY_CENTER"));
        other.addPreference(more);
    }

    static void maintain(PreferenceScreen screen, LightningPages.Page page) {
        if (page.extension != null) {
            page.extension.maintain(screen, page);
            return;
        }
        if (page.id.equals("display")) {
            hide(screen, "brightness");
            hide(screen, "dark_ui_mode");
        }
        if (page.id.equals("sound")) {
            for (String key : VOLUME_KEYS) {
                hide(screen, key);
            }
        }
        if (page.id.equals("moreinfo")) {
            hide(screen, "legal_container");
            hide(screen, "radio_info_settings");
        }
        if (!page.id.equals("apps")) {
            return;
        }
        final Preference recent = screen.findPreference("recent_apps_category");
        if (recent instanceof PreferenceGroup) {
            final PreferenceGroup group = (PreferenceGroup) recent;
            for (int i = 0; i < group.getPreferenceCount(); i++) {
                final Preference child = group.getPreference(i);
                if (!"see_all_apps".equals(child.getKey()) && child.isVisible()) {
                    child.setVisible(false);
                }
            }
        }
    }

    private static void hide(PreferenceScreen screen, String key) {
        final Preference preference = screen.findPreference(key);
        if (preference != null && preference.isVisible()) {
            preference.setVisible(false);
        }
    }

    static boolean hidesSwitchBar(LightningPages.Page page) {
        return page.id.equals("location");
    }

    void build() {
        mHandler.removeCallbacksAndMessages(null);
        mContainer.removeAllViews();
        switch (mPage.id) {
            case "network":
                buildNetwork();
                break;
            case "devices":
                buildDevices();
                break;
            case "apps":
                buildApps();
                break;
            case "sound":
                buildSound();
                break;
            case "modes":
                buildModes();
                break;
            case "storage":
                buildStorage();
                break;
            case "battery":
                buildBattery();
                break;
            case "location":
                buildLocation();
                break;
            case "safety":
                buildSafety();
                break;
            case "moreinfo":
                buildBuildNumber();
                break;
            case "security":
                buildSecurity();
                break;
            default:
                if (mPage.extension != null) {
                    mPage.extension.build(mContext, mPage, mScreen, mContainer);
                }
                break;
        }
        mContainer.setVisibility(mContainer.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void refreshLater() {
        mHandler.postDelayed(() -> {
            if (mContainer.isAttachedToWindow()) {
                build();
            }
        }, REFRESH_DELAY);
    }

    private int dp(float value) {
        return Math.round(value * mDensity);
    }

    private String str(int res) {
        return mContext.getString(res);
    }

    private TextView text(CharSequence value, float sp, int weight, int color) {
        final TextView view = new TextView(mContext);
        view.setText(value);
        view.setTextSize(sp);
        view.setTypeface(mFont);
        view.setFontVariationSettings("'wght' " + weight);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        return view;
    }

    private GradientDrawable shape(int color, float tl, float tr, float br, float bl) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        LightningPalette.shape(mContext, drawable,
                LightningPalette.radii(dp(tl), dp(tr), dp(br), dp(bl)));
        return drawable;
    }

    private Drawable pressable(GradientDrawable shape) {
        return new RippleDrawable(ColorStateList.valueOf(mContext.getColor(R.color.lt_ripple)),
                shape, shape);
    }

    private ImageView icon(int res, int sizeDp, int color) {
        final ImageView view = new ImageView(mContext);
        view.setImageResource(res);
        view.setImageTintList(ColorStateList.valueOf(color));
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return view;
    }

    private LinearLayout.LayoutParams blockParams() {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (mContainer.getChildCount() > 0) {
            params.topMargin = dp(12);
        }
        return params;
    }

    private LinearLayout surfaceCard(int padH, int padV) {
        final LinearLayout card = new LinearLayout(mContext);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(shape(mSurface, 32, 32, 32, 32));
        card.setPadding(dp(padH), dp(padV), dp(padH), dp(padV));
        return card;
    }

    private void label(int res) {
        final LinearLayout row = new LinearLayout(mContext);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(8), 0);
        final View diamond = new View(mContext);
        final GradientDrawable mark = new GradientDrawable();
        mark.setColor(mAccent);
        mark.setCornerRadius(dp(3));
        diamond.setBackground(mark);
        diamond.setRotation(45);
        row.addView(diamond, new LinearLayout.LayoutParams(dp(9), dp(9)));
        final TextView title = text(str(res), 12, 800, mOnVariant);
        title.setAllCaps(true);
        title.setLetterSpacing(0.15f);
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(dp(10));
        row.addView(title, params);
        mContainer.addView(row, blockParams());
        final View spacer = new View(mContext);
        mContainer.addView(spacer, new LinearLayout.LayoutParams(1, dp(6)));
    }

    private static final class Card {
        final int icon;
        final CharSequence title;
        final CharSequence value;
        final boolean on;
        final Runnable action;

        Card(int icon, CharSequence title, CharSequence value, boolean on, Runnable action) {
            this.icon = icon;
            this.title = title;
            this.value = value;
            this.on = on;
            this.action = action;
        }
    }

    private void cards(List<Card> cards) {
        final HorizontalScrollView scroll = new HorizontalScrollView(mContext);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(16), 0, dp(16), 0);
        final LinearLayout row = new LinearLayout(mContext);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < cards.size(); i++) {
            final Card card = cards.get(i);
            final boolean first = i == 0;
            final boolean last = i == cards.size() - 1;
            final int bg = card.on ? mAccent : mContainerHigh;
            final int fg = card.on ? mOnAccent : mOnSurface;
            final LinearLayout view = new LinearLayout(mContext);
            view.setOrientation(LinearLayout.VERTICAL);
            view.setPadding(dp(16), dp(16), dp(16), dp(16));
            final GradientDrawable background = shape(bg, first ? 32 : 12, last ? 32 : 12,
                    last ? 32 : 12, first ? 32 : 12);
            view.setBackground(card.action != null ? pressable(background) : background);
            view.addView(icon(card.icon, 28, fg));
            final View spacer = new View(mContext);
            view.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));
            final TextView title = text(card.title, 16, 700, fg);
            title.setMaxLines(1);
            title.setEllipsize(TextUtils.TruncateAt.END);
            view.addView(title);
            final TextView value = text(card.value, 13, 600, fg);
            value.setAlpha(0.8f);
            value.setMaxLines(1);
            value.setEllipsize(TextUtils.TruncateAt.END);
            final LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            valueParams.topMargin = dp(3);
            view.addView(value, valueParams);
            view.setContentDescription(TextUtils.concat(card.title, ", ", card.value));
            if (card.action != null) {
                view.setClickable(true);
                view.setFocusable(true);
                view.setOnClickListener(v -> card.action.run());
            }
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(150),
                    dp(132));
            if (!last) {
                params.setMarginEnd(dp(8));
            }
            row.addView(view, params);
        }
        scroll.addView(row);
        final LinearLayout.LayoutParams params = blockParams();
        params.setMarginStart(-dp(16));
        params.setMarginEnd(-dp(16));
        mContainer.addView(scroll, params);
    }

    private interface Pick {
        void onPick(int index);
    }

    private void segmented(int[][] items, int selected, Pick pick) {
        final LinearLayout card = surfaceCard(14, 14);
        card.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < items.length; i++) {
            final boolean on = i == selected;
            final boolean first = i == 0;
            final boolean last = i == items.length - 1;
            final float start = on ? 26 : first ? 26 : 10;
            final float end = on ? 26 : last ? 26 : 10;
            final LinearLayout button = new LinearLayout(mContext);
            button.setOrientation(LinearLayout.VERTICAL);
            button.setGravity(Gravity.CENTER);
            button.setBackground(pressable(shape(on ? mAccent : mContainerHigh, start, end, end,
                    start)));
            final int fg = on ? mOnAccent : mOnSurface;
            button.addView(icon(items[i][0], 26, fg));
            final TextView label = text(str(items[i][1]), 13, 700, fg);
            final LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.topMargin = dp(4);
            button.addView(label, labelParams);
            button.setClickable(true);
            button.setFocusable(true);
            button.setSelected(on);
            button.setContentDescription(label.getText());
            final int index = i;
            button.setOnClickListener(v -> pick.onPick(index));
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(76), 1f);
            if (!last) {
                params.setMarginEnd(dp(4));
            }
            card.addView(button, params);
        }
        mContainer.addView(card, blockParams());
    }

    private void hero(int labelRes, String big, String unit, int iconRes, float fraction,
            CharSequence sub) {
        final LinearLayout card = surfaceCard(20, 18);
        final LinearLayout top = new LinearLayout(mContext);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.BOTTOM);
        final LinearLayout left = new LinearLayout(mContext);
        left.setOrientation(LinearLayout.VERTICAL);
        final TextView label = text(str(labelRes), 12, 800, mOnVariant);
        label.setAllCaps(true);
        label.setLetterSpacing(0.13f);
        left.addView(label);
        final LinearLayout value = new LinearLayout(mContext);
        value.setOrientation(LinearLayout.HORIZONTAL);
        value.setGravity(Gravity.BOTTOM);
        final TextView number = text(big, 64, 760, mAccent);
        number.setFontVariationSettings("'wdth' 118, 'wght' 760");
        value.addView(number);
        final TextView units = text(" " + unit, 20, 650, mOnVariant);
        final LinearLayout.LayoutParams unitParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        unitParams.bottomMargin = dp(8);
        value.addView(units, unitParams);
        left.addView(value);
        top.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final FrameLayout badge = new FrameLayout(mContext);
        badge.setBackground(shape(mContainerColor, 20, 20, 20, 20));
        final ImageView glyph = icon(iconRes, 28, mOnContainer);
        badge.addView(glyph, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        top.addView(badge, new LinearLayout.LayoutParams(dp(56), dp(56)));
        card.addView(top);
        final ImageView wave = new ImageView(mContext);
        final LightningWaveDrawable drawable = new LightningWaveDrawable(dp(6), dp(8),
                mContainerHigh, mAccent);
        drawable.setFraction(fraction);
        wave.setImageDrawable(drawable);
        wave.setScaleType(ImageView.ScaleType.FIT_XY);
        final LinearLayout.LayoutParams waveParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(16));
        waveParams.topMargin = dp(12);
        card.addView(wave, waveParams);
        final TextView subtitle = text(sub, 14, 600, mOnVariant);
        final LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subParams.topMargin = dp(8);
        card.addView(subtitle, subParams);
        mContainer.addView(card, blockParams());
    }

    private void mainSwitch(int titleRes, boolean on, Runnable toggle) {
        final LinearLayout pill = new LinearLayout(mContext);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(26), 0, dp(14), 0);
        pill.setBackground(pressable(shape(on ? mAccent : mContainerHigh, 38, 38, 38, 38)));
        final int fg = on ? mOnAccent : mOnSurface;
        final TextView title = text(str(titleRes), 18, 700, fg);
        pill.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final LinearLayout track = new LinearLayout(mContext);
        track.setGravity((on ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL);
        track.setPadding(dp(4), 0, dp(4), 0);
        track.setBackground(shape(on ? mContainerColor : mSurface, 17, 17, 17, 17));
        final FrameLayout thumb = new FrameLayout(mContext);
        thumb.setBackground(shape(on ? mAccent : mOutline, 13, 13, 13, 13));
        thumb.addView(icon(on ? R.drawable.ic_lt_check : R.drawable.ic_lt_close, 18,
                on ? mOnAccent : mSurface),
                new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        track.addView(thumb, new LinearLayout.LayoutParams(dp(26), dp(26)));
        pill.addView(track, new LinearLayout.LayoutParams(dp(56), dp(34)));
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(on);
            }
        });
        pill.setOnClickListener(v -> toggle.run());
        final LinearLayout.LayoutParams params = blockParams();
        params.height = dp(76);
        mContainer.addView(pill, params);
    }

    private void clickPreference(String key) {
        final Preference preference = mScreen.findPreference(key);
        if (preference != null && preference.isVisible()) {
            preference.performClick();
        }
    }

    private void startActivity(Intent intent) {
        try {
            mContext.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "Nothing handles " + intent, e);
        }
    }

    private Intent settingsIntent(String activity) {
        return new Intent().setClassName(mContext.getPackageName(),
                "com.android.settings.Settings$" + activity);
    }

    private void buildNetwork() {
        final WifiManager wifi = mContext.getSystemService(WifiManager.class);
        final TelephonyManager telephony = mContext.getSystemService(TelephonyManager.class);
        final ConnectivityManager connectivity =
                mContext.getSystemService(ConnectivityManager.class);
        final boolean wifiOn = wifi != null && wifi.isWifiEnabled();
        String ssid = null;
        if (wifiOn) {
            final WifiInfo info = wifi.getConnectionInfo();
            if (info != null && info.getNetworkId() != -1) {
                ssid = info.getSSID();
                if (WifiManager.UNKNOWN_SSID.equals(ssid)) {
                    ssid = null;
                } else if (ssid != null && ssid.length() > 1 && ssid.startsWith("\"")
                        && ssid.endsWith("\"")) {
                    ssid = ssid.substring(1, ssid.length() - 1);
                }
            }
        }
        boolean dataOn = false;
        String carrier = null;
        if (telephony != null) {
            try {
                dataOn = telephony.isDataEnabled();
            } catch (SecurityException e) {
                Log.w(TAG, "Unable to read mobile data", e);
            }
            carrier = telephony.getSimOperatorName();
        }
        final boolean mobileOn = dataOn;
        final String operator = carrier;
        final boolean airplane = Settings.Global.getInt(mContext.getContentResolver(),
                Settings.Global.AIRPLANE_MODE_ON, 0) != 0;
        final boolean hotspot = wifi != null && wifi.isWifiApEnabled();

        final List<Card> cards = new ArrayList<>();
        cards.add(new Card(R.drawable.ic_lt_wifi, str(R.string.lt_block_wifi),
                !wifiOn ? str(R.string.lt_block_off) : TextUtils.isEmpty(ssid)
                        ? str(R.string.lt_block_not_connected) : ssid, wifiOn, () -> {
                            if (wifi != null) {
                                wifi.setWifiEnabled(!wifiOn);
                                refreshLater();
                            }
                        }));
        cards.add(new Card(R.drawable.ic_lt_signal_cellular_alt,
                str(R.string.lt_block_mobile_data),
                TextUtils.isEmpty(operator) ? str(R.string.lt_block_no_sim) : operator, mobileOn,
                () -> {
                    if (telephony != null && !TextUtils.isEmpty(operator)) {
                        try {
                            telephony.setDataEnabledForReason(
                                    TelephonyManager.DATA_ENABLED_REASON_USER, !mobileOn);
                        } catch (SecurityException | IllegalStateException e) {
                            Log.w(TAG, "Unable to change mobile data", e);
                        }
                        refreshLater();
                    }
                }));
        cards.add(new Card(R.drawable.ic_lt_airplanemode_active, str(R.string.lt_block_airplane),
                str(airplane ? R.string.lt_block_on : R.string.lt_block_off), airplane, () -> {
                    if (connectivity != null) {
                        connectivity.setAirplaneMode(!airplane);
                        refreshLater();
                    }
                }));
        cards.add(new Card(R.drawable.ic_lt_wifi_tethering, str(R.string.lt_block_hotspot),
                str(hotspot ? R.string.lt_block_on : R.string.lt_block_off), hotspot,
                () -> clickPreference("tether_settings")));
        cards(cards);
    }

    private void buildDevices() {
        final BluetoothManager manager = mContext.getSystemService(BluetoothManager.class);
        final BluetoothAdapter adapter = manager != null ? manager.getAdapter() : null;
        final boolean bluetoothOn = adapter != null && adapter.isEnabled();
        final Intent battery = mContext.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        final boolean usb = battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,
                0) == BatteryManager.BATTERY_PLUGGED_USB;
        final List<Card> cards = new ArrayList<>();
        cards.add(new Card(R.drawable.ic_lt_bluetooth, str(R.string.lt_block_bluetooth),
                str(bluetoothOn ? R.string.lt_block_on : R.string.lt_block_off), bluetoothOn,
                () -> {
                    if (adapter != null) {
                        if (bluetoothOn) {
                            adapter.disable();
                        } else {
                            adapter.enable();
                        }
                        refreshLater();
                    }
                }));
        cards.add(new Card(R.drawable.ic_lt_usb, str(R.string.lt_block_usb),
                str(usb ? R.string.lt_block_usb_charging : R.string.lt_block_not_connected), usb,
                null));
        cards.add(new Card(R.drawable.ic_lt_cast, str(R.string.lt_block_cast),
                str(R.string.lt_block_not_connected), false,
                () -> startActivity(new Intent(Settings.ACTION_CAST_SETTINGS))));
        cards(cards);
    }

    private void buildModes() {
        final NotificationManager notifications =
                mContext.getSystemService(NotificationManager.class);
        final boolean dnd = notifications != null
                && notifications.getZenMode() != Settings.Global.ZEN_MODE_OFF;
        final List<Card> cards = new ArrayList<>();
        cards.add(new Card(R.drawable.ic_lt_do_not_disturb_on, str(R.string.lt_block_dnd),
                str(dnd ? R.string.lt_block_on : R.string.lt_block_off), dnd, () -> {
                    if (notifications != null) {
                        notifications.setZenMode(dnd ? Settings.Global.ZEN_MODE_OFF
                                : Settings.Global.ZEN_MODE_IMPORTANT_INTERRUPTIONS, null, TAG);
                        refreshLater();
                    }
                }));
        cards.add(new Card(R.drawable.ic_lt_bedtime, str(R.string.lt_block_sleeping),
                str(R.string.lt_block_not_set), false, null));
        cards.add(new Card(R.drawable.ic_lt_add, str(R.string.lt_block_create),
                str(R.string.lt_block_create_summary), false, () -> clickPreference("add_mode")));
        cards(cards);
    }

    private void buildSafety() {
        final List<Card> cards = new ArrayList<>();
        cards.add(new Card(R.drawable.ic_lt_medical_information,
                str(R.string.lt_block_emergency_info), str(R.string.lt_block_open), true,
                () -> startActivity(new Intent("android.settings.EDIT_EMERGENCY_INFO"))));
        cards.add(new Card(R.drawable.ic_lt_sos, str(R.string.lt_block_emergency_sos),
                str(R.string.lt_block_open), true,
                () -> clickPreference("gesture_emergency_summary")));
        cards.add(new Card(R.drawable.ic_lt_crisis_alert, str(R.string.lt_block_alerts),
                str(R.string.lt_block_wireless), false,
                () -> clickPreference("app_and_notif_cell_broadcast_settings")));
        cards(cards);
    }

    private int mBuildTaps;

    private void buildBuildNumber() {
        final LinearLayout card = new LinearLayout(mContext);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(pressable(shape(mAccent, 32, 32, 32, 32)));
        final LinearLayout top = new LinearLayout(mContext);
        top.setOrientation(LinearLayout.HORIZONTAL);
        final LinearLayout texts = new LinearLayout(mContext);
        texts.setOrientation(LinearLayout.VERTICAL);
        final TextView label = text(str(R.string.lt_block_build_number), 11, 800, mOnAccent);
        label.setAllCaps(true);
        label.setLetterSpacing(0.14f);
        label.setAlpha(0.75f);
        texts.addView(label);
        final TextView value = text(android.os.Build.DISPLAY, 21, 720, mOnAccent);
        value.setTypeface(Typeface.MONOSPACE);
        final LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueParams.topMargin = dp(2);
        texts.addView(value, valueParams);
        top.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,
                1f));
        final ImageView glyph = icon(mBuildTaps >= 7 ? R.drawable.ic_lt_developer_mode
                : R.drawable.ic_lt_touch_app, 28, mOnAccent);
        top.addView(glyph);
        card.addView(top);
        final LinearLayout dots = new LinearLayout(mContext);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        final int idle = (mOnAccent & 0x00FFFFFF) | 0x4D000000;
        for (int i = 0; i < 7; i++) {
            final View dot = new View(mContext);
            dot.setBackground(shape(i < mBuildTaps ? mOnAccent : idle, 5, 5, 5, 5));
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(28), dp(10));
            if (i < 6) {
                params.setMarginEnd(dp(6));
            }
            dots.addView(dot, params);
        }
        final LinearLayout.LayoutParams dotsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dotsParams.topMargin = dp(12);
        card.addView(dots, dotsParams);
        final String hint = mBuildTaps >= 7 ? str(R.string.lt_block_build_done)
                : mBuildTaps == 0 ? str(R.string.lt_block_build_hint)
                        : mContext.getString(R.string.lt_block_build_left, 7 - mBuildTaps);
        final TextView hintView = text(hint, 13, 650, mOnAccent);
        final LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = dp(12);
        card.addView(hintView, hintParams);
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(TextUtils.concat(label.getText(), ", ", value.getText()));
        card.setOnClickListener(v -> {
            final Preference preference = mScreen.findPreference("build_number");
            if (preference != null) {
                preference.performClick();
            }
            mBuildTaps = Math.min(7, mBuildTaps + 1);
            build();
        });
        mContainer.addView(card, blockParams());
    }

    private void buildVolume() {
        final AudioManager audio = mContext.getSystemService(AudioManager.class);
        if (audio == null) {
            return;
        }
        label(R.string.lt_block_volume);
        final LinearLayout card = surfaceCard(16, 16);
        final boolean silent = audio.getRingerModeInternal() != AudioManager.RINGER_MODE_NORMAL;
        final int[][] streams = {
                {AudioManager.STREAM_MUSIC, R.string.lt_block_volume_media,
                        R.drawable.ic_lt_music_note},
                {AudioManager.STREAM_VOICE_CALL, R.string.lt_block_volume_call,
                        R.drawable.ic_lt_call},
                {AudioManager.STREAM_RING, R.string.lt_block_ring, R.drawable.ic_lt_ring_volume},
                {AudioManager.STREAM_NOTIFICATION, R.string.lt_block_volume_notification,
                        R.drawable.ic_lt_notifications},
                {AudioManager.STREAM_ALARM, R.string.lt_block_volume_alarm,
                        R.drawable.ic_lt_alarm}};
        for (int i = 0; i < streams.length; i++) {
            final int stream = streams[i][0];
            final boolean muted = silent && (stream == AudioManager.STREAM_RING
                    || stream == AudioManager.STREAM_NOTIFICATION);
            final int max = Math.max(1, audio.getStreamMaxVolume(stream));
            final int min = audio.getStreamMinVolume(stream);
            final float fraction = muted ? 0f : audio.getStreamVolume(stream) / (float) max;
            final LinearLayout row = new LinearLayout(mContext);
            row.setOrientation(LinearLayout.VERTICAL);
            final LinearLayout header = new LinearLayout(mContext);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setPadding(dp(4), 0, dp(4), dp(6));
            header.addView(text(str(streams[i][1]), 14, 650, mOnSurface),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final TextView value = text(mContext.getString(R.string.lt_block_percent,
                    Math.round(fraction * 100)), 14, 650, mOnVariant);
            header.addView(value);
            row.addView(header);
            final LightningSlider slider = new LightningSlider(mContext);
            slider.setColors(mContainerHigh, mAccent);
            final Drawable glyph = mContext.getDrawable(streams[i][2]);
            if (glyph != null) {
                glyph.mutate().setTint(mOnAccent);
                slider.setIcon(glyph);
            }
            slider.setFraction(fraction);
            slider.setContentDescription(str(streams[i][1]));
            slider.setEnabled(!muted);
            row.setAlpha(muted ? 0.38f : 1f);
            slider.setOnChangeListener((f, fromUser, finished) -> {
                final int index = Math.max(min, Math.round(f * max));
                audio.setStreamVolume(stream, index, 0);
                value.setText(mContext.getString(R.string.lt_block_percent,
                        Math.round(index * 100f / max)));
            });
            row.addView(slider, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                params.topMargin = dp(14);
            }
            card.addView(row, params);
        }
        mContainer.addView(card, blockParams());
    }

    private void buildLinks() {
        final LinearLayout row = new LinearLayout(mContext);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final String[] keys = {"legal_container", "radio_info_settings"};
        final int[] titles = {R.string.lt_block_legal, R.string.lt_block_radio};
        final int[] icons = {R.drawable.ic_lt_gavel, R.drawable.ic_lt_cell_tower};
        for (int i = 0; i < keys.length; i++) {
            final Preference target = mScreen.findPreference(keys[i]);
            if (target == null) {
                continue;
            }
            final boolean first = row.getChildCount() == 0;
            final LinearLayout button = new LinearLayout(mContext);
            button.setOrientation(LinearLayout.HORIZONTAL);
            button.setGravity(Gravity.CENTER);
            button.setBackground(pressable(shape(mContainerHigh, first ? 30 : 10,
                    first ? 10 : 30, first ? 10 : 30, first ? 30 : 10)));
            button.addView(icon(icons[i], 22, mOnSurface));
            final TextView label = text(str(titles[i]), 15, 700, mOnSurface);
            final LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.setMarginStart(dp(8));
            button.addView(label, labelParams);
            button.setClickable(true);
            button.setFocusable(true);
            button.setContentDescription(label.getText());
            button.setOnClickListener(v -> target.performClick());
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(60), 1f);
            if (!first) {
                params.setMarginStart(dp(4));
            }
            row.addView(button, params);
        }
        if (row.getChildCount() > 0) {
            mContainer.addView(row, blockParams());
        }
    }

    private void buildSecurity() {
        final LockPatternUtils lock = new LockPatternUtils(mContext);
        final boolean secure = lock.isSecure(UserHandle.myUserId());
        hero(R.string.lt_block_device_unlock, secure ? "0" : "1",
                str(secure ? R.string.lt_block_secure_unit : R.string.lt_block_alerts_unit),
                secure ? R.drawable.ic_lt_lock : R.drawable.ic_lt_lock_open, secure ? 1f : 0.2f,
                str(secure ? R.string.lt_block_unlock_ready : R.string.lt_block_unlock_missing));
    }

    private void buildSound() {
        final AudioManager audio = mContext.getSystemService(AudioManager.class);
        if (audio == null) {
            return;
        }
        final int mode = audio.getRingerModeInternal();
        final int selected = mode == AudioManager.RINGER_MODE_SILENT ? 2
                : mode == AudioManager.RINGER_MODE_VIBRATE ? 1 : 0;
        segmented(new int[][] {
                {R.drawable.ic_lt_volume_up, R.string.lt_block_ring},
                {R.drawable.ic_lt_vibration, R.string.lt_block_vibrate},
                {R.drawable.ic_lt_volume_off, R.string.lt_block_mute}}, selected, index -> {
                    audio.setRingerModeInternal(index == 2 ? AudioManager.RINGER_MODE_SILENT
                            : index == 1 ? AudioManager.RINGER_MODE_VIBRATE
                                    : AudioManager.RINGER_MODE_NORMAL);
                    build();
                });
    }

    void buildSingle(String block) {
        mHandler.removeCallbacksAndMessages(null);
        mContainer.removeAllViews();
        if (block.equals(BLOCK_BRIGHTNESS)) {
            buildBrightness();
        } else if (block.equals(BLOCK_APPEARANCE)) {
            buildAppearance();
        } else if (block.equals(BLOCK_VOLUME)) {
            buildVolume();
        } else if (block.equals(BLOCK_LINKS)) {
            buildLinks();
        }
        mContainer.setVisibility(mContainer.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void buildBrightness() {
        final Display display = mContext.getDisplay();
        final BrightnessInfo info = display != null ? display.getBrightnessInfo() : null;
        if (info != null) {
            final LinearLayout card = surfaceCard(16, 16);
            final LinearLayout header = new LinearLayout(mContext);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setPadding(dp(4), 0, dp(4), dp(6));
            header.addView(text(str(R.string.lt_block_brightness_level), 14, 650, mOnSurface),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final int gamma = convertLinearToGammaFloat(info.brightness,
                    info.brightnessMinimum, info.brightnessMaximum);
            final float fraction = (gamma - GAMMA_SPACE_MIN)
                    / (float) (GAMMA_SPACE_MAX - GAMMA_SPACE_MIN);
            final TextView value = text(mContext.getString(R.string.lt_block_percent,
                    Math.round(fraction * 100)), 14, 650, mOnVariant);
            header.addView(value);
            card.addView(header);
            final LightningSlider slider = new LightningSlider(mContext);
            slider.setColors(mContainerHigh, mAccent);
            final Drawable sun = mContext.getDrawable(R.drawable.ic_lt_brightness_6);
            if (sun != null) {
                sun.mutate().setTint(mOnAccent);
                slider.setIcon(sun);
            }
            slider.setFraction(fraction);
            slider.setContentDescription(str(R.string.lt_block_brightness_level));
            final DisplayManager displays = mContext.getSystemService(DisplayManager.class);
            final int displayId = display.getDisplayId();
            slider.setOnChangeListener((f, fromUser, finished) -> {
                value.setText(mContext.getString(R.string.lt_block_percent, Math.round(f * 100)));
                final float linear = convertGammaToLinearFloat(Math.round(GAMMA_SPACE_MIN
                        + f * (GAMMA_SPACE_MAX - GAMMA_SPACE_MIN)), info.brightnessMinimum,
                        info.brightnessMaximum);
                if (displays != null) {
                    displays.setBrightness(displayId, linear);
                }
            });
            card.addView(slider, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
            mContainer.addView(card, blockParams());
        }
    }

    private void buildAppearance() {
        final UiModeManager uiMode = mContext.getSystemService(UiModeManager.class);
        if (uiMode != null) {
            final int night = uiMode.getNightMode();
            final int selected = night == UiModeManager.MODE_NIGHT_YES ? 2
                    : night == UiModeManager.MODE_NIGHT_NO ? 0 : 1;
            segmented(new int[][] {
                    {R.drawable.ic_lt_light_mode, R.string.lt_block_light},
                    {R.drawable.ic_lt_contrast, R.string.lt_block_auto},
                    {R.drawable.ic_lt_dark_mode, R.string.lt_block_dark}}, selected, index -> {
                        if (index != selected) {
                            uiMode.setNightMode(index == 2 ? UiModeManager.MODE_NIGHT_YES
                                    : index == 0 ? UiModeManager.MODE_NIGHT_NO
                                            : UiModeManager.MODE_NIGHT_AUTO);
                        }
                    });
        }
    }

    private void buildBattery() {
        final Intent intent = mContext.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent == null) {
            return;
        }
        final int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        final int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        final int percent = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : 0;
        final boolean plugged = BatteryStatus.isPluggedIn(intent);
        final String status;
        if (plugged && BatteryStatus.isCharged(intent)) {
            status = str(R.string.lt_card_battery_charged);
        } else if (plugged) {
            final int speed = BatteryStatus.getChargingSpeed(mContext, intent);
            status = str(speed == BatteryStatus.CHARGING_SLOWLY
                    ? R.string.lt_card_battery_charging_slowly
                    : speed == BatteryStatus.CHARGING_FAST
                            ? R.string.lt_card_battery_charging_rapidly
                            : R.string.lt_card_battery_charging);
        } else {
            status = str(R.string.lt_card_battery_on_battery);
        }
        hero(R.string.lt_block_battery, String.valueOf(percent), "%",
                plugged ? R.drawable.ic_lt_battery_charging_full : R.drawable.ic_lt_battery_full,
                percent / 100f, status);
    }

    private void buildStorage() {
        final LinearLayout card = surfaceCard(20, 18);
        mContainer.addView(card, blockParams());
        final Context app = mContext.getApplicationContext();
        new Thread(() -> {
            final StorageStatsManager stats = app.getSystemService(StorageStatsManager.class);
            final long total;
            final long free;
            long apps = 0;
            long media = 0;
            try {
                total = stats.getTotalBytes(StorageManager.UUID_DEFAULT);
                free = stats.getFreeBytes(StorageManager.UUID_DEFAULT);
                final UserHandle user = Process.myUserHandle();
                final StorageStats appStats = stats.queryStatsForUser(
                        StorageManager.UUID_DEFAULT, user);
                apps = appStats.getAppBytes() + appStats.getDataBytes();
                final android.app.usage.ExternalStorageStats external =
                        stats.queryExternalStatsForUser(StorageManager.UUID_DEFAULT, user);
                media = external.getAudioBytes() + external.getVideoBytes()
                        + external.getImageBytes();
            } catch (IOException | SecurityException e) {
                Log.w(TAG, "Unable to read storage stats", e);
                return;
            }
            final long used = Math.max(0, total - free);
            final long appsBytes = Math.min(apps, used);
            final long mediaBytes = Math.min(media, used - appsBytes);
            final long system = Math.max(0, used - appsBytes - mediaBytes);
            mHandler.post(() -> {
                if (card.getParent() != null) {
                    fillStorage(card, used, total, new long[] {system, appsBytes, mediaBytes,
                            free});
                }
            });
        }).start();
    }

    private void fillStorage(LinearLayout card, long used, long total, long[] parts) {
        final LinearLayout top = new LinearLayout(mContext);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.BOTTOM);
        final TextView big = text(Formatter.formatShortFileSize(mContext, used), 56, 760,
                mAccent);
        big.setFontVariationSettings("'wdth' 118, 'wght' 760");
        top.addView(big);
        final TextView all = text(mContext.getString(R.string.lt_block_storage_total,
                Formatter.formatShortFileSize(mContext, total)), 16, 650, mOnVariant);
        final LinearLayout.LayoutParams allParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        allParams.setMarginStart(dp(8));
        allParams.bottomMargin = dp(6);
        top.addView(all, allParams);
        card.addView(top);

        final int[] colors = {mContext.getColor(R.color.lt_system_accent),
                mContext.getColor(R.color.lt_storage_accent),
                mContext.getColor(R.color.lt_wallpaper_accent), mContainerHigh};
        final LinearLayout bar = new LinearLayout(mContext);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        final double sum = Math.max(1, parts[0] + parts[1] + parts[2] + parts[3]);
        for (int i = 0; i < parts.length; i++) {
            final View segment = new View(mContext);
            final boolean first = i == 0;
            final boolean last = i == parts.length - 1;
            segment.setBackground(shape(colors[i], first ? 11 : 4, last ? 11 : 4,
                    last ? 11 : 4, first ? 11 : 4));
            final float weight = (float) Math.max(parts[i] / sum, 0.02);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, weight);
            if (!last) {
                params.setMarginEnd(dp(3));
            }
            bar.addView(segment, params);
        }
        final LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(22));
        barParams.topMargin = dp(12);
        card.addView(bar, barParams);

        final LinearLayout legend = new LinearLayout(mContext);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        final int[] names = {R.string.lt_block_storage_system, R.string.lt_block_storage_apps,
                R.string.lt_block_storage_media};
        for (int i = 0; i < names.length; i++) {
            final LinearLayout chip = new LinearLayout(mContext);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(dp(8), 0, dp(10), 0);
            chip.setBackground(shape(mContainerLow, 14, 14, 14, 14));
            final View dot = new View(mContext);
            final GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(colors[i]);
            dot.setBackground(circle);
            chip.addView(dot, new LinearLayout.LayoutParams(dp(10), dp(10)));
            final TextView name = text(str(names[i]), 12, 700, mOnSurface);
            final LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nameParams.setMarginStart(dp(6));
            chip.addView(name, nameParams);
            final LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(28));
            chipParams.setMarginEnd(dp(6));
            legend.addView(chip, chipParams);
        }
        final LinearLayout.LayoutParams legendParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        legendParams.topMargin = dp(12);
        card.addView(legend, legendParams);
    }

    private void buildLocation() {
        final LocationManager location = mContext.getSystemService(LocationManager.class);
        if (location == null) {
            return;
        }
        final boolean on = location.isLocationEnabled();
        mainSwitch(R.string.lt_block_use_location, on, () -> {
            location.setLocationEnabledForUser(!on, Process.myUserHandle());
            build();
        });
    }

    private void buildApps() {
        final LinearLayout card = surfaceCard(12, 16);
        card.setOrientation(LinearLayout.HORIZONTAL);
        final Context app = mContext.getApplicationContext();
        new Thread(() -> {
            final List<String[]> recent = recentApps(app);
            mHandler.post(() -> fillApps(card, recent));
        }).start();
    }

    private static List<String[]> recentApps(Context context) {
        final List<String[]> result = new ArrayList<>();
        final PackageManager pm = context.getPackageManager();
        final List<ResolveInfo> activities = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        final Set<String> launchable = new HashSet<>();
        for (ResolveInfo info : activities) {
            launchable.add(info.activityInfo.packageName);
        }
        final UsageStatsManager usage = context.getSystemService(UsageStatsManager.class);
        if (usage == null) {
            return result;
        }
        final long now = System.currentTimeMillis();
        final List<UsageStats> stats = usage.queryUsageStats(UsageStatsManager.INTERVAL_DAILY,
                now - DAY, now);
        if (stats == null) {
            return result;
        }
        stats.sort((a, b) -> Long.compare(b.getLastTimeUsed(), a.getLastTimeUsed()));
        final Set<String> seen = new HashSet<>();
        for (UsageStats stat : stats) {
            final String name = stat.getPackageName();
            if (!launchable.contains(name) || context.getPackageName().equals(name)
                    || !seen.add(name) || stat.getLastTimeUsed() <= 0) {
                continue;
            }
            result.add(new String[] {name, String.valueOf(stat.getLastTimeUsed())});
            if (result.size() == 4) {
                break;
            }
        }
        return result;
    }

    private void fillApps(LinearLayout card, List<String[]> recent) {
        if (recent.isEmpty()) {
            return;
        }
        label(R.string.lt_block_recent_apps);
        mContainer.addView(card, blockParams());
        mContainer.setVisibility(View.VISIBLE);
        final PackageManager pm = mContext.getPackageManager();
        final int[] shapes = {R.drawable.lt_shape_cookie, R.drawable.lt_shape_clover,
                R.drawable.lt_shape_sunny, R.drawable.lt_shape_squircle};
        final int[] tones = {R.color.lt_notifications, R.color.lt_devices, R.color.lt_network,
                R.color.lt_thunder};
        final long now = System.currentTimeMillis();
        for (int i = 0; i < recent.size(); i++) {
            final String name = recent.get(i)[0];
            final long used = Long.parseLong(recent.get(i)[1]);
            CharSequence label = name;
            Drawable appIcon = null;
            try {
                final ApplicationInfo info = pm.getApplicationInfo(name, 0);
                label = pm.getApplicationLabel(info);
                appIcon = pm.getApplicationIcon(info);
            } catch (PackageManager.NameNotFoundException e) {
                continue;
            }
            final LinearLayout item = new LinearLayout(mContext);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            final FrameLayout badge = new FrameLayout(mContext);
            final ImageView shape = new ImageView(mContext);
            shape.setImageResource(shapes[i % shapes.length]);
            shape.setImageTintList(ColorStateList.valueOf(mContext.getColor(tones[i % 4])));
            badge.addView(shape, new FrameLayout.LayoutParams(dp(56), dp(56)));
            final ImageView glyph = new ImageView(mContext);
            glyph.setImageDrawable(appIcon);
            badge.addView(glyph, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER));
            item.addView(badge, new LinearLayout.LayoutParams(dp(56), dp(56)));
            final TextView title = text(label, 13, 650, mOnSurface);
            title.setMaxLines(1);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setGravity(Gravity.CENTER);
            final LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleParams.topMargin = dp(6);
            item.addView(title, titleParams);
            final TextView time = text(DateUtils.getRelativeTimeSpanString(used, now,
                    DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE), 11, 400,
                    mOnVariant);
            time.setGravity(Gravity.CENTER);
            time.setMaxLines(1);
            final LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            timeParams.topMargin = dp(2);
            item.addView(time, timeParams);
            item.setClickable(true);
            item.setFocusable(true);
            item.setBackground(pressable(shape(0x00000000, 20, 20, 20, 20)));
            item.setOnClickListener(v -> startActivity(new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", name, null))));
            card.addView(item, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }
}
