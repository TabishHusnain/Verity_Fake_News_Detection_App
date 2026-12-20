package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Animated editorial shield + optical magnifying lens + truth-pulse checkmark wave.
 */
public class VerityLogoView extends View {

    private final Paint shieldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path shieldPath = new Path();
    private final Path checkPath = new Path();
    private final Path drawShieldPath = new Path();
    private final Path drawCheckPath = new Path();
    private final PathMeasure shieldMeasure = new PathMeasure();
    private final PathMeasure checkMeasure = new PathMeasure();

    private float revealProgress = 1f;
    private float pulsePhase = 0f;
    private ValueAnimator revealAnimator;
    private ValueAnimator pulseAnimator;

    public VerityLogoView(Context context) {
        super(context);
        init(context);
    }

    public VerityLogoView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public VerityLogoView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        int primary = ContextCompat.getColor(context, R.color.verity_primary);
        int secondary = ContextCompat.getColor(context, R.color.verity_secondary);

        shieldPaint.setStyle(Paint.Style.STROKE);
        shieldPaint.setStrokeCap(Paint.Cap.ROUND);
        shieldPaint.setStrokeJoin(Paint.Join.ROUND);
        shieldPaint.setColor(primary);

        lensPaint.setStyle(Paint.Style.STROKE);
        lensPaint.setStrokeCap(Paint.Cap.ROUND);
        lensPaint.setColor(secondary);

        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);
        checkPaint.setColor(secondary);

        pulsePaint.setStyle(Paint.Style.STROKE);
        pulsePaint.setColor(primary);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float size = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;

        shieldPaint.setStrokeWidth(size * 0.06f);
        lensPaint.setStrokeWidth(size * 0.055f);
        checkPaint.setStrokeWidth(size * 0.06f);
        pulsePaint.setStrokeWidth(size * 0.025f);

        float top = cy - size * 0.34f;
        float bottom = cy + size * 0.36f;
        float halfW = size * 0.28f;

        shieldPath.reset();
        shieldPath.moveTo(cx, top);
        shieldPath.lineTo(cx + halfW, top + size * 0.11f);
        shieldPath.lineTo(cx + halfW, cy + size * 0.04f);
        shieldPath.quadTo(cx + halfW * 0.85f, cy + size * 0.24f, cx, bottom);
        shieldPath.quadTo(cx - halfW * 0.85f, cy + size * 0.24f, cx - halfW, cy + size * 0.04f);
        shieldPath.lineTo(cx - halfW, top + size * 0.11f);
        shieldPath.close();
        shieldMeasure.setPath(shieldPath, false);

        checkPath.reset();
        checkPath.moveTo(cx - size * 0.11f, cy - size * 0.01f);
        checkPath.lineTo(cx - size * 0.02f, cy + size * 0.09f);
        checkPath.lineTo(cx + size * 0.13f, cy - size * 0.08f);
        checkMeasure.setPath(checkPath, false);
    }

    public void playRevealAnimation() {
        if (revealAnimator != null) revealAnimator.cancel();
        revealAnimator = ValueAnimator.ofFloat(0f, 1f);
        revealAnimator.setDuration(1100);
        revealAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        revealAnimator.addUpdateListener(anim -> {
            revealProgress = (float) anim.getAnimatedValue();
            invalidate();
        });
        revealAnimator.start();

        if (pulseAnimator != null) pulseAnimator.cancel();
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(1800);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.addUpdateListener(anim -> {
            pulsePhase = (float) anim.getAnimatedValue();
            invalidate();
        });
        pulseAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (revealAnimator != null) revealAnimator.cancel();
        if (pulseAnimator != null) pulseAnimator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float size = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;

        // Ambient pulse ring
        if (pulsePhase > 0f) {
            float radius = size * (0.36f + pulsePhase * 0.12f);
            int alpha = Math.max(0, Math.round((1f - pulsePhase) * 90));
            pulsePaint.setAlpha(alpha);
            canvas.drawCircle(cx, cy, radius, pulsePaint);
        }

        // Shield stroke reveal
        float shieldEnd = Math.min(1f, revealProgress / 0.7f) * shieldMeasure.getLength();
        drawShieldPath.reset();
        shieldMeasure.getSegment(0f, shieldEnd, drawShieldPath, true);
        canvas.drawPath(drawShieldPath, shieldPaint);

        // Optical magnifying lens ring
        if (revealProgress > 0.35f) {
            float lensFactor = Math.min(1f, (revealProgress - 0.35f) / 0.35f);
            lensPaint.setAlpha(Math.round(lensFactor * 255));
            canvas.drawCircle(cx, cy - size * 0.01f, size * 0.16f * lensFactor, lensPaint);
        }

        // Truth-pulse checkmark
        if (revealProgress > 0.55f) {
            float checkFactor = (revealProgress - 0.55f) / 0.45f;
            drawCheckPath.reset();
            checkMeasure.getSegment(0f, checkFactor * checkMeasure.getLength(), drawCheckPath, true);
            canvas.drawPath(drawCheckPath, checkPaint);
        }
    }
}
