/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.network.NetworkSetupActivity;
import com.android.settings.password.SetupChooseLockPassword;
import com.android.settingslib.widget.SettingsThemeHelper;

import com.google.android.setupcompat.util.WizardManagerHelper;
import com.google.android.setupdesign.GlifLayout;

final class LightningSetupStyler implements Application.ActivityLifecycleCallbacks {

    private static final int STEPS = 9;
    private static final int[] BADGES = {
            R.drawable.lightning_setup_badge_0,
            R.drawable.lightning_setup_badge_1,
            R.drawable.lightning_setup_badge_2,
    };

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    static void badge(Activity activity, int step) {
        final ImageView icon = activity.findViewById(
                com.google.android.setupdesign.R.id.sud_layout_icon);
        if (icon == null || icon.getTag(R.id.lightning_setup_badge) != null) {
            return;
        }
        icon.setTag(R.id.lightning_setup_badge, true);
        final int size = dp(icon, 64);
        final int padding = dp(icon, 15);
        final ViewGroup.LayoutParams params = icon.getLayoutParams();
        params.width = size;
        params.height = size;
        icon.setLayoutParams(params);
        icon.setMaxWidth(size);
        icon.setMaxHeight(size);
        icon.setPadding(padding, padding, padding, padding);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setBackgroundResource(BADGES[step % BADGES.length]);
        icon.setImageTintList(ColorStateList.valueOf(
                activity.getColor(R.color.lightning_setup_on_badge)));
    }

