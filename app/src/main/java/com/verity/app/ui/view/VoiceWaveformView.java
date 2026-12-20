package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * 18-bar audio equalizer reacting dynamically to SpeechRecognizer.onRmsChanged()
 * and settling into a calm idle wave when paused.
 */
public class VoiceWaveformView extends View {

    private static final int BAR_COUNT = 18;
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final float[] barHeights = new float[BAR_COUNT];

    private float targetAmplitude = 0.08f;
    private float phase = 0f;
    private boolean active = false;
    private ValueAnimator waveAnimator;

    public VoiceWaveformView(Context context) {
        super(context);
        init(context);
    }

    public VoiceWaveformView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public VoiceWaveformView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        barPaint.setColor(ContextCompat.getColor(context, R.color.verity_secondary));
        for (int i = 0; i < BAR_COUNT; i++) {
            barHeights[i] = 0.15f;
        }
        startWaveLoop();
    }

    private void startWaveLoop() {
        waveAnimator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        waveAnimator.setDuration(1400);
        waveAnimator.setRepeatCount(ValueAnimator.INFINITE);
        waveAnimator.setInterpolator(new LinearInterpolator());
        waveAnimator.addUpdateListener(anim -> {
            phase = (float) anim.getAnimatedValue();
            if (!active) {
                targetAmplitude += (0.10f - targetAmplitude) * 0.1f;
            }
            for (int i = 0; i < BAR_COUNT; i++) {
                double wave = 0.5 + 0.5 * Math.sin(phase + i * 0.55);
                float desired = active
                        ? (float) (0.20 + targetAmplitude * 0.80 * wave)
                        : (float) (0.10 + 0.12 * wave);
                barHeights[i] += (desired - barHeights[i]) * 0.3f;
            }
            invalidate();
        });
        waveAnimator.start();
    }

    public void setListeningActive(boolean listening) {
        this.active = listening;
        if (!listening) {
            this.targetAmplitude = 0.10f;
        }
    }

    public void onRmsChanged(float rmsDb) {
        // SpeechRecognizer rmsDb typically ranges ~ -2 to 10+
        float normalized = Math.max(0.10f, Math.min(1.0f, (rmsDb + 2f) / 12f));
        this.targetAmplitude = normalized;
        this.active = true;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (waveAnimator != null) waveAnimator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float slotW = w / (float) BAR_COUNT;
        float barW = slotW * 0.52f;
        float maxBarH = h * 0.82f;
        float cy = h / 2f;

        for (int i = 0; i < BAR_COUNT; i++) {
            float barH = Math.max(barW, maxBarH * barHeights[i]);
            float left = i * slotW + (slotW - barW) / 2f;
            barRect.set(left, cy - barH / 2f, left + barW, cy + barH / 2f);
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
        }
    }
}
