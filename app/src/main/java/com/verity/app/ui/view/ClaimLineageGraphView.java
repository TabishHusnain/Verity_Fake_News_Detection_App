package com.verity.app.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.verity.app.R;

/**
 * Animated radial Claim Lineage & Virality Graph showing how a claim connects
 * to GDELT article bursts, unique domains, Hacker News threads, and chain-forward risk.
 */
public class ClaimLineageGraphView extends View {

    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int gdeltCount = 0;
    private int uniqueDomains = 0;
    private int hnHits = 0;
    private int chainMatches = 0;
    private float reveal = 1f;
    private ValueAnimator animator;

    public ClaimLineageGraphView(Context context) {
        super(context);
        init(context);
    }

    public ClaimLineageGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ClaimLineageGraphView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        edgePaint.setColor(ContextCompat.getColor(context, R.color.verity_outline));
        edgePaint.setStrokeCap(Paint.Cap.ROUND);

        centerPaint.setColor(ContextCompat.getColor(context, R.color.verity_primary));
        nodePaint.setColor(ContextCompat.getColor(context, R.color.verity_secondary));

        labelPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_surface));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        centerTextPaint.setColor(ContextCompat.getColor(context, R.color.verity_on_primary));
        centerTextPaint.setTextAlign(Paint.Align.CENTER);
        centerTextPaint.setFakeBoldText(true);
    }

    public void setMetrics(int gdeltArticles, int domains, int hnThreads, int chainSignals) {
        this.gdeltCount = gdeltArticles;
        this.uniqueDomains = domains;
        this.hnHits = hnThreads;
        this.chainMatches = chainSignals;

        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(750);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(a -> {
            reveal = (float) a.getAnimatedValue();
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
        float rx = w * 0.32f * reveal;
        float ry = h * 0.30f * reveal;

        edgePaint.setStrokeWidth(2f * dp);
        labelPaint.setTextSize(11f * dp);
        centerTextPaint.setTextSize(11f * dp);

        String[] labels = new String[]{
                "GDELT: " + gdeltCount,
                "Domains: " + uniqueDomains,
                "HN Threads: " + hnHits,
                "Chain Flags: " + chainMatches
        };
        double[] angles = new double[]{-Math.PI * 0.75, -Math.PI * 0.25, Math.PI * 0.25, Math.PI * 0.75};

        for (int i = 0; i < 4; i++) {
            float nx = (float) (cx + rx * Math.cos(angles[i]));
            float ny = (float) (cy + ry * Math.sin(angles[i]));
            canvas.drawLine(cx, cy, nx, ny, edgePaint);

            nodePaint.setColor(ContextCompat.getColor(getContext(),
                    (i == 3 && chainMatches > 0) ? R.color.verdict_false : R.color.verity_secondary));
            canvas.drawCircle(nx, ny, 14f * dp * reveal, nodePaint);
            float labelY = ny + (angles[i] < 0 ? -18f * dp : 26f * dp);
            canvas.drawText(labels[i], nx, labelY, labelPaint);
        }

        canvas.drawCircle(cx, cy, 22f * dp, centerPaint);
        canvas.drawText("CLAIM", cx, cy + 4f * dp, centerTextPaint);
    }
}
