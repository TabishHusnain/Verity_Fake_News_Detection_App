package com.verity.app.domain.model;

public class VerificationRequest {
    private String rawInput;
    private String normalizedInput;
    private String sourceUrl;
    private VerificationLens lens;
    private ImageForensicsReport imageForensics;
    private boolean forceRefresh;

    public VerificationRequest(String rawInput, VerificationLens lens) {
        this.rawInput = rawInput != null ? rawInput.trim() : "";
        this.normalizedInput = this.rawInput.toLowerCase().replaceAll("\\s+", " ").trim();
        this.lens = lens != null ? lens : VerificationLens.GENERAL;
    }

    public String getRawInput() { return rawInput; }
    public void setRawInput(String rawInput) { this.rawInput = rawInput; }
    public String getNormalizedInput() { return normalizedInput; }
    public void setNormalizedInput(String normalizedInput) { this.normalizedInput = normalizedInput; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public VerificationLens getLens() { return lens; }
    public void setLens(VerificationLens lens) { this.lens = lens; }
    public ImageForensicsReport getImageForensics() { return imageForensics; }
    public void setImageForensics(ImageForensicsReport imageForensics) { this.imageForensics = imageForensics; }
    public boolean isForceRefresh() { return forceRefresh; }
    public void setForceRefresh(boolean forceRefresh) { this.forceRefresh = forceRefresh; }
}
