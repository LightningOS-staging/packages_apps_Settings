/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Context;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.settings.R;

import java.util.List;

final class LightningDialHome implements LightningStageLayout {

    private static final int RADIUS = 205;

    private String mSelected = LightningHomeStage.DISPLAY;

    @Override
    public void build(LightningHomeStage s) {
        final LinearLayout page = s.page();
        s.header(page);
        final LinearLayout card = s.column();
        page.addView(card, s.full(12));
        final Wheel wheel = new Wheel(s, card);
        wheel.fill();
        s.foot(wheel, 250);
    }

    private final class Wheel extends FrameLayout {

        private final LightningHomeStage mStage;
        private final LinearLayout mCard;
        private final int mSlop;
        private float mStart;

        Wheel(LightningHomeStage stage, LinearLayout card) {
            super((Context) stage.getContext());
            mStage = stage;
            mCard = card;
            mSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        }

        private int selected(List<Preference> items) {
            for (int i = 0; i < items.size(); i++) {
                if (mSelected.equals(mStage.key(items.get(i)))) {
                    return i;
                }
            }
            return 0;
        }

        private void turn(int steps) {
            final List<Preference> items = mStage.all();
            final int count = items.size();
            if (count == 0) {
                return;
            }
            mSelected = mStage.key(items.get(Math.floorMod(selected(items) + steps, count)));
            fill();
        }

        void fill() {
            final LightningHomeStage s = mStage;
            final List<Preference> items = s.all();
            final int count = items.size();
            final int index = selected(items);
            final Preference current = items.get(index);
            mSelected = s.key(current);
            card(current);

            removeAllViews();
            final ShapeDrawable disc = new ShapeDrawable(new OvalShape());
            disc.getPaint().setColor(s.material(s.color(R.color.lt_surface)));
            final View back = new View(getContext());
            back.setBackground(disc);
            final LayoutParams under = new LayoutParams(
                    LayoutParams.MATCH_PARENT, s.dp(500), Gravity.TOP);
            under.setMargins(-s.dp(20), s.dp(8), -s.dp(20), 0);
            addView(back, under);

            final float step = 360f / count;
            for (int i = 0; i < count; i++) {
                final int offset = Math.floorMod(i - index + count / 2, count) - count / 2;
                final float angle = offset * step;
                if (Math.abs(angle) > 70) {
                    continue;
                }
                final Preference preference = items.get(i);
                final boolean on = i == index;
                final LinearLayout item = s.column();
                item.setGravity(Gravity.CENTER_HORIZONTAL);
                item.addView(s.badge(preference, on ? 58 : 46));
                final TextView name = s.single(s.shortTitle(preference), 10, on ? 800 : 600,
                        s.color(R.color.lt_on_surface));
                name.setGravity(Gravity.CENTER);
                item.addView(name, LightningHomeStage.size(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                item.setContentDescription(preference.getTitle());
                item.setSelected(on);
                final String key = s.key(preference);
                s.tap(item, () -> {
                    mSelected = key;
                    fill();
                });
                final double radians = Math.toRadians(angle);
                final LayoutParams params = new LayoutParams(s.dp(64),
                        LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                params.topMargin = s.dp((float) (250 - RADIUS * Math.cos(radians))
                        - (on ? 32 : 26));
                item.setTranslationX(s.dp((float) (RADIUS * Math.sin(radians))));
                addView(item, params);
            }

            arrow(-75, 180, R.string.lt_stage_previous, -1);
            arrow(75, 0, R.string.lt_stage_next, 1);
            final Preference thunderbolt = s.find(LightningHomeStage.THUNDERBOLT);
            if (thunderbolt != null) {
                final View button = s.badge(thunderbolt, 64);
                button.setContentDescription(thunderbolt.getTitle());
                s.link(button, thunderbolt);
                final LayoutParams params = new LayoutParams(s.dp(64), s.dp(64),
                        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                params.bottomMargin = s.dp(36);
                addView(button, params);
            }
        }

        private void arrow(int x, int rotation, int description, int steps) {
            final LightningHomeStage s = mStage;
            final FrameLayout button = new FrameLayout(getContext());
            button.setBackground(s.pressable(
                    s.shape(s.color(R.color.lt_container_high), 24)));
            final View icon = s.image(R.drawable.ic_lt_chevron_right,
                    s.color(R.color.lt_on_surface));
            icon.setRotation(rotation);
            button.addView(icon, new LayoutParams(s.dp(26), s.dp(26), Gravity.CENTER));
            button.setContentDescription(s.str(description));
            s.tap(button, () -> turn(steps));
            final LayoutParams params = new LayoutParams(s.dp(48), s.dp(48),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            params.bottomMargin = s.dp(44);
            button.setTranslationX(s.dp(x));
            addView(button, params);
        }

        private void card(Preference preference) {
            final LightningHomeStage s = mStage;
            final int on = s.color(s.entry(preference).tone.onContainer);
            mCard.removeAllViews();
            mCard.setPadding(s.dp(18), s.dp(18), s.dp(18), s.dp(18));
            mCard.setBackground(s.shape(s.color(s.entry(preference).tone.container), 40));
            final LinearLayout head = s.line();
            head.addView(s.badge(preference, 52));
            head.addView(s.texts(preference.getTitle(), s.summary(preference), on, on),
                    s.weighted(12));
            mCard.addView(head);
            int top = 12;
            for (LightningHomeShortcuts.Shortcut shortcut
                    : LightningHomeShortcuts.of(mSelected, 3)) {
                mCard.addView(s.shortcut(preference, shortcut, 14), s.full(top));
                top = 3;
            }
            final View button = s.button(
                    s.str(R.string.lt_stage_open_one, s.shortTitle(preference)),
                    s.color(s.entry(preference).tone.accent),
                    s.color(s.entry(preference).tone.onAccent), 23);
            s.link(button, preference);
            mCard.addView(button, s.full(10));
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                mStart = event.getX();
                return false;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE
                    && Math.abs(event.getX() - mStart) > mSlop) {
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                mStart = event.getX();
                getParent().requestDisallowInterceptTouchEvent(true);
            } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE
                    && Math.abs(event.getX() - mStart) >= mStage.dp(40)) {
                turn(event.getX() < mStart ? 1 : -1);
                mStart = event.getX();
            }
            return true;
        }
    }
}
