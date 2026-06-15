package com.thermoguard.app.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

public class FloatingChatBubble extends FrameLayout {

    private float dX, dY, startX, startY;
    private float downRawX, downRawY;
    private boolean isDragging;
    private OnClickListener clickListener;
    private int screenWidth, screenHeight;
    private TextView iconText;

    public FloatingChatBubble(Context context) { super(context); init(); }
    public FloatingChatBubble(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public FloatingChatBubble(Context context, AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); init(); }

    private void init() {
        setClickable(true);
        setFocusable(true);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xFF00D4AA);
        bg.setStroke(dp(2), Color.parseColor("#AAFFFFFF"));
        setBackground(bg);
        setElevation(dp(8));

        // Shadow effect
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        setAlpha(0.9f);

        iconText = new TextView(getContext());
        iconText.setText("AI");
        iconText.setTextColor(Color.parseColor("#0D1117"));
        iconText.setTextSize(14);
        iconText.setTypeface(null, android.graphics.Typeface.BOLD);
        LayoutParams iconParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        iconParams.gravity = Gravity.CENTER;
        addView(iconText, iconParams);

        // Entrance animation
        post(() -> {
            setScaleX(0f);
            setScaleY(0f);
            animate().scaleX(1f).scaleY(1f)
                    .setDuration(400)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
        });
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                dX = getX() - event.getRawX();
                dY = getY() - event.getRawY();
                startX = getX();
                startY = getY();
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                isDragging = false;
                animate().scaleX(1.08f).scaleY(1.08f).setDuration(100).start();
                return true;

            case MotionEvent.ACTION_MOVE:
                float dx = Math.abs(event.getRawX() - downRawX);
                float dy = Math.abs(event.getRawY() - downRawY);
                if (dx > dp(8) || dy > dp(8)) {
                    isDragging = true;
                }
                if (isDragging) {
                    float newX = dX + event.getRawX();
                    float newY = dY + event.getRawY();
                    // Clamp to screen
                    newX = Math.max(0, Math.min(newX, screenWidth - getWidth()));
                    newY = Math.max(dp(80), Math.min(newY, screenHeight - getWidth() - dp(60)));
                    animate().x(newX).y(newY).setDuration(0).start();
                }
                return true;

            case MotionEvent.ACTION_UP:
                animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                if (!isDragging && clickListener != null) {
                    clickListener.onClick(this);
                }
                if (isDragging) {
                    snapToEdge();
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void snapToEdge() {
        float currentX = getX();
        float centerX = currentX + getWidth() / 2f;
        float targetX;
        if (centerX < screenWidth / 2f) {
            targetX = dp(8); // snap left
        } else {
            targetX = screenWidth - getWidth() - dp(8); // snap right
        }
        animate().x(targetX).setDuration(200).start();
    }

    public void setScreenSize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        // Position at center-right
        setX(width - getWidth() - dp(16));
        setY((height - getHeight()) / 2f);
    }

    @Override
    public void setOnClickListener(OnClickListener listener) {
        this.clickListener = listener;
    }

    private int dp(float dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
