package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.annotation.Nullable;
import java.util.Random;

/**
 * Classy celebratory or alert particle burst overlay triggered on verdict reveal.
 */
public class TruthParticleOverlayView extends View {

    private static class Particle {
        float vx, vy, radius, alpha;
        int color;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Particle[] particles = new Particle[26];
    private final Random random = new Random();
    private float progress = 1f;
    private boolean active = false;
    private ValueAnimator animator;

    public TruthParticleOverlayView(Context context) {
        super(context);
    }

    public TruthParticleOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public TruthParticleOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void burst(int baseColor) {
        for (int i = 0; i < particles.length; i++) {
            Particle p = new Particle();
            double angle = random.nextDouble() * Math.PI * 2.0;
            float speed = 0.25f + random.nextFloat() * 0.75f;
            p.vx = (float) (Math.cos(angle) * speed);
            p.vy = (float) (Math.sin(angle) * speed);
            p.radius = 2.5f + random.nextFloat() * 4.5f;
            p.alpha = 0.7f + random.nextFloat() * 0.3f;
            p.color = baseColor;
            particles[i] = p;
        }
        active = true;
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(950);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            if (progress >= 0.99f) active = false;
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
        if (!active) return;
        float cx = getWidth() / 2f;
        float cy = getHeight() * 0.35f;
        float maxDist = Math.min(getWidth(), getHeight()) * 0.45f;
        float dp = getResources().getDisplayMetrics().density;

        for (Particle p : particles) {
            if (p == null) continue;
            float x = cx + p.vx * maxDist * progress;
            float y = cy + p.vy * maxDist * progress;
            paint.setColor(p.color);
            paint.setAlpha(Math.max(0, Math.round((1f - progress) * p.alpha * 255)));
            canvas.drawCircle(x, y, p.radius * dp, paint);
        }
    }
}
