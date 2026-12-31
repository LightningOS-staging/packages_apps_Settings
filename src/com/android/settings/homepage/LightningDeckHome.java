/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.widget.LightningPalette;

import java.util.List;

final class LightningDeckHome implements LightningStageLayout {

    private int mIndex;

    @Override
    public void build(LightningHomeStage s) {
        final List<Preference> items = s.all();
        mIndex = Math.max(0, Math.min(mIndex, items.size() - 1));
        final LinearLayout page = s.fixed();
        s.header(page);

        final int screen = s.getResources().getDisplayMetrics().widthPixels;
        final int width = Math.min(s.dp(310), screen - s.dp(80));
        final Deck deck = new Deck(s.getContext(), width + s.dp(10));
        final LinearLayout cards = new LinearLayout(s.getContext());
        final int side = Math.max(0, (screen - width) / 2);
        cards.setPadding(side, 0, side, 0);
        for (Preference preference : items) {
            final LinearLayout.LayoutParams params = LightningHomeStage.size(width,
                    LinearLayout.LayoutParams.MATCH_PARENT);
            params.setMarginEnd(s.dp(10));
            cards.addView(card(s, preference), params);
        }
        deck.addView(cards, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT));
        final LinearLayout.LayoutParams body = s.isShort()
                ? LightningHomeStage.size(LinearLayout.LayoutParams.MATCH_PARENT, s.dp(440))
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        body.topMargin = s.dp(12);
        body.leftMargin = -s.dp(16);
        body.rightMargin = -s.dp(16);
        page.addView(deck, body);

        final HorizontalScrollView strip = new HorizontalScrollView(s.getContext());
        strip.setHorizontalScrollBarEnabled(false);
        final LinearLayout shapes = new LinearLayout(s.getContext());
        shapes.setPadding(s.dp(16), s.dp(16), s.dp(16), s.dp(16));
        for (int i = 0; i < items.size(); i++) {
            final Preference preference = items.get(i);
            final int index = i;
            final FrameLayout ring = new FrameLayout(s.getContext());
            ring.addView(s.badge(preference, 48),
                    new FrameLayout.LayoutParams(s.dp(48), s.dp(48), Gravity.CENTER));
            ring.setContentDescription(preference.getTitle());
            s.tap(ring, () -> deck.snap(index, true));
            final LinearLayout.LayoutParams params =
                    LightningHomeStage.size(s.dp(60), s.dp(60));
            params.setMarginEnd(s.dp(6));
            shapes.addView(ring, params);
        }
        strip.addView(shapes);
        s.foot(strip, LinearLayout.LayoutParams.WRAP_CONTENT);
        mark(s, shapes, items, strip);
        deck.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
            final int index = Math.max(0, Math.min(items.size() - 1,
                    Math.round(x / (float) (width + s.dp(10)))));
            if (index != mIndex) {
                mIndex = index;
                mark(s, shapes, items, strip);
            }
        });
        deck.post(() -> deck.snap(mIndex, false));
    }

    private void mark(LightningHomeStage s, LinearLayout shapes, List<Preference> items,
            HorizontalScrollView strip) {
        for (int i = 0; i < shapes.getChildCount(); i++) {
            final View ring = shapes.getChildAt(i);
            final boolean on = i == mIndex;
            ring.setSelected(on);
            final android.graphics.drawable.GradientDrawable border =
                    new android.graphics.drawable.GradientDrawable();
            border.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            border.setStroke(s.dp(3),
                    s.color(s.entry(items.get(i)).tone.accent));
            ring.setBackground(on ? border : null);
        }
        strip.post(() -> {
            final View ring = shapes.getChildAt(mIndex);
            if (ring != null) {
                strip.smoothScrollTo(ring.getLeft() - (strip.getWidth() - ring.getWidth()) / 2, 0);
            }
        });
    }

    private View card(LightningHomeStage s, Preference preference) {
        final LightningPalette.Tone tone = s.entry(preference).tone;
        final int on = s.color(tone.onContainer);
        final LinearLayout card = s.column();
        card.setPadding(s.dp(18), s.dp(22), s.dp(18), s.dp(18));
        card.addView(s.badge(preference, 88));
        card.addView(s.text(preference.getTitle(), 32, 760, on), s.full(14));
        final CharSequence summary = s.summary(preference);
        if (summary != null) {
            card.addView(s.text(summary, 14, 600, on), s.full(4));
        }
        card.addView(new Space(s.getContext()),
                new LinearLayout.LayoutParams(0, s.dp(12), 1));
        for (LightningHomeShortcuts.Shortcut shortcut
                : LightningHomeShortcuts.of(s.key(preference), 3)) {
            card.addView(s.shortcut(preference, shortcut, 14), s.full(3));
        }
        final View button = s.button(s.str(R.string.lt_stage_open), s.color(tone.accent),
                s.color(tone.onAccent), 26);
        s.link(button, preference);
        card.addView(button, s.full(10));

        final ScrollView scroller = new ScrollView(s.getContext());
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setFillViewport(true);
        scroller.setNestedScrollingEnabled(true);
        scroller.setBackground(s.shape(s.color(tone.container), 48));
        scroller.setClipToOutline(true);
        scroller.addView(card);
        return scroller;
    }

    private static final class Deck extends HorizontalScrollView {

        private final int mStep;
        private boolean mFlung;
        private int mFrom;

        Deck(Context context, int step) {
            super(context);
            mStep = step;
            setHorizontalScrollBarEnabled(false);
            setFillViewport(true);
        }

        void snap(int index, boolean smooth) {
            if (smooth) {
                smoothScrollTo(index * mStep, 0);
            } else {
                scrollTo(index * mStep, 0);
            }
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                mFrom = Math.round(getScrollX() / (float) mStep);
            }
            return super.onInterceptTouchEvent(event);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                mFrom = Math.round(getScrollX() / (float) mStep);
                mFlung = false;
            }
            final boolean handled = super.onTouchEvent(event);
            if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                    && !mFlung) {
                snap(Math.round(getScrollX() / (float) mStep), true);
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                mFlung = false;
            }
            return handled;
        }

        @Override
        public void fling(int velocity) {
            mFlung = true;
            snap(Math.max(0, mFrom + (velocity > 0 ? 1 : -1)), true);
        }
    }
}
