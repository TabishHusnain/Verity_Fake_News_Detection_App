package com.verity.app.domain.model;

public class ReasoningStep {
    private String stepType;
    private String title;
    private String detail;
    private String supportingParagraph;
    private String sourceName;
    private String sourceUrl;
    private String trustLevel;
    private int citationIndex;

    public ReasoningStep() {}

    public ReasoningStep(String stepType, String title, String detail, String supportingParagraph,
                         String sourceName, String sourceUrl, String trustLevel, int citationIndex) {
        this.stepType = stepType;
        this.title = title;
        this.detail = detail;
        this.supportingParagraph = supportingParagraph;
        this.sourceName = sourceName;
        this.sourceUrl = sourceUrl;
        this.trustLevel = trustLevel;
        this.citationIndex = citationIndex;
    }

    public String getStepType() { return stepType; }
    public void setStepType(String stepType) { this.stepType = stepType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getSupportingParagraph() { return supportingParagraph; }
    public void setSupportingParagraph(String supportingParagraph) { this.supportingParagraph = supportingParagraph; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getTrustLevel() { return trustLevel; }
    public void setTrustLevel(String trustLevel) { this.trustLevel = trustLevel; }
    public int getCitationIndex() { return citationIndex; }
    public void setCitationIndex(int citationIndex) { this.citationIndex = citationIndex; }
}