    static void progress(Activity activity, int step) {
        final View content = activity.findViewById(android.R.id.content);
        if (step <= 0 || content == null
                || content.findViewById(R.id.lightning_setup_progress) != null) {
            return;
        }
        final LinearLayout bar = new LinearLayout(activity);
        bar.setId(R.id.lightning_setup_progress);
        for (int i = 0; i < STEPS; i++) {
            final View segment = new View(activity);
            segment.setBackgroundColor(activity.getColor(i < step
                    ? R.color.lightning_setup_primary : R.color.lightning_setup_track));
            final LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(content, 5), 1);
            params.setMarginStart(dp(content, 2));
            params.setMarginEnd(dp(content, 2));
            bar.addView(segment, params);
        }
        final FrameLayout wrapper = new FrameLayout(activity);
        wrapper.setFitsSystemWindows(true);
        wrapper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(content, 20), dp(content, 6), dp(content, 20), 0);
        wrapper.addView(bar, params);
        activity.addContentView(wrapper, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    @Override
    public void onActivityPostCreated(@NonNull Activity activity, @Nullable Bundle state) {
        if (activity.getIntent() == null
                || !WizardManagerHelper.isAnySetupWizard(activity.getIntent())
                || activity.getWindow().isFloating()) {
            return;
        }
        final String name = activity.getClass().getName();
        final int step;
        if (activity instanceof NetworkSetupActivity) {
            step = 2;
        } else if (name.startsWith("com.android.settings.password.")
                || name.startsWith("com.android.settings.biometrics.")) {
            step = 7;
        } else {
            return;
        }
        final boolean sensorScreen = name.contains("Enroll")
                && (name.contains("Enrolling") || name.contains("FindSensor"));
        final View root = activity.getWindow().getDecorView();
        final int surface = activity.getColor(R.color.lightning_setup_surface);
        activity.getWindow().setBackgroundDrawable(new ColorDrawable(surface));
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            progress(activity, step);
            final View page = ((ViewGroup) activity.findViewById(android.R.id.content))
                    .getChildAt(0);
            if (page instanceof GlifLayout) {
                page.setBackgroundColor(surface);
            }
            if (!sensorScreen) {
                badge(activity, step);
            }
            if (activity instanceof SetupChooseLockPassword) {
                keypad(activity);
            } else if (activity instanceof NetworkSetupActivity) {
                cards(activity, root);
            }
        });
        if (activity instanceof NetworkSetupActivity) {
            ((FragmentActivity) activity).getSupportFragmentManager()
                    .registerFragmentLifecycleCallbacks(new SheetDialogs(), true);
        }
    }

    private static void keypad(Activity activity) {
        final EditText entry = activity.findViewById(R.id.password_entry);
        final ViewGroup container = activity.findViewById(R.id.password_container);
        if (entry == null || container == null
                || (entry.getInputType() & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_NUMBER
                || container.findViewById(R.id.lightning_setup_keypad) != null) {
            return;
        }
        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        entry.setShowSoftInputOnFocus(false);
        final GridLayout pad = new GridLayout(activity);
        pad.setId(R.id.lightning_setup_keypad);
        pad.setColumnCount(3);
        pad.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for (int digit = 1; digit <= 9; digit++) {
            digit(pad, entry, digit);
        }
        final Button delete = key(pad, "\u232b");
        delete.setContentDescription(activity.getString(R.string.lightning_setup_delete));
        delete.setOnClickListener(v -> {
            final Editable text = entry.getText();
            final int start = Math.max(entry.getSelectionStart(), 0);
            final int end = Math.max(entry.getSelectionEnd(), 0);
            if (start != end) {
                text.delete(Math.min(start, end), Math.max(start, end));
            } else if (start > 0) {
                text.delete(start - 1, start);
            }
        });
        delete.setOnLongClickListener(v -> {
            entry.getText().clear();
            return true;
        });
        digit(pad, entry, 0);
        final Button confirm = key(pad, "\u2713");
        confirm.setContentDescription(activity.getString(R.string.lightning_setup_confirm));
        confirm.setOnClickListener(v -> entry.onEditorAction(EditorInfo.IME_ACTION_NEXT));
        container.addView(pad, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private static void digit(GridLayout pad, EditText entry, int digit) {
        final String value = String.valueOf(digit);
        key(pad, value).setOnClickListener(v -> {
            final int start = Math.max(entry.getSelectionStart(), 0);
            final int end = Math.max(entry.getSelectionEnd(), 0);
            entry.getText().replace(Math.min(start, end), Math.max(start, end), value);
        });
    }

    private static Button key(GridLayout pad, String label) {
        final Button key = new Button(pad.getContext());
        key.setText(label);
        key.setTextSize(22);
        key.setBackgroundResource(R.drawable.lightning_setup_key);
        key.setTextColor(pad.getContext().getColor(R.color.lightning_setup_on_surface));
        final GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        params.width = 0;
        params.height = dp(pad, 56);
        params.setMargins(dp(pad, 4), dp(pad, 4), dp(pad, 4), dp(pad, 4));
        pad.addView(key, params);
        return key;
    }

    private static void cards(Activity activity, View view) {
        if (SettingsThemeHelper.isExpressiveTheme(activity)) {
            return;
        }
        if (view instanceof RecyclerView) {
            final RecyclerView list = (RecyclerView) view;
            if (list.getTag(R.id.lightning_setup_badge) == null) {
                list.setTag(R.id.lightning_setup_badge, true);
                list.addItemDecoration(new Cards(activity.getColor(R.color.lightning_setup_card)));
            }
        } else if (view instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                cards(activity, group.getChildAt(i));
            }
        }
    }

    private static final class Cards extends RecyclerView.ItemDecoration {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Cards(int color) {
            mPaint.setColor(color);
        }

        @Override
        public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent,
                @NonNull RecyclerView.State state) {
            final float inset = dp(parent, 1);
            final float radius = dp(parent, 16);
            for (int i = 0; i < parent.getChildCount(); i++) {
                final View child = parent.getChildAt(i);
                if (child.isClickable()) {
                    canvas.drawRoundRect(child.getLeft(), child.getTop() + inset,
                            child.getRight(), child.getBottom() - inset, radius, radius, mPaint);
                }
            }
        }
    }

    private static final class SheetDialogs extends FragmentManager.FragmentLifecycleCallbacks {
        @Override
        public void onFragmentStarted(@NonNull FragmentManager manager,
                @NonNull Fragment fragment) {
            if (!(fragment instanceof DialogFragment)) {
                return;
            }
            final Dialog dialog = ((DialogFragment) fragment).getDialog();
            final Window window = dialog != null ? dialog.getWindow() : null;
            if (window == null) {
                return;
            }
            window.setBackgroundDrawableResource(R.drawable.lightning_setup_sheet);
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {}

    @Override
    public void onActivityStarted(@NonNull Activity activity) {}

    @Override
    public void onActivityResumed(@NonNull Activity activity) {}

    @Override
    public void onActivityPaused(@NonNull Activity activity) {}

    @Override
    public void onActivityStopped(@NonNull Activity activity) {}

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {}

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {}
}
