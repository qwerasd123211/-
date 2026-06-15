package com.thermoguard.app.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.widget.AppCompatTextView;

import java.util.Locale;

public class ScrollCounterView extends AppCompatTextView {

    private float currentValue = 0f;
    private ValueAnimator animator;

    public ScrollCounterView(Context context) {
        super(context);
        init();
    }

    public ScrollCounterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ScrollCounterView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setTypeface(Typeface.MONOSPACE);
        setTextSize(24);
        setText(String.format(Locale.getDefault(), "%.1f", 0f));
    }

    public void setValue(float newValue) {
        setValue(newValue, true);
    }

    public void setValue(float newValue, boolean animate) {
        if (animator != null) {
            animator.cancel();
        }

        if (animate) {
            float oldValue = currentValue;
            animator = ValueAnimator.ofFloat(oldValue, newValue);
            animator.setDuration(300);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                currentValue = (float) a.getAnimatedValue();
                setText(String.format(Locale.getDefault(), "%.1f", currentValue));
            });
            animator.start();
        } else {
            currentValue = newValue;
            setText(String.format(Locale.getDefault(), "%.1f", newValue));
        }
    }

    public float getValue() {
        return currentValue;
    }
}
