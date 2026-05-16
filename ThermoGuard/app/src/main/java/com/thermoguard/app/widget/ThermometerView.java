package com.thermoguard.app.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.thermoguard.app.R;

public class ThermometerView extends View {

    private float minTemp = -20f;
    private float maxTemp = 80f;
    private float currentTemp = 25f;
    private String sensorName = "传感器";

    private float arcStartAngle = 140f;
    private float arcSweepAngle = 260f;
    private float arcWidth;

    private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tempTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float animatedTemp;
    private ValueAnimator animator;

    private final RectF arcRect = new RectF();
    private float centerX, centerY, arcRadius;
    private float density;

    private static final int COLOR_BLUE = 0xFF58A6FF;
    private static final int COLOR_TEAL = 0xFF00D4AA;
    private static final int COLOR_ORANGE = 0xFFFF6B35;
    private static final int COLOR_RED = 0xFFFF4444;
    private static final int COLOR_BG = 0xFF30363D;
    private static final int COLOR_TEXT_PRIMARY = 0xFFE6EDF3;
    private static final int COLOR_TEXT_SECONDARY = 0xFF8B949E;

    public ThermometerView(Context ctx) { super(ctx); init(null); }
    public ThermometerView(Context ctx, AttributeSet a) { super(ctx, a); init(a); }
    public ThermometerView(Context ctx, AttributeSet a, int d) { super(ctx, a, d); init(a); }

    private void init(AttributeSet attrs) {
        density = getResources().getDisplayMetrics().density;
        if (attrs != null) {
            TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.ThermometerView);
            minTemp = a.getFloat(R.styleable.ThermometerView_minTemp, -20f);
            maxTemp = a.getFloat(R.styleable.ThermometerView_maxTemp, 80f);
            arcStartAngle = a.getFloat(R.styleable.ThermometerView_arcStartAngle, 140f);
            arcSweepAngle = a.getFloat(R.styleable.ThermometerView_arcSweepAngle, 260f);
            arcWidth = a.getDimension(R.styleable.ThermometerView_arcWidth, dp(18));
            a.recycle();
        } else {
            arcWidth = dp(18);
        }

