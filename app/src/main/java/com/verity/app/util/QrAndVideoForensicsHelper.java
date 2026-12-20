package com.verity.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public final class QrAndVideoForensicsHelper {

    private QrAndVideoForensicsHelper() {}

    public static String extractQrPayloadSync(InputImage image) {
        try {
            BarcodeScanner scanner = BarcodeScanning.getClient();
            List<Barcode> codes = Tasks.await(scanner.process(image), 8, TimeUnit.SECONDS);
            scanner.close();
            if (codes != null && !codes.isEmpty()) {
                for (Barcode bc : codes) {
                    if (bc.getRawValue() != null && !bc.getRawValue().trim().isEmpty()) {
                        return bc.getRawValue().trim();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    public static ImageForensicsReport inspectVideoSync(Context context, Uri videoUri) {
        ImageForensicsReport report = new ImageForensicsReport();
        if (videoUri == null) return report;

        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        Set<String> allLabels = new LinkedHashSet<>();
        StringBuilder combinedOcr = new StringBuilder();
        List<String> findings = new ArrayList<>();

        try {
            retriever.setDataSource(context, videoUri);
            String durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long durationMs = durStr != null ? Long.parseLong(durStr) : 3000L;
            long[] sampleUs = new long[]{
                    Math.max(0L, (durationMs * 1000L) / 10L),
                    Math.max(0L, (durationMs * 1000L) / 2L),
                    Math.max(0L, (durationMs * 1000L) * 85L / 100L)
            };

            TextRecognizer ocr = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            ImageLabeler labeler = ImageLabeling.getClient(
                    new ImageLabelerOptions.Builder().setConfidenceThreshold(0.6f).build()
            );

            for (int i = 0; i < sampleUs.length; i++) {
                Bitmap frame = retriever.getFrameAtTime(sampleUs[i], MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                if (frame == null) continue;
                if (i == 1 || report.getOriginalPreviewBitmap() == null) {
                    report.setOriginalPreviewBitmap(frame);
                }
                InputImage input = InputImage.fromBitmap(frame, 0);
                Text txt = Tasks.await(ocr.process(input), 8, TimeUnit.SECONDS);
                if (txt != null && txt.getText() != null && !txt.getText().trim().isEmpty()) {
                    if (combinedOcr.length() > 0) combinedOcr.append("\n");
                    combinedOcr.append(txt.getText().trim());
                }
                List<ImageLabel> labels = Tasks.await(labeler.process(input), 8, TimeUnit.SECONDS);
                if (labels != null) {
                    for (int j = 0; j < Math.min(3, labels.size()); j++) {
                        allLabels.add(labels.get(j).getText());
                    }
                }
            }
            ocr.close();
            labeler.close();

            findings.add("Sampled 3 keyframes across " + (durationMs / 1000.0f) + "s video clip.");
            if (!allLabels.isEmpty()) {
                findings.add("Detected visual scenes: " + String.join(", ", allLabels));
            }
            if (combinedOcr.length() > 0) {
                findings.add("Extracted embedded caption/text overlays across frames.");
            }
        } catch (Exception e) {
            findings.add("Video keyframe extraction failed: " + e.getMessage());
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }

        report.setExtractedText(combinedOcr.toString().trim());
        report.setImageLabels(new ArrayList<>(allLabels));
        report.setExifFindings(findings);
        report.setForensicSummary("Video Keyframe Forensics complete. " + String.join(" ", findings));
        return report;
    }
}
