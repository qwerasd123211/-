package com.thermoguard.app.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import com.thermoguard.app.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SparkLineView extends View {

    private int lineColor = 0xFF00D4AA;
    private float lineWidth = 2f;
    private float dotRadius = 2.5f;
    private boolean showDots = true;
    private boolean showFill = true;
    private int fillAlpha = 30;

    private final List<Float> dataPoints = new ArrayList<>();
    private final int maxPoints = 8;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SparkLineView(Context context) {
        super(context);
        init(null);
    }

    public SparkLineView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    public SparkLineView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    private void init(AttributeSet attrs) {
        if (attrs != null) {
            TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.SparkLineView);
            lineColor = a.getColor(R.styleable.SparkLineView_lineColor, 0xFF00D4AA);
            lineWidth = a.getDimension(R.styleable.SparkLineView_lineWidth, dpToPx(2));
            dotRadius = a.getDimension(R.styleable.SparkLineView_dotRadius, dpToPx(2.5f));
            showDots = a.getBoolean(R.styleable.SparkLineView_showDots, true);
            showFill = a.getBoolean(R.styleable.SparkLineView_showFill, true);
            fillAlpha = a.getInt(R.styleable.SparkLineView_fillAlpha, 30);
            a.recycle();
        }

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(lineWidth);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        dotPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (dataPoints.size() < 2) {
            if (dataPoints.size() == 1) {
                dotPaint.setColor(lineColor);
                canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, dotRadius * 2, dotPaint);
            }
            return;
        }

        float min = Collections.min(dataPoints);
        float max = Collections.max(dataPoints);
        float range = max - min;
        if (range < 0.5f) range = 0.5f;
        float padding = range * 0.1f;
        min -= padding;
        max += padding;

        float usableWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        float usableHeight = getHeight() - getPaddingTop() - getPaddingBottom();
        float baseY = getPaddingTop() + usableHeight;
        float stepX = dataPoints.size() > 1 ? usableWidth / (dataPoints.size() - 1) : 0;

        Path linePath = new Path();
        Path fillPath = new Path();
        List<Float> pointXs = new ArrayList<>();

        for (int i = 0; i < dataPoints.size(); i++) {
            float x = getPaddingLeft() + i * stepX;
            float fraction = (dataPoints.get(i) - min) / (max - min);
            float y = baseY - fraction * usableHeight;
            pointXs.add(x);

            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, baseY);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
        }

        fillPath.lineTo(pointXs.get(pointXs.size() - 1), baseY);
        fillPath.close();

        linePaint.setColor(lineColor);
        linePaint.setStrokeWidth(lineWidth);

        if (showFill) {
            int topColor = Color.argb(fillAlpha, Color.red(lineColor),
                    Color.green(lineColor), Color.blue(lineColor));
            int bottomColor = Color.argb(0, Color.red(lineColor),
                    Color.green(lineColor), Color.blue(lineColor));
            Shader shader = new LinearGradient(0, getPaddingTop(), 0, baseY,
                    topColor, bottomColor, Shader.TileMode.CLAMP);
            fillPaint.setShader(shader);
            canvas.drawPath(fillPath, fillPaint);
        }

        canvas.drawPath(linePath, linePaint);

        if (showDots) {
            for (int i = 0; i < dataPoints.size(); i++) {
                float fraction = (dataPoints.get(i) - min) / (max - min);
                float y = baseY - fraction * usableHeight;
                dotPaint.setColor(lineColor);
                canvas.drawCircle(pointXs.get(i), y, dotRadius, dotPaint);
            }
        }
    }

    public void addDataPoint(float temperature) {
        dataPoints.add(temperature);
        while (dataPoints.size() > maxPoints) {
            dataPoints.remove(0);
        }
        invalidate();
    }

    public void setDataPoints(List<Float> values) {
        dataPoints.clear();
        dataPoints.addAll(values);
        invalidate();
    }

    public void setLineColor(int color) {
        this.lineColor = color;
        invalidate();
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
