package com.verity.app.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.verity.app.domain.model.VerificationResult;
import com.verity.app.domain.model.VerdictType;
import java.io.File;
import java.io.FileOutputStream;

public final class FactCardShareHelper {

    private FactCardShareHelper() {}

    public static void shareFactCard(Context context, VerificationResult result) {
        try {
            Bitmap bmp = renderCardBitmap(context, result);
            File dir = new File(context.getCacheDir(), "shared_cards");
            if (!dir.exists()) dir.mkdirs();
            File outFile = new File(dir, "verity_fact_card_" + System.currentTimeMillis() + ".png");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
            }

            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", outFile);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_TEXT,
                    "Verity Fact-Check (" + result.getScore() + "/100 - " + result.getVerdict().getDisplayLabel()
                            + "): " + result.getSummary());
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(share, "Share Verity Fact-Check Card"));
        } catch (Exception e) {
            Intent textShare = new Intent(Intent.ACTION_SEND);
            textShare.setType("text/plain");
            textShare.putExtra(Intent.EXTRA_TEXT,
                    "Verity Verdict: " + result.getVerdict().getDisplayLabel()
                            + " (" + result.getScore() + "/100)\nClaim: " + result.getClaimText()
                            + "\n\nSummary: " + result.getSummary());
            context.startActivity(Intent.createChooser(textShare, "Share Verdict"));
        }
    }

    private static Bitmap renderCardBitmap(Context context, VerificationResult result) {
        int width = 1080;
        int height = 1350;
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        // Background
        canvas.drawColor(Color.parseColor("#F8FAFC"));

        Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardPaint.setColor(Color.WHITE);
        RectF cardRect = new RectF(48, 48, width - 48, height - 48);
        canvas.drawRoundRect(cardRect, 36, 36, cardPaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3);
        borderPaint.setColor(Color.parseColor("#E2E8F0"));
        canvas.drawRoundRect(cardRect, 36, 36, borderPaint);

        // Header bar
        Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setColor(Color.parseColor("#1E3A8A"));
        canvas.drawRoundRect(new RectF(80, 90, 260, 150), 30, 30, headerPaint);

        TextPaint brandPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        brandPaint.setColor(Color.WHITE);
        brandPaint.setTextSize(34);
        brandPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        canvas.drawText("VERITY", 108, 132, brandPaint);

        TextPaint subBrand = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        subBrand.setColor(Color.parseColor("#475569"));
        subBrand.setTextSize(28);
        canvas.drawText("Verify Before You Amplify", 290, 130, subBrand);

        // Verdict stamp pill
        VerdictType verdict = result.getVerdict() != null ? result.getVerdict() : VerdictType.INSUFFICIENT_EVIDENCE;
        int verdictColor = ContextCompat.getColor(context, verdict.getColorRes());
        Paint stampPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        stampPaint.setColor(verdictColor);
        canvas.drawRoundRect(new RectF(80, 200, width - 80, 340), 28, 28, stampPaint);

        TextPaint verdictText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        verdictText.setColor(Color.WHITE);
        verdictText.setTextSize(46);
        verdictText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(verdict.getDisplayLabel().toUpperCase(), 116, 268, verdictText);

        TextPaint scoreText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        scoreText.setColor(Color.WHITE);
        scoreText.setTextSize(30);
        canvas.drawText("Credibility Score: " + result.getScore() + "/100  |  Confidence: "
                + result.getEvidenceConfidence() + "%", 116, 314, scoreText);

        // Claim section
        TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#1E3A8A"));
        labelPaint.setTextSize(28);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("ANALYZED CLAIM (" + result.getLensUsed().getDisplayName() + ")", 80, 415, labelPaint);

        TextPaint bodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#0F172A"));
        bodyPaint.setTextSize(34);
        String claim = result.getClaimText() != null ? result.getClaimText() : "";
        if (claim.length() > 260) claim = claim.substring(0, 257) + "...";

        canvas.save();
        canvas.translate(80, 440);
        StaticLayout claimLayout = StaticLayout.Builder.obtain(claim, 0, claim.length(), bodyPaint, width - 160)
                .setLineSpacing(6f, 1.15f)
                .build();
        claimLayout.draw(canvas);
        canvas.restore();

        // Summary section
        int summaryTop = 440 + claimLayout.getHeight() + 64;
        canvas.drawText("ADVERSARIAL JUDGE SUMMARY", 80, summaryTop, labelPaint);

        TextPaint summaryPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        summaryPaint.setColor(Color.parseColor("#334155"));
        summaryPaint.setTextSize(31);
        String summary = result.getSummary() != null ? result.getSummary() : "";
        if (summary.length() > 420) summary = summary.substring(0, 417) + "...";

        canvas.save();
        canvas.translate(80, summaryTop + 28);
        StaticLayout summaryLayout = StaticLayout.Builder.obtain(summary, 0, summary.length(), summaryPaint, width - 160)
                .setLineSpacing(6f, 1.2f)
                .build();
        summaryLayout.draw(canvas);
        canvas.restore();

        // Footer
        TextPaint footerPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        footerPaint.setColor(Color.parseColor("#64748B"));
        footerPaint.setTextSize(25);
        canvas.drawText("Engine: " + result.getEngineLabel(), 80, height - 96, footerPaint);

        return bmp;
    }
}
