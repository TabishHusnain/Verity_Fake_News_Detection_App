package com.verity.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import androidx.exifinterface.media.ExifInterface;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.verity.app.domain.model.ImageForensicsReport;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class ImageForensicsAnalyzer {

    private static final String[] AI_SIGNATURES = new String[]{
            "midjourney", "dall-e", "dalle", "stable diffusion", "adobe firefly",
            "generative", "comfyui", "automatic1111", "imagen", "bing image creator"
    };

    private ImageForensicsAnalyzer() {}

    public static ImageForensicsReport inspectImageSync(Context context, Uri imageUri) {
        ImageForensicsReport report = new ImageForensicsReport();
        if (imageUri == null) return report;

        // 1. ExifInterface Metadata Forensics
        List<String> exifNotes = new ArrayList<>();
        try (InputStream is = context.getContentResolver().openInputStream(imageUri)) {
            if (is != null) {
                ExifInterface exif = new ExifInterface(is);
                String software = safeAttr(exif.getAttribute(ExifInterface.TAG_SOFTWARE));
                String userComment = safeAttr(exif.getAttribute(ExifInterface.TAG_USER_COMMENT));
                String dateTime = safeAttr(exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL));
                String make = safeAttr(exif.getAttribute(ExifInterface.TAG_MAKE));
                String model = safeAttr(exif.getAttribute(ExifInterface.TAG_MODEL));

                String combinedMeta = (software + " " + userComment).toLowerCase(Locale.US);
                for (String sig : AI_SIGNATURES) {
                    if (combinedMeta.contains(sig)) {
                        report.setAiSignatureDetected(true);
                        report.setAiGeneratorHint(sig.toUpperCase(Locale.US));
                        exifNotes.add("AI generator metadata signature detected: " + sig);
                    }
                }
                if (!software.isEmpty()) exifNotes.add("Software tag: " + software);
                if (!make.isEmpty() || !model.isEmpty()) {
                    exifNotes.add("Camera hardware: " + (make + " " + model).trim());
                } else {
                    exifNotes.add("Camera Make/Model EXIF missing (common in screenshots, re-encoded memes, or AI exports).");
                }
                if (!dateTime.isEmpty()) {
                    exifNotes.add("Original capture timestamp: " + dateTime);
                } else {
                    exifNotes.add("Original capture timestamp stripped or absent.");
                }
            }
        } catch (Exception e) {
            exifNotes.add("EXIF unavailable for this image format.");
        }

        // 2. On-Device Error Level Analysis (ELA) Tampering Heatmap
        generateElaHeatmap(context, imageUri, report, exifNotes);
        report.setExifFindings(exifNotes);

        // 3. ML Kit Text Recognition (16.0.1) & Image Labeling (17.0.9)
        try {
            InputImage inputImage = InputImage.fromFilePath(context, imageUri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            Text visionText = Tasks.await(recognizer.process(inputImage), 12, TimeUnit.SECONDS);
            String extracted = visionText != null && visionText.getText() != null ? visionText.getText().trim() : "";
            recognizer.close();

            String qrPayload = QrAndVideoForensicsHelper.extractQrPayloadSync(inputImage);
            if (!qrPayload.isEmpty()) {
                exifNotes.add("QR / Barcode detected: " + qrPayload);
                extracted = qrPayload + (extracted.isEmpty() ? "" : "\n" + extracted);
            }
            report.setExtractedText(extracted);

            ImageLabeler labeler = ImageLabeling.getClient(
                    new ImageLabelerOptions.Builder().setConfidenceThreshold(0.6f).build()
            );
            List<ImageLabel> labels = Tasks.await(labeler.process(inputImage), 12, TimeUnit.SECONDS);
            List<String> labelNames = new ArrayList<>();
            if (labels != null) {
                for (int i = 0; i < Math.min(5, labels.size()); i++) {
                    ImageLabel lbl = labels.get(i);
                    labelNames.add(lbl.getText() + " (" + Math.round(lbl.getConfidence() * 100) + "%)");
                }
            }
            report.setImageLabels(labelNames);
            labeler.close();

            String lowerText = extracted.toLowerCase(Locale.US);
            String joinedLabels = String.join(" ", labelNames).toLowerCase(Locale.US);
            if (!lowerText.isEmpty() && !joinedLabels.isEmpty()) {
                boolean textMentionsDisasterOrWar = lowerText.contains("war") || lowerText.contains("explosion")
                        || lowerText.contains("earthquake") || lowerText.contains("hospital")
                        || lowerText.contains("breaking");
                boolean benignScene = joinedLabels.contains("sky") || joinedLabels.contains("food")
                        || joinedLabels.contains("selfie") || joinedLabels.contains("cartoon")
                        || joinedLabels.contains("screenshot");
                if (textMentionsDisasterOrWar && benignScene) {
                    report.setMismatchWarning(true);
                }
            }
        } catch (Exception ignored) {
        }

        StringBuilder summary = new StringBuilder();
        if (report.isAiSignatureDetected()) {
            summary.append("AI generation signature found (").append(report.getAiGeneratorHint()).append("). ");
        }
        if (report.isMismatchWarning()) {
            summary.append("Potential Cheapfake: overlay caption urgency contrasts with visual scene labels. ");
        }
        if (report.getElaAnomalyScore() > 0f) {
            summary.append(String.format(Locale.US, "ELA Compression Variance: %.1f%%. ", report.getElaAnomalyScore()));
        }
        if (!report.getImageLabels().isEmpty()) {
            summary.append("Scene labels: ").append(String.join(", ", report.getImageLabels())).append(". ");
        }
        if (!report.getExtractedText().isEmpty()) {
            summary.append("OCR extracted ").append(report.getExtractedText().length()).append(" chars.");
        } else {
            summary.append("No embedded text detected by OCR.");
        }
        report.setForensicSummary(summary.toString().trim());
        return report;
    }

    private static void generateElaHeatmap(Context context, Uri uri, ImageForensicsReport report, List<String> exifNotes) {
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) return;
            Bitmap decoded = BitmapFactory.decodeStream(is);
            if (decoded == null) return;

            int maxDim = 340;
            float scale = Math.min(1f, maxDim / (float) Math.max(decoded.getWidth(), decoded.getHeight()));
            int w = Math.max(1, Math.round(decoded.getWidth() * scale));
            int h = Math.max(1, Math.round(decoded.getHeight() * scale));
            Bitmap orig = Bitmap.createScaledBitmap(decoded, w, h, true);
            if (orig != decoded) decoded.recycle();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            orig.compress(Bitmap.CompressFormat.JPEG, 90, baos);
            byte[] jpegBytes = baos.toByteArray();
            Bitmap recompressed = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);
            if (recompressed == null) {
                report.setOriginalPreviewBitmap(orig);
                return;
            }

            int[] p1 = new int[w * h];
            int[] p2 = new int[w * h];
            int[] heat = new int[w * h];
            orig.getPixels(p1, 0, w, 0, 0, w, h);
            recompressed.getPixels(p2, 0, w, 0, 0, w, h);
            recompressed.recycle();

            long highDiffPixels = 0;
            for (int i = 0; i < p1.length; i++) {
                int c1 = p1[i];
                int c2 = p2[i];
                int dr = Math.abs(Color.red(c1) - Color.red(c2));
                int dg = Math.abs(Color.green(c1) - Color.green(c2));
                int db = Math.abs(Color.blue(c1) - Color.blue(c2));
                int avg = (dr + dg + db) / 3;
                if (avg > 12) highDiffPixels++;
                int amp = Math.min(255, avg * 14);
                heat[i] = mapHeatColor(amp);
            }

            Bitmap heatmap = Bitmap.createBitmap(heat, w, h, Bitmap.Config.ARGB_8888);
            float variancePct = Math.min(100f, (highDiffPixels * 100f) / p1.length);
            report.setElaAnomalyScore(variancePct);
            report.setOriginalPreviewBitmap(orig);
            report.setElaHeatmapBitmap(heatmap);
            exifNotes.add(String.format(Locale.US,
                    "ELA Forensics: %.1f%% high-error-level pixels (bright crimson regions highlight potential splicing/text overlays).",
                    variancePct));
        } catch (Exception ignored) {
        }
    }

    private static int mapHeatColor(int intensity) {
        if (intensity < 60) {
            return Color.rgb(15, 23, 60 + intensity * 2);
        } else if (intensity < 150) {
            float t = (intensity - 60) / 90f;
            return Color.rgb(Math.round(30 + 215 * t), Math.round(130 + 60 * t), Math.round(180 * (1f - t)));
        } else {
            float t = (intensity - 150) / 105f;
            return Color.rgb(245, Math.round(180 * (1f - t)), 40);
        }
    }

    private static String safeAttr(String val) {
        return val != null ? val.trim() : "";
    }
}
