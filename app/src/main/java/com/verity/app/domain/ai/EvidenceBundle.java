package com.verity.app.domain.ai;

import com.verity.app.domain.model.EvidenceItem;
import com.verity.app.domain.model.ImageForensicsReport;
import java.util.ArrayList;
import java.util.List;

public class EvidenceBundle {
    private String extractedPageTitle = "";
    private String extractedPageBody = "";
    private String sourceDomain = "";
    private String domainCredibilityTier = "NEUTRAL";
    private List<EvidenceItem> evidenceItems = new ArrayList<>();
    private ImageForensicsReport imageForensics;
    private boolean offlineMode = false;

    public String getExtractedPageTitle() { return extractedPageTitle; }
    public void setExtractedPageTitle(String extractedPageTitle) { this.extractedPageTitle = extractedPageTitle; }
    public String getExtractedPageBody() { return extractedPageBody; }
    public void setExtractedPageBody(String extractedPageBody) { this.extractedPageBody = extractedPageBody; }
    public String getSourceDomain() { return sourceDomain; }
    public void setSourceDomain(String sourceDomain) { this.sourceDomain = sourceDomain; }
    public String getDomainCredibilityTier() { return domainCredibilityTier; }
    public void setDomainCredibilityTier(String domainCredibilityTier) { this.domainCredibilityTier = domainCredibilityTier; }
    public List<EvidenceItem> getEvidenceItems() { return evidenceItems; }
    public void setEvidenceItems(List<EvidenceItem> evidenceItems) { this.evidenceItems = evidenceItems; }
    public ImageForensicsReport getImageForensics() { return imageForensics; }
    public void setImageForensics(ImageForensicsReport imageForensics) { this.imageForensics = imageForensics; }
    public boolean isOfflineMode() { return offlineMode; }
    public void setOfflineMode(boolean offlineMode) { this.offlineMode = offlineMode; }
}
