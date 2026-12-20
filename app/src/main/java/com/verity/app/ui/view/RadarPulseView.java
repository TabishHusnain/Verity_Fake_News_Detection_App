package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Live rotating editorial radar sweep with concentric pulse rings and blip indicators.
 */
public class RadarPulseView extends View {

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float angleDeg = 0f;
    private float pulsePhase = 0f;
    private ValueAnimator animator;
    private int secondaryColor;

    public RadarPulseView(Context context) {
        super(context);
        init(context);
    }

    public RadarPulseView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public RadarPulseView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        secondaryColor = ContextCompat.getColor(context, R.color.verity_secondary);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline));
        blipPaint.setColor(ContextCompat.getColor(context, R.color.verity_primary));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animator != null && animator.isRunning()) return;
        animator = ValueAnimator.ofFloat(0f, 360f);
        animator.setDuration(3200);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            angleDeg = (float) a.getAnimatedValue();
            pulsePhase = (angleDeg % 180f) / 180f;
            invalidate();
        });
        animator.start();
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
        float cy = h / 2f;
        float r = Math.min(w, h) / 2f - 4f * dp;

        ringPaint.setStrokeWidth(1.2f * dp);
        canvas.drawCircle(cx, cy, r, ringPaint);
        canvas.drawCircle(cx, cy, r * 0.65f, ringPaint);
        canvas.drawCircle(cx, cy, r * 0.32f, ringPaint);

        int sweepTransparent = Color.argb(0, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor));
        int sweepGlow = Color.argb(95, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor));
        sweepPaint.setShader(new SweepGradient(cx, cy,
                new int[]{sweepTransparent, sweepTransparent, sweepGlow},
                new float[]{0f, 0.78f, 1f}));

        canvas.save();
        canvas.rotate(angleDeg, cx, cy);
        canvas.drawCircle(cx, cy, r, sweepPaint);
        canvas.restore();

        // Two pulsing radar blips
        int alpha = Math.round((1f - pulsePhase) * 230);
        blipPaint.setAlpha(alpha);
        canvas.drawCircle(cx + r * 0.45f, cy - r * 0.30f, 3.5f * dp, blipPaint);
        canvas.drawCircle(cx - r * 0.35f, cy + r * 0.40f, 3.0f * dp, blipPaint);
    }
}
