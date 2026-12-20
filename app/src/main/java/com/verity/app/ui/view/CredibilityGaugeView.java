package com.verity.app.ui.view;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Animated 240-degree credibility score arc with Crimson -> Amber -> Emerald ArgbEvaluator transitions.
 */
public class CredibilityGaugeView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scoreTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private final ArgbEvaluator argbEvaluator = new ArgbEvaluator();

    private int colorFalse;
    private int colorMisleading;
    private int colorVerified;

    private float animatedScore = 0f;
    private ValueAnimator animator;

    public CredibilityGaugeView(Context context) {
        super(context);
        init(context);
    }

    public CredibilityGaugeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CredibilityGaugeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        colorFalse = ContextCompat.getColor(context, R.color.verdict_false);
        colorMisleading = ContextCompat.getColor(context, R.color.verdict_misleading);
        colorVerified = ContextCompat.getColor(context, R.color.verdict_verified);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline_variant));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(colorMisleading);

        scoreTextPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface));
        scoreTextPaint.setTextAlign(Paint.Align.CENTER);
        scoreTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        labelTextPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface_variant));
        labelTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setScoreAnimated(int targetScore) {
        int clamped = Math.max(0, Math.min(100, targetScore));
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, (float) clamped);
        animator.setDuration(950);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(a -> {
            animatedScore = (float) a.getAnimatedValue();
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

        float size = Math.min(w, h);
        float stroke = size * 0.10f;
        trackPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeWidth(stroke);

        float pad = stroke / 2f + size * 0.06f;
        float left = (w - size) / 2f + pad;
        float top = (h - size) / 2f + pad;
        arcBounds.set(left, top, left + size - pad * 2f, top + size - pad * 2f);

        // 240-degree background track starting at 150 degrees
        canvas.drawArc(arcBounds, 150f, 240f, false, trackPaint);

        int currentColor;
        if (animatedScore < 50f) {
            currentColor = (int) argbEvaluator.evaluate(animatedScore / 50f, colorFalse, colorMisleading);
        } else {
            currentColor = (int) argbEvaluator.evaluate((animatedScore - 50f) / 50f, colorMisleading, colorVerified);
        }
        arcPaint.setColor(currentColor);

        float sweep = 240f * (animatedScore / 100f);
        canvas.drawArc(arcBounds, 150f, sweep, false, arcPaint);

        scoreTextPaint.setTextSize(size * 0.24f);
        labelTextPaint.setTextSize(size * 0.085f);

        float cx = w / 2f;
        float cy = h / 2f + size * 0.05f;
        canvas.drawText(String.valueOf(Math.round(animatedScore)), cx, cy, scoreTextPaint);
        canvas.drawText("TRUST SCORE", cx, cy + size * 0.13f, labelTextPaint);
    }
}
