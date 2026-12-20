package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Animated 5-axis Forensic Radar Pentagon:
 * Authority, Grounding, Neutrality, Context, Virality Safety.
 */
public class BiasRadarChartView extends View {

    private static final String[] AXES = new String[]{
            "Source", "Proof", "Tone", "Context", "Safety"
    };

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path polyPath = new Path();
    private final Path gridPath = new Path();

    private final float[] values = new float[]{0.6f, 0.5f, 0.7f, 0.6f, 0.65f};
    private float animProgress = 1f;
    private int selectedAxis = -1;
    private ValueAnimator animator;

    public BiasRadarChartView(Context context) {
        super(context);
        init(context);
    }

    public BiasRadarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public BiasRadarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        int primary = ContextCompat.getColor(context, R.color.verity_primary);
        int secondary = ContextCompat.getColor(context, R.color.verity_secondary);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline));

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.argb(65, Color.red(secondary), Color.green(secondary), Color.blue(secondary)));

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(secondary);

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(primary);

        labelPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true);
    }

    public void setScoresAnimated(int authority, int grounding, int neutrality, int contextScore, int safety) {
        values[0] = clamp01(authority / 100f);
        values[1] = clamp01(grounding / 100f);
        values[2] = clamp01(neutrality / 100f);
        values[3] = clamp01(contextScore / 100f);
        values[4] = clamp01(safety / 100f);

        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(900);
        animator.setInterpolator(new OvershootInterpolator(1.1f));
        animator.addUpdateListener(a -> {
            animProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private float clamp01(float v) {
        return Math.max(0.08f, Math.min(1f, v));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            selectedAxis = (selectedAxis + 1) % 5;
            performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float dp = getResources().getDisplayMetrics().density;
        float cx = w / 2f;
        float cy = h / 2f + 4f * dp;
        float radius = Math.min(w, h) * 0.34f;

        gridPaint.setStrokeWidth(1f * dp);
        strokePaint.setStrokeWidth(2.4f * dp);
        labelPaint.setTextSize(10.5f * dp);

        // Draw 3 concentric pentagon rings + spokes
        for (int ring = 1; ring <= 3; ring++) {
            float rr = radius * (ring / 3f);
            gridPath.reset();
            for (int i = 0; i < 5; i++) {
                double angle = -Math.PI / 2 + i * (2 * Math.PI / 5);
                float x = (float) (cx + rr * Math.cos(angle));
                float y = (float) (cy + rr * Math.sin(angle));
                if (i == 0) gridPath.moveTo(x, y);
                else gridPath.lineTo(x, y);
                if (ring == 3) {
                    canvas.drawLine(cx, cy, x, y, gridPaint);
                }
            }
            gridPath.close();
            canvas.drawPath(gridPath, gridPaint);
        }

        // Draw data polygon
        polyPath.reset();
        float[] px = new float[5];
        float[] py = new float[5];
        for (int i = 0; i < 5; i++) {
            double angle = -Math.PI / 2 + i * (2 * Math.PI / 5);
            float rr = radius * values[i] * animProgress;
            px[i] = (float) (cx + rr * Math.cos(angle));
            py[i] = (float) (cy + rr * Math.sin(angle));
            if (i == 0) polyPath.moveTo(px[i], py[i]);
            else polyPath.lineTo(px[i], py[i]);
        }
        polyPath.close();
        canvas.drawPath(polyPath, fillPaint);
        canvas.drawPath(polyPath, strokePaint);

        // Draw vertices & axis labels
        for (int i = 0; i < 5; i++) {
            double angle = -Math.PI / 2 + i * (2 * Math.PI / 5);
            float dotR = (i == selectedAxis) ? 5.5f * dp : 3.8f * dp;
            canvas.drawCircle(px[i], py[i], dotR, dotPaint);

            float lx = (float) (cx + (radius + 18f * dp) * Math.cos(angle));
            float ly = (float) (cy + (radius + 16f * dp) * Math.sin(angle));
            String txt = (i == selectedAxis)
                    ? AXES[i] + " " + Math.round(values[i] * 100) + "%"
                    : AXES[i];
            canvas.drawText(txt, lx, ly + 4f * dp, labelPaint);
        }
    }
}