        arcBgPaint.setStyle(Paint.Style.STROKE);
        arcBgPaint.setStrokeWidth(arcWidth);
        arcBgPaint.setColor(COLOR_BG);
        arcBgPaint.setStrokeCap(Paint.Cap.ROUND);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(arcWidth);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setColor(COLOR_TEXT_SECONDARY);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);

        tickLabelPaint.setColor(COLOR_TEXT_SECONDARY);
        tickLabelPaint.setTextAlign(Paint.Align.CENTER);

        pointerPaint.setStyle(Paint.Style.FILL);
        pointerPaint.setColor(COLOR_TEAL);
        pointerPaint.setStrokeJoin(Paint.Join.ROUND);

        hubPaint.setStyle(Paint.Style.FILL);
        hubPaint.setColor(COLOR_TEXT_PRIMARY);

        tempTextPaint.setColor(COLOR_TEXT_PRIMARY);
        tempTextPaint.setFakeBoldText(true);
        tempTextPaint.setTextAlign(Paint.Align.CENTER);

        unitPaint.setColor(COLOR_TEXT_SECONDARY);
        unitPaint.setTextAlign(Paint.Align.CENTER);

        namePaint.setColor(COLOR_TEXT_SECONDARY);
        namePaint.setTextAlign(Paint.Align.CENTER);

        animatedTemp = currentTemp;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int size = Math.min(w, h);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float viewSize = Math.min(w, h);

        // Scale everything relative to view size
        float margin = viewSize * 0.12f;
        float textReserve = viewSize * 0.25f; // space reserved for center text

        centerX = w / 2f;
        centerY = h / 2f;
        // Arc fills the outer ring, leaving center empty for text
        arcRadius = (viewSize / 2f) - margin;
        arcRect.set(centerX - arcRadius, centerY - arcRadius,
                centerX + arcRadius, centerY + arcRadius);

        // Scale arc width proportional to view
        arcWidth = viewSize * 0.05f;
        arcBgPaint.setStrokeWidth(arcWidth);
        arcPaint.setStrokeWidth(arcWidth);

        // Scale text sizes proportional to view
        tempTextPaint.setTextSize(viewSize * 0.18f);
        tempTextPaint.setShadowLayer(dp(3), 0, 0, Color.argb(60, 0, 212, 170));
        unitPaint.setTextSize(viewSize * 0.07f);
        namePaint.setTextSize(viewSize * 0.05f);
        tickLabelPaint.setTextSize(viewSize * 0.04f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawBackgroundArc(canvas);
        drawColorZoneArcs(canvas);
        drawTickMarks(canvas);
        drawPointer(canvas);
        drawCenterHub(canvas);
        drawDigitalReadout(canvas);
        updatePointerColor();
    }

    private void drawBackgroundArc(Canvas canvas) {
        canvas.drawArc(arcRect, arcStartAngle, arcSweepAngle, false, arcBgPaint);
    }

    private void drawColorZoneArcs(Canvas canvas) {
        float[] breaks = {minTemp, 18f, 28f, 35f, maxTemp};
        int[] colors = {COLOR_BLUE, COLOR_TEAL, COLOR_ORANGE, COLOR_RED};
        for (int i = 0; i < colors.length; i++) {
            float s = Math.max(0, Math.min(1, (breaks[i] - minTemp) / (maxTemp - minTemp)));
            float e = Math.max(0, Math.min(1, (breaks[i + 1] - minTemp) / (maxTemp - minTemp)));
            float sweep = (e - s) * arcSweepAngle;
            if (sweep > 0) {
                arcPaint.setColor(colors[i]);
                canvas.drawArc(arcRect, arcStartAngle + s * arcSweepAngle, sweep, false, arcPaint);
            }
        }
    }

    private void drawTickMarks(Canvas canvas) {
        float tickOuter = arcRadius + arcWidth / 2f + dp(6);
        float tickInner = arcRadius - arcWidth / 2f - dp(2);
        float labelR = arcRadius - arcWidth / 2f - dp(12);

        for (int t = (int) Math.ceil(minTemp / 10) * 10; t <= maxTemp; t += 10) {
            float frac = (t - minTemp) / (maxTemp - minTemp);
            float ang = (float) Math.toRadians(arcStartAngle + frac * arcSweepAngle);
            float cos = (float) Math.cos(ang);
            float sin = (float) Math.sin(ang);

            boolean major = t % 20 == 0;
            float outer = major ? tickOuter : tickOuter - dp(3);
            float inner = major ? tickInner : tickInner + dp(3);
            tickPaint.setStrokeWidth(major ? dp(1.8f) : dp(1f));
            canvas.drawLine(centerX + inner * cos, centerY + inner * sin,
                    centerX + outer * cos, centerY + outer * sin, tickPaint);

            if (major) {
                canvas.drawText(String.valueOf(t),
                        centerX + labelR * cos,
                        centerY + labelR * sin + tickLabelPaint.getTextSize() / 3f,
                        tickLabelPaint);
            }
        }
    }

    private void drawPointer(Canvas canvas) {
        float frac = Math.max(0, Math.min(1, (animatedTemp - minTemp) / (maxTemp - minTemp)));
        float angDeg = arcStartAngle + frac * arcSweepAngle;
        float angRad = (float) Math.toRadians(angDeg);

        float tipR = arcRadius - arcWidth / 2f;
        float tipX = centerX + tipR * (float) Math.cos(angRad);
        float tipY = centerY + tipR * (float) Math.sin(angRad);

        float pw = dp(5);
        float ba1 = angRad + (float) Math.toRadians(90);
        float ba2 = angRad - (float) Math.toRadians(90);

        Path p = new Path();
        p.moveTo(tipX, tipY);
        p.lineTo(centerX + pw * (float) Math.cos(ba1), centerY + pw * (float) Math.sin(ba1));
        p.lineTo(centerX + pw * (float) Math.cos(ba2), centerY + pw * (float) Math.sin(ba2));
        p.close();

        pointerPaint.setShadowLayer(dp(4), 0, 0, Color.argb(80, 0, 0, 0));
        canvas.drawPath(p, pointerPaint);
        pointerPaint.clearShadowLayer();
    }

    private void drawCenterHub(Canvas canvas) {
        float hr = arcWidth * 0.6f;
        canvas.drawCircle(centerX, centerY, hr, hubPaint);
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(COLOR_BG);
        ring.setStrokeWidth(dp(1.5f));
        canvas.drawCircle(centerX, centerY, hr - dp(1), ring);
    }

    private void drawDigitalReadout(Canvas canvas) {
        // Place text exactly at the center — the arc is the outer ring, text goes in the middle
        String tempStr = String.format("%.1f", animatedTemp);
        float textH = tempTextPaint.getTextSize();
        float unitH = unitPaint.getTextSize();

        // Center the entire readout block vertically
        float totalH = textH + dp(4);
        float baseY = centerY + totalH * 0.3f;

        canvas.drawText(tempStr, centerX, baseY, tempTextPaint);

        // Unit to the right of the temperature number
        float tempW = tempTextPaint.measureText(tempStr);
        canvas.drawText("°C", centerX + tempW / 2f + dp(4), baseY - textH + unitH * 0.8f, unitPaint);

        // Sensor name below
        canvas.drawText(sensorName, centerX, baseY + dp(4) + namePaint.getTextSize(), namePaint);
    }

    private void updatePointerColor() {
        float f = (animatedTemp - minTemp) / (maxTemp - minTemp);
        if (f < 0.3f) pointerPaint.setColor(COLOR_BLUE);
        else if (f < 0.5f) pointerPaint.setColor(COLOR_TEAL);
        else if (f < 0.7f) pointerPaint.setColor(COLOR_ORANGE);
        else pointerPaint.setColor(COLOR_RED);
    }

    public void setTemperature(float t) { setTemperature(t, true); }
    public void setTemperature(float t, boolean animate) {
        float old = animatedTemp;
        currentTemp = t;
        if (animate && animator != null) animator.cancel();
        if (animate) {
            animator = ValueAnimator.ofFloat(old, t);
            animator.setDuration(500);
            animator.setInterpolator(new DecelerateInterpolator(2f));
            animator.addUpdateListener(a -> { animatedTemp = (float) a.getAnimatedValue(); invalidate(); });
            animator.start();
        } else { animatedTemp = t; invalidate(); }
    }

    public void setSensorName(String n) { sensorName = n; invalidate(); }
    public void setMinTemp(float m) { minTemp = m; invalidate(); }
    public void setMaxTemp(float m) { maxTemp = m; invalidate(); }

    private float dp(float v) { return v * density; }
}
