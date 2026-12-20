package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Smoothly depleting 60s countdown ring with OvershootInterpolator scale-pulse on combo streaks.
 */
public class PreBunkTimerRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();

    private float progress = 1f;
    private int secondsRemaining = 60;
    private int normalColor;
    private int urgentColor;

    public PreBunkTimerRingView(Context context) {
        super(context);
        init(context);
    }

    public PreBunkTimerRingView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public PreBunkTimerRingView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        normalColor = ContextCompat.getColor(context, R.color.verity_secondary);
        urgentColor = ContextCompat.getColor(context, R.color.verdict_false);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.verity_outline_variant));

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeCap(Paint.Cap.ROUND);
        ringPaint.setColor(normalColor);

        textPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
    }

    public void updateTimer(int seconds, float fraction) {
        this.secondsRemaining = Math.max(0, seconds);
        this.progress = Math.max(0f, Math.min(1f, fraction));
        invalidate();
    }

    public void triggerComboPulse() {
        animate().cancel();
        setScaleX(0.88f);
        setScaleY(0.88f);
        animate()
                .scaleX(1.08f)
                .scaleY(1.08f)
                .setDuration(220)
                .setInterpolator(new OvershootInterpolator(2.2f))
                .withEndAction(() -> animate().scaleX(1f).scaleY(1f).setDuration(150).start())
                .start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float size = Math.min(w, h);
        float stroke = size * 0.11f;
        trackPaint.setStrokeWidth(stroke);
        ringPaint.setStrokeWidth(stroke);

        float pad = stroke / 2f + size * 0.05f;
        float left = (w - size) / 2f + pad;
        float top = (h - size) / 2f + pad;
        bounds.set(left, top, left + size - pad * 2f, top + size - pad * 2f);

        canvas.drawArc(bounds, 0f, 360f, false, trackPaint);
        ringPaint.setColor(secondsRemaining <= 10 ? urgentColor : normalColor);
        canvas.drawArc(bounds, -90f, 360f * progress, false, ringPaint);

        textPaint.setTextSize(size * 0.28f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = h / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(secondsRemaining + "s", w / 2f, baseline, textPaint);
    }
}
