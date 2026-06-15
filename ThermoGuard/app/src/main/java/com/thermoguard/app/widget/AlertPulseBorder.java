package com.thermoguard.app.widget;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

public class AlertPulseBorder extends Drawable {

    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int borderColor = 0xFFFF4444;
    private float cornerRadius = 8f;
    private float strokeWidth = 3f;
    private int alpha = 255;

    private ValueAnimator animator;

    public AlertPulseBorder() {
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokeWidth);
        borderPaint.setColor(borderColor);
    }

    public AlertPulseBorder(int color, float cornerRadiusDp, float strokeWidthDp) {
        this.borderColor = color;
        this.cornerRadius = cornerRadiusDp;
        this.strokeWidth = strokeWidthDp;
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokeWidth);
        borderPaint.setColor(borderColor);
    }

    public void start() {
        if (animator != null) return;

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(800);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            float fraction = (float) a.getAnimatedValue();
            alpha = (int) (180 + 75 * fraction);
            strokeWidth = 2f + 3f * fraction;
            borderPaint.setStrokeWidth(strokeWidth);
            borderPaint.setAlpha(alpha);
            invalidateSelf();
        });
        animator.start();
    }

    public void stop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        alpha = 255;
        strokeWidth = 3f;
        borderPaint.setAlpha(alpha);
        borderPaint.setStrokeWidth(strokeWidth);
        invalidateSelf();
    }

    @Override
    public void draw(Canvas canvas) {
        RectF rect = new RectF(getBounds());
        rect.inset(strokeWidth / 2f, strokeWidth / 2f);
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        borderPaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        borderPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
