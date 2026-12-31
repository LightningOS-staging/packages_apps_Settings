/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings;

import android.app.Activity;
import android.app.Application;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;

import com.android.internal.util.lightning.ControlStyles;
import com.android.internal.util.lightning.SliderStyleDrawable;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

final class LightningControlStyler implements Application.ActivityLifecycleCallbacks {

    private final Map<Activity, Long> mStyles = new WeakHashMap<>();
    private final Set<View> mStyled = Collections.newSetFromMap(new WeakHashMap<>());

    private static long styles(Activity activity) {
        return ((long) ControlStyles.switchStyle(activity) << 32)
                | ControlStyles.sliderStyle(activity);
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
        final long styles = styles(activity);
        mStyles.put(activity, styles);
        if (styles == 0) {
            return;
        }
        final int switchStyle = (int) (styles >>> 32);
        final int sliderStyle = (int) styles;
        final View root = activity.getWindow().getDecorView();
        final ViewTreeObserver.OnGlobalLayoutListener listener =
                () -> style(root, switchStyle, sliderStyle);
        root.getViewTreeObserver().addOnGlobalLayoutListener(listener);
        root.getViewTreeObserver().addOnScrollChangedListener(
                () -> style(root, switchStyle, sliderStyle));
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        final Long styles = mStyles.get(activity);
        if (styles != null && styles != styles(activity)) {
            activity.recreate();
        }
    }

    private void style(View view, int switchStyle, int sliderStyle) {
        if (view instanceof SwitchCompat) {
            if (switchStyle != ControlStyles.DEFAULT && mStyled.add(view)) {
                styleSwitch((SwitchCompat) view, switchStyle);
            }
        } else if (view instanceof Slider) {
            if (sliderStyle != ControlStyles.DEFAULT && mStyled.add(view)) {
                styleSlider((Slider) view, sliderStyle);
            }
        } else if (view instanceof SeekBar) {
            if (sliderStyle != ControlStyles.DEFAULT && mStyled.add(view)) {
                styleSeekBar((SeekBar) view, sliderStyle);
            }
        } else if (view instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                style(group.getChildAt(i), switchStyle, sliderStyle);
            }
        }
    }

    private static void styleSwitch(SwitchCompat view, int style) {
        if (view instanceof MaterialSwitch) {
            ((MaterialSwitch) view).setTrackDecorationDrawable(null);
            ((MaterialSwitch) view).setThumbIconDrawable(null);
        }
        view.setShowText(false);
        view.setSplitTrack(false);
        view.setThumbTextPadding(0);
        view.setSwitchMinWidth(0);
        view.setTrackTintList(null);
        view.setThumbTintList(null);
        view.setTrackDrawable(ControlStyles.switchTrack(view.getContext(), style));
        view.setThumbDrawable(ControlStyles.switchThumb(view.getContext(), style));
        view.refreshDrawableState();
        view.jumpDrawablesToCurrentState();
    }

    private static void styleSlider(Slider slider, int style) {
        final ColorStateList clear = ColorStateList.valueOf(Color.TRANSPARENT);
        slider.setTrackActiveTintList(clear);
        slider.setTrackInactiveTintList(clear);
        slider.setThumbTintList(clear);
        slider.setHaloTintList(clear);
        slider.setTickVisible(false);
        final SliderStyleDrawable drawable = ControlStyles.slider(slider.getContext(), style);
        slider.setBackground(drawable);
        final ViewTreeObserver.OnPreDrawListener preDraw = () -> {
            final float span = slider.getValueTo() - slider.getValueFrom();
            drawable.setHorizontalInset(slider.getTrackSidePadding());
            drawable.setLevel(span > 0
                    ? Math.round((slider.getValue() - slider.getValueFrom()) / span * 10000) : 0);
            return true;
        };
        slider.getViewTreeObserver().addOnPreDrawListener(preDraw);
        slider.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
                view.getViewTreeObserver().addOnPreDrawListener(preDraw);
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                view.getViewTreeObserver().removeOnPreDrawListener(preDraw);
            }
        });
    }

    private static void styleSeekBar(SeekBar seekBar, int style) {
        final Drawable progress = seekBar.getProgressDrawable();
        if (!(progress instanceof LayerDrawable)
                || ((LayerDrawable) progress)
                        .findDrawableByLayerId(android.R.id.progress) == null) {
            return;
        }
        final Drawable thumb = ControlStyles.sliderThumb(seekBar.getContext());
        seekBar.setSplitTrack(false);
        seekBar.setProgressTintList(null);
        seekBar.setProgressBackgroundTintList(null);
        seekBar.setSecondaryProgressTintList(null);
        seekBar.setThumbTintList(null);
        final SliderStyleDrawable drawable = ControlStyles.slider(seekBar.getContext(), style);
        final Object accent = seekBar.getTag(R.id.lightning_slider_accent);
        if (accent != null) {
            drawable.setAccent((int) accent);
        }
        seekBar.setProgressDrawable(drawable);
        seekBar.setThumb(thumb);
        seekBar.setThumbOffset(thumb.getIntrinsicWidth() / 2);
        seekBar.refreshDrawableState();
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {}

    @Override
    public void onActivityPaused(@NonNull Activity activity) {}

    @Override
    public void onActivityStopped(@NonNull Activity activity) {}

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {}

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {}
}
