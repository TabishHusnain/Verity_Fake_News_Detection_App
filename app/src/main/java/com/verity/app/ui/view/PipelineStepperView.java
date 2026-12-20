package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Live 4-stage animated Agent Pipeline Stepper:
 * 1. Evidence -> 2. Pro Agent -> 3. Con Agent -> 4. Judge
 */
public class PipelineStepperView extends View {

    private static final String[] STAGES = new String[]{"Sources", "For Claim", "Against", "Verdict"};

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float phase = 0f;
    private ValueAnimator animator;

    public PipelineStepperView(Context context) {
        super(context);
        init(context);
    }

    public PipelineStepperView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public PipelineStepperView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        trackPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline_variant));
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        activePaint.setColor(ContextCompat.getColor(context, R.color.verity_primary));
        activePaint.setStrokeCap(Paint.Cap.ROUND);

        pulsePaint.setColor(ContextCompat.getColor(context, R.color.verity_secondary));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface_variant));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startLoop();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    private void startLoop() {
        if (animator != null && animator.isRunning()) return;
        animator = ValueAnimator.ofFloat(0f, 4f);
        animator.setDuration(2600);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float dp = getResources().getDisplayMetrics().density;
        float padX = 32f * dp;
        float cy = h * 0.40f;
        float usableW = Math.max(1f, w - padX * 2f);
        float stepW = usableW / 3f;

        trackPaint.setStrokeWidth(3f * dp);
        activePaint.setStrokeWidth(3.5f * dp);
        labelPaint.setTextSize(10.5f * dp);

        // Background track
        canvas.drawLine(padX, cy, padX + usableW, cy, trackPaint);

        // Active animated beam
        float beamEnd = padX + Math.min(1f, phase / 3.4f) * usableW;
        canvas.drawLine(padX, cy, beamEnd, cy, activePaint);

        int currentStage = Math.min(3, (int) phase);
        float subPhase = phase - (int) phase;

        for (int i = 0; i < 4; i++) {
            float nx = padX + i * stepW;
            if (i == currentStage) {
                pulsePaint.setAlpha(Math.round((1f - subPhase) * 140));
                canvas.drawCircle(nx, cy, (8f + 9f * subPhase) * dp, pulsePaint);
            }
            Paint nodeP = (i <= currentStage) ? activePaint : trackPaint;
            canvas.drawCircle(nx, cy, 7f * dp, nodeP);
            canvas.drawText(STAGES[i], nx, cy + 22f * dp, labelPaint);
        }
    }
}
