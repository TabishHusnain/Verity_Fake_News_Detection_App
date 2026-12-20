package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Animated diagonal light-sweep gradient over structured placeholder cards.
 */
public class ShimmerSkeletonView extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();
    private final RectF rect = new RectF();

    private LinearGradient gradient;
    private ValueAnimator animator;
    private float translateX = 0f;

    public ShimmerSkeletonView(Context context) {
        super(context);
        init(context);
    }

    public ShimmerSkeletonView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ShimmerSkeletonView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        int base = ContextCompat.getColor(context, R.color.verity_shimmer_base);
        int highlight = ContextCompat.getColor(context, R.color.verity_shimmer_highlight);
        cardPaint.setColor(base);
        gradient = new LinearGradient(
                0f, 0f, 320f, 120f,
                new int[]{base, highlight, base},
                new float[]{0.2f, 0.5f, 0.8f},
                Shader.TileMode.CLAMP
        );
        sweepPaint.setShader(gradient);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startShimmer();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    private void startShimmer() {
        if (animator != null && animator.isRunning()) return;
        animator = ValueAnimator.ofFloat(-0.4f, 1.4f);
        animator.setDuration(1300);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            translateX = (float) a.getAnimatedValue();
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

        shaderMatrix.setTranslate(w * translateX, 0f);
        gradient.setLocalMatrix(shaderMatrix);

        float dp = getResources().getDisplayMetrics().density;
        float pad = 8f * dp;
        float r = 12f * dp;

        // Top badge skeleton
        rect.set(pad, pad, w * 0.45f, pad + 20f * dp);
        canvas.drawRoundRect(rect, r, r, sweepPaint);

        // Main card line 1
        rect.set(pad, pad + 32f * dp, w - pad, pad + 54f * dp);
        canvas.drawRoundRect(rect, r, r, sweepPaint);

        // Main card line 2
        rect.set(pad, pad + 64f * dp, w * 0.82f, pad + 86f * dp);
        canvas.drawRoundRect(rect, r, r, sweepPaint);

        // Two Pro / Con agent placeholder blocks
        float blockTop = pad + 102f * dp;
        float blockBottom = Math.min(h - pad, blockTop + 66f * dp);
        if (blockBottom > blockTop) {
            rect.set(pad, blockTop, w * 0.48f, blockBottom);
            canvas.drawRoundRect(rect, r, r, sweepPaint);

            rect.set(w * 0.52f, blockTop, w - pad, blockBottom);
            canvas.drawRoundRect(rect, r, r, sweepPaint);
        }
    }
}
