package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Animated rising bar columns displaying 7-day verification activity.
 */
public class WeeklyStreakBarView extends View {

    private static final String[] DAYS = new String[]{"M", "T", "W", "T", "F", "S", "S"};
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int[] dailyCounts = new int[]{1, 2, 1, 3, 2, 4, 2};
    private int selectedBar = -1;
    private float riseFactor = 1f;
    private ValueAnimator animator;

    public WeeklyStreakBarView(Context context) {
        super(context);
        init(context);
    }

    public WeeklyStreakBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public WeeklyStreakBarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        barPaint.setColor(ContextCompat.getColor(context, R.color.verity_primary));
        trackPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline_variant));
        textPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface_variant));
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setDailyCounts(int[] counts) {
        if (counts != null && counts.length == 7) {
            this.dailyCounts = counts;
        }
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(800);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(a -> {
            riseFactor = (float) a.getAnimatedValue();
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
    public boolean onTouchEvent(android.view.MotionEvent event) {
        if (event.getAction() == android.view.MotionEvent.ACTION_DOWN && getWidth() > 0) {
            int idx = Math.max(0, Math.min(6, (int) (event.getX() / (getWidth() / 7f))));
            selectedBar = (selectedBar == idx) ? -1 : idx;
            performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float dp = getResources().getDisplayMetrics().density;
        textPaint.setTextSize(11f * dp);
        float labelHeight = 18f * dp;
        float maxBarH = h - labelHeight - 8f * dp;

        int maxVal = 1;
        for (int c : dailyCounts) {
            if (c > maxVal) maxVal = c;
        }

        float slotW = w / 7f;
        float barW = Math.min(20f * dp, slotW * 0.45f);
        float bottom = h - labelHeight;

        for (int i = 0; i < 7; i++) {
            float left = i * slotW + (slotW - barW) / 2f;
            rect.set(left, 4f * dp, left + barW, bottom);
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, trackPaint);

            float ratio = dailyCounts[i] / (float) maxVal;
            float barH = Math.max(barW * 0.6f, maxBarH * ratio * riseFactor);
            rect.set(left, bottom - barH, left + barW, bottom);
            barPaint.setColor(ContextCompat.getColor(getContext(),
                    i == selectedBar ? R.color.verity_secondary : R.color.verity_primary));
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, barPaint);

            if (i == selectedBar) {
                canvas.drawText(String.valueOf(dailyCounts[i]), i * slotW + slotW / 2f,
                        Math.max(12f * dp, bottom - barH - 4f * dp), textPaint);
            }
            canvas.drawText(DAYS[i], i * slotW + slotW / 2f, h - 2f * dp, textPaint);
        }
    }
}
