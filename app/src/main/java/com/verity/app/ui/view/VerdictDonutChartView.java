package com.verity.app.ui.view;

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
 * Sweep-animated donut chart for personal verification history breakdown.
 */
public class VerdictDonutChartView extends View {

    private final Paint segPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint countPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();

    private int verifiedCount = 0;
    private int misleadingCount = 0;
    private int falseCount = 0;
    private int otherCount = 0;
    private int selectedMode = -1; // -1=All, 0=Verified, 1=Misleading, 2=False
    private float sweepFactor = 1f;
    private ValueAnimator animator;

    private int cVerified;
    private int cMisleading;
    private int cFalse;
    private int cOther;

    public VerdictDonutChartView(Context context) {
        super(context);
        init(context);
        setOnClickListener(v -> {
            selectedMode = (selectedMode + 2) % 4 - 1; // cycles -1 -> 0 -> 1 -> 2 -> -1
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            v.animate().scaleX(1.05f).scaleY(1.05f).setDuration(110)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(110).start())
                    .start();
            invalidate();
        });
    }

    public VerdictDonutChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
        setOnClickListener(v -> {
            selectedMode = (selectedMode + 2) % 4 - 1; // cycles -1 -> 0 -> 1 -> 2 -> -1
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            v.animate().scaleX(1.05f).scaleY(1.05f).setDuration(110)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(110).start())
                    .start();
            invalidate();
        });
    }

    public VerdictDonutChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
        setOnClickListener(v -> {
            selectedMode = (selectedMode + 2) % 4 - 1; // cycles -1 -> 0 -> 1 -> 2 -> -1
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            v.animate().scaleX(1.05f).scaleY(1.05f).setDuration(110)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(110).start())
                    .start();
            invalidate();
        });
    }

    private void init(Context context) {
        cVerified = ContextCompat.getColor(context, R.color.verdict_verified);
        cMisleading = ContextCompat.getColor(context, R.color.verdict_misleading);
        cFalse = ContextCompat.getColor(context, R.color.verdict_false);
        cOther = ContextCompat.getColor(context, R.color.verdict_insufficient);

        segPaint.setStyle(Paint.Style.STROKE);
        segPaint.setStrokeCap(Paint.Cap.BUTT);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline_variant));

        countPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface));
        countPaint.setTextAlign(Paint.Align.CENTER);
        countPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        subPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface_variant));
        subPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setCounts(int verified, int misleading, int fabricated, int other) {
        this.verifiedCount = Math.max(0, verified);
        this.misleadingCount = Math.max(0, misleading);
        this.falseCount = Math.max(0, fabricated);
        this.otherCount = Math.max(0, other);

        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(850);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(a -> {
            sweepFactor = (float) a.getAnimatedValue();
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
        float stroke = size * 0.16f;
        segPaint.setStrokeWidth(stroke);
        trackPaint.setStrokeWidth(stroke);

        float pad = stroke / 2f + size * 0.06f;
        float left = (w - size) / 2f + pad;
        float top = (h - size) / 2f + pad;
        bounds.set(left, top, left + size - pad * 2f, top + size - pad * 2f);

        int total = verifiedCount + misleadingCount + falseCount + otherCount;
        canvas.drawArc(bounds, 0f, 360f, false, trackPaint);

        if (total > 0) {
            float startAngle = -90f;
            int[] counts = new int[]{verifiedCount, misleadingCount, falseCount, otherCount};
            int[] colors = new int[]{cVerified, cMisleading, cFalse, cOther};
            for (int i = 0; i < counts.length; i++) {
                if (counts[i] == 0) continue;
                float fullSweep = 360f * counts[i] / (float) total;
                float drawSweep = fullSweep * sweepFactor;
                segPaint.setColor(colors[i]);
                canvas.drawArc(bounds, startAngle, drawSweep, false, segPaint);
                startAngle += drawSweep;
            }
        }

        countPaint.setTextSize(size * 0.22f);
        subPaint.setTextSize(size * 0.095f);
        int displayNum = total;
        String displayLabel = "CLAIMS";
        if (selectedMode == 0) {
            displayNum = verifiedCount;
            displayLabel = "VERIFIED";
        } else if (selectedMode == 1) {
            displayNum = misleadingCount;
            displayLabel = "MISLEAD";
        } else if (selectedMode == 2) {
            displayNum = falseCount;
            displayLabel = "FALSE";
        }
        canvas.drawText(String.valueOf(displayNum), w / 2f, h / 2f + size * 0.04f, countPaint);
        canvas.drawText(displayLabel, w / 2f, h / 2f + size * 0.16f, subPaint);
    }
}
