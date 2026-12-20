package com.verity.app.domain.model;

import android.graphics.Bitmap;
import java.util.ArrayList;
import java.util.List;

public class ImageForensicsReport {
    private String extractedText = "";
    private List<String> exifFindings = new ArrayList<>();
    private boolean aiSignatureDetected = false;
    private String aiGeneratorHint = "";
    private List<String> imageLabels = new ArrayList<>();
    private boolean mismatchWarning = false;
    private String forensicSummary = "";
    private float elaAnomalyScore = 0f;

    private transient Bitmap originalPreviewBitmap;
    private transient Bitmap elaHeatmapBitmap;

    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public List<String> getExifFindings() { return exifFindings; }
    public void setExifFindings(List<String> exifFindings) { this.exifFindings = exifFindings; }
    public boolean isAiSignatureDetected() { return aiSignatureDetected; }
    public void setAiSignatureDetected(boolean aiSignatureDetected) { this.aiSignatureDetected = aiSignatureDetected; }
    public String getAiGeneratorHint() { return aiGeneratorHint; }
    public void setAiGeneratorHint(String aiGeneratorHint) { this.aiGeneratorHint = aiGeneratorHint; }
    public List<String> getImageLabels() { return imageLabels; }
    public void setImageLabels(List<String> imageLabels) { this.imageLabels = imageLabels; }
    public boolean isMismatchWarning() { return mismatchWarning; }
    public void setMismatchWarning(boolean mismatchWarning) { this.mismatchWarning = mismatchWarning; }
    public String getForensicSummary() { return forensicSummary; }
    public void setForensicSummary(String forensicSummary) { this.forensicSummary = forensicSummary; }
    public float getElaAnomalyScore() { return elaAnomalyScore; }
    public void setElaAnomalyScore(float elaAnomalyScore) { this.elaAnomalyScore = elaAnomalyScore; }

    public Bitmap getOriginalPreviewBitmap() { return originalPreviewBitmap; }
    public void setOriginalPreviewBitmap(Bitmap originalPreviewBitmap) { this.originalPreviewBitmap = originalPreviewBitmap; }
    public Bitmap getElaHeatmapBitmap() { return elaHeatmapBitmap; }
    public void setElaHeatmapBitmap(Bitmap elaHeatmapBitmap) { this.elaHeatmapBitmap = elaHeatmapBitmap; }
}
