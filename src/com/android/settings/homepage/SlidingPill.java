/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.View;

import android.view.animation.OvershootInterpolator;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

final class SlidingPill extends Drawable {

    private final Drawable mTrack;
    private final Drawable mPill;
    private final FloatValueHolder mLeft = new FloatValueHolder();
    private final FloatValueHolder mRight = new FloatValueHolder();
    private final SpringAnimation mLeftSpring = spring(mLeft);
    private final SpringAnimation mRightSpring = spring(mRight);
    private int mTop;
    private int mBottom;
    private View mTarget;

    SlidingPill(Drawable track, Drawable pill) {
        mTrack = track;
        mPill = pill;
    }

    private SpringAnimation spring(FloatValueHolder holder) {
        final SpringAnimation animation = new SpringAnimation(holder);
        animation.setSpring(new SpringForce().setStiffness(500f).setDampingRatio(0.75f));
        animation.addUpdateListener((a, value, velocity) -> invalidateSelf());
        return animation;
    }

    void snapTo(View item) {
        mLeftSpring.cancel();
        mRightSpring.cancel();
        mLeft.setValue(item.getLeft());
        mRight.setValue(item.getRight());
        mTarget = item;
        mTop = item.getTop();
        mBottom = item.getBottom();
        invalidateSelf();
    }

    void slideTo(View item) {
        if (mRight.getValue() == 0) {
            snapTo(item);
            return;
        }
        mTarget = item;
        mTop = item.getTop();
        mBottom = item.getBottom();
        mLeftSpring.animateToFinalPosition(item.getLeft());
        mRightSpring.animateToFinalPosition(item.getRight());
        invalidateSelf();
    }

    static void squashOnPress(View view, Runnable onFrame) {
        final StateListAnimator states = new StateListAnimator();
        states.addState(new int[] {android.R.attr.state_pressed}, scale(view, 0.9f, onFrame));
        states.addState(new int[0], scale(view, 1f, onFrame));
        view.setStateListAnimator(states);
    }

    private static ObjectAnimator scale(View view, float to, Runnable onFrame) {
        final ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, to),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, to));
        animator.setDuration(to < 1 ? 100 : 300);
        if (to == 1) {
            animator.setInterpolator(new OvershootInterpolator(3));
        }
        animator.addUpdateListener(a -> onFrame.run());
        return animator;
    }

    static void pop(View icon, View label) {
        for (DynamicAnimation.ViewProperty property : new DynamicAnimation.ViewProperty[] {
                DynamicAnimation.SCALE_X, DynamicAnimation.SCALE_Y}) {
            final SpringAnimation spring = new SpringAnimation(icon, property);
            spring.setSpring(new SpringForce(1).setStiffness(400f).setDampingRatio(0.45f));
            spring.setStartValue(0.5f);
            spring.start();
        }
        label.setAlpha(0);
        label.animate().alpha(1).setDuration(250);
    }

    static void slideIn(View page, boolean forward) {
        float offset = 48 * page.getResources().getDisplayMetrics().density;
        if (page.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) {
            offset = -offset;
        }
        final SpringAnimation animation =
                new SpringAnimation(page, DynamicAnimation.TRANSLATION_X);
        animation.setSpring(new SpringForce(0).setStiffness(500f)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY));
        animation.setStartValue(forward ? offset : -offset);
        animation.start();
    }

    @Override
    public void draw(Canvas canvas) {
        mTrack.setBounds(getBounds());
        mTrack.draw(canvas);
        final float squash = mTarget == null ? 0 : (1 - mTarget.getScaleX()) / 2;
        final float dx = (mRight.getValue() - mLeft.getValue()) * squash;
        final float dy = (mBottom - mTop) * squash;
        mPill.setBounds(Math.round(mLeft.getValue() + dx), Math.round(mTop + dy),
                Math.round(mRight.getValue() - dx), Math.round(mBottom - dy));
        mPill.draw(canvas);
    }

    @Override
    public void getOutline(Outline outline) {
        mTrack.setBounds(getBounds());
        mTrack.getOutline(outline);
    }

    @Override
    public void setAlpha(int alpha) {
        mTrack.setAlpha(alpha);
        mPill.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        mTrack.setColorFilter(colorFilter);
        mPill.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
